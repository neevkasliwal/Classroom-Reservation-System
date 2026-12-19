package com.classroomreservation.service;

import com.classroomreservation.dao.ClassroomDAO;
import com.classroomreservation.dao.ReservationDAO;
import com.classroomreservation.dao.ReservationDAOImpl;
import com.classroomreservation.dao.TimetableDAO;
import com.classroomreservation.database.DatabaseConnection;
import com.classroomreservation.exception.ReservationException;
import com.classroomreservation.exception.UnauthorizedOperationException;
import com.classroomreservation.model.Classroom;
import com.classroomreservation.model.Reservation;
import com.classroomreservation.model.Timetable;
import com.classroomreservation.model.User;
import com.classroomreservation.util.ValidationUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Business logic service for classroom timetables, adding classes,
 * cancelling classes (Teachers only), and live classroom availability status.
 */
public class TimetableService {

    private final ClassroomDAO classroomDAO;
    private final TimetableDAO timetableDAO;
    private final ReservationDAO reservationDAO;
    private final AuthorizationService authorizationService;

    public TimetableService() {
        this.classroomDAO = new ClassroomDAO();
        this.timetableDAO = new TimetableDAO();
        this.reservationDAO = new ReservationDAOImpl();
        this.authorizationService = new AuthorizationService();
    }

    public List<Classroom> getAllClassroomsWithStatus() throws ReservationException {
        try {
            List<Classroom> classrooms = classroomDAO.findAll();
            LocalDate today = LocalDate.now();
            LocalTime now = LocalTime.now();
            String dayName = ValidationUtil.toDayName(today);

            try (Connection conn = DatabaseConnection.getConnection()) {
                for (Classroom room : classrooms) {
                    populateLiveStatus(conn, room, today, dayName, now);
                }
            }
            return classrooms;
        } catch (SQLException e) {
            throw new ReservationException("Failed to load classrooms from database: " + e.getMessage(), e);
        }
    }

    private void populateLiveStatus(Connection conn, Classroom room, LocalDate today,
                                    String dayName, LocalTime now) throws SQLException {
        // 1. Check active scheduled class happening right now
        if (ValidationUtil.DAYS_OF_WEEK.contains(dayName)) {
            List<Timetable> todaysClasses = timetableDAO.findByClassroomAndDay(conn, room.getClassroomId(), dayName);
            for (Timetable t : todaysClasses) {
                if (!now.isBefore(t.getStartTime()) && now.isBefore(t.getEndTime())) {
                    room.setCurrentStatus("OCCUPIED");
                    room.setStatusDetail("Class: " + t.getSubjectName() + " until " + ValidationUtil.formatTime(t.getEndTime()));
                    return;
                }
            }
        }

        // 2. Check active reservation happening right now or upcoming later today
        List<Reservation> todaysReservations = reservationDAO.findByClassroomAndDate(conn, room.getClassroomId(), today);
        for (Reservation r : todaysReservations) {
            if (!now.isBefore(r.getStartTime()) && now.isBefore(r.getEndTime())) {
                room.setCurrentStatus("OCCUPIED");
                room.setStatusDetail("Reserved: " + r.getPurpose() + " until " + ValidationUtil.formatTime(r.getEndTime()));
                return;
            }
        }
        for (Reservation r : todaysReservations) {
            if (r.getStartTime().isAfter(now)) {
                room.setCurrentStatus("UPCOMING");
                room.setStatusDetail("Reserved at " + ValidationUtil.formatTime(r.getStartTime()) + " (" + r.getPurpose() + ")");
                return;
            }
        }

        // 3. Otherwise available right now
        room.setCurrentStatus("AVAILABLE");
        room.setStatusDetail("Free right now");
    }

    public List<Timetable> getTimetableForClassroom(int classroomId, boolean includeCancelled) throws ReservationException {
        try {
            return timetableDAO.findByClassroom(classroomId, includeCancelled);
        } catch (SQLException e) {
            throw new ReservationException("Failed to fetch timetable: " + e.getMessage(), e);
        }
    }

    public List<Timetable> getActiveClasses(Integer classroomId, String dayOfWeek) throws ReservationException {
        try {
            return timetableDAO.findActiveClasses(classroomId, dayOfWeek);
        } catch (SQLException e) {
            throw new ReservationException("Failed to load active classes: " + e.getMessage(), e);
        }
    }

    /**
     * Adds a new scheduled class (allowed for both Teachers and CRs).
     * Uses a MySQL transaction with row-level locking on the classroom record.
     */
    public int addClass(User user, int classroomId, String subjectName, String dayOfWeek,
                        LocalTime startTime, LocalTime endTime,
                        String facultyName, String sectionInfo)
            throws UnauthorizedOperationException, ReservationException {

        authorizationService.requireCanAddClass(user);
        ValidationUtil.requireNonEmpty(subjectName, "Subject name");
        ValidationUtil.requireNonEmpty(dayOfWeek, "Day of week");
        ValidationUtil.validateTimeRange(startTime, endTime);

        if (!ValidationUtil.DAYS_OF_WEEK.contains(dayOfWeek)) {
            throw new ReservationException("Day of week must be between Monday and Saturday.");
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String classroomName = classroomDAO.lockClassroomForUpdate(conn, classroomId);
                if (classroomName == null) {
                    throw new ReservationException("Selected classroom was not found.");
                }

                // Check overlapping active timetable entries
                List<Timetable> classConflicts = timetableDAO.findOverlappingClasses(
                        conn, classroomId, dayOfWeek, startTime, endTime
                );
                if (!classConflicts.isEmpty()) {
                    Timetable conflict = classConflicts.get(0);
                    throw new ReservationException(
                            "Cannot add class. Classroom " + classroomName +
                            " is already occupied during the selected time (" +
                            conflict.getSubjectName() + ", " + conflict.getTimeRangeFormatted() + ")."
                    );
                }

                // Check overlapping upcoming active reservations on that day of week
                List<Reservation> resConflicts = reservationDAO.findActiveByDayOfWeek(
                        conn, classroomId, dayOfWeek, startTime, endTime
                );
                if (!resConflicts.isEmpty()) {
                    Reservation conflict = resConflicts.get(0);
                    throw new ReservationException(
                            "Cannot add class. Classroom " + classroomName +
                            " has an active reservation on " + conflict.getReservationDate() +
                            " (" + conflict.getStartTimeFormatted() + " - " + conflict.getEndTimeFormatted() + ")."
                    );
                }

                Timetable entry = new Timetable(
                        classroomId,
                        subjectName.trim(),
                        dayOfWeek,
                        startTime,
                        endTime,
                        facultyName,
                        sectionInfo,
                        user.getUserId()
                );
                int newId = timetableDAO.insert(conn, entry);
                conn.commit();
                return newId;
            } catch (ReservationException | SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new ReservationException("Database error while adding class: " + e.getMessage(), e);
        }
    }

    /**
     * Cancels an existing scheduled class.
     * STRICTLY restricted to TEACHERS at both UI and service layer.
     */
    public void cancelClass(User user, int timetableId)
            throws UnauthorizedOperationException, ReservationException {

        authorizationService.requireCanCancelClass(user);

        try {
            Timetable existing = timetableDAO.findById(timetableId);
            if (existing == null) {
                throw new ReservationException("Selected class was not found.");
            }
            if (existing.isCancelled()) {
                throw new ReservationException("This class is already cancelled.");
            }
            boolean updated = timetableDAO.cancelClass(timetableId, user.getUserId());
            if (!updated) {
                throw new ReservationException("Unable to cancel the selected class.");
            }
        } catch (SQLException e) {
            throw new ReservationException("Database error while cancelling class: " + e.getMessage(), e);
        }
    }
}
