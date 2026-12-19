package com.classroomreservation.service;

import com.classroomreservation.dao.ClassroomDAO;
import com.classroomreservation.dao.ReservationDAO;
import com.classroomreservation.dao.ReservationDAOImpl;
import com.classroomreservation.dao.TimetableDAO;
import com.classroomreservation.database.DatabaseConnection;
import com.classroomreservation.exception.ReservationException;
import com.classroomreservation.exception.UnauthorizedOperationException;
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
 * Business logic implementation of ReservationService.
 * Uses MySQL transactions with row-level locking (SELECT ... FOR UPDATE)
 * and interval-overlap detection (existing_start < new_end AND existing_end > new_start).
 */
public class ReservationServiceImpl implements ReservationService {

    private final ClassroomDAO classroomDAO;
    private final TimetableDAO timetableDAO;
    private final ReservationDAO reservationDAO;
    private final AuthorizationService authorizationService;

    public ReservationServiceImpl() {
        this.classroomDAO = new ClassroomDAO();
        this.timetableDAO = new TimetableDAO();
        this.reservationDAO = new ReservationDAOImpl();
        this.authorizationService = new AuthorizationService();
    }

    @Override
    public boolean isClassroomAvailable(int classroomId, LocalDate date,
                                        LocalTime startTime, LocalTime endTime) throws ReservationException {
        return isClassroomAvailable(classroomId, date, startTime, endTime, null);
    }

    @Override
    public boolean isClassroomAvailable(int classroomId, LocalDate date,
                                        LocalTime startTime, LocalTime endTime,
                                        Integer excludeReservationId) throws ReservationException {
        ValidationUtil.validateTimeRange(startTime, endTime);
        String dayName = ValidationUtil.toDayName(date);

        try (Connection conn = DatabaseConnection.getConnection()) {
            String conflict = findConflictReason(conn, classroomId, date, dayName, startTime, endTime, excludeReservationId);
            return conflict == null;
        } catch (SQLException e) {
            throw new ReservationException("Failed to check availability: " + e.getMessage(), e);
        }
    }

    @Override
    public String checkAvailabilityMessage(int classroomId, LocalDate date,
                                           LocalTime startTime, LocalTime endTime) throws ReservationException {
        ValidationUtil.validateTimeRange(startTime, endTime);
        String dayName = ValidationUtil.toDayName(date);

        try (Connection conn = DatabaseConnection.getConnection()) {
            String conflict = findConflictReason(conn, classroomId, date, dayName, startTime, endTime, null);
            if (conflict == null) {
                return "Available! No scheduled class or reservation overlaps this time slot.";
            }
            return conflict;
        } catch (SQLException e) {
            throw new ReservationException("Failed to check availability: " + e.getMessage(), e);
        }
    }

    @Override
    public int createReservation(User user, String requesterName, int classroomId, LocalDate date,
                                 LocalTime startTime, LocalTime endTime,
                                 String purpose, String description)
            throws UnauthorizedOperationException, ReservationException {

        authorizationService.requireAuthenticated(user);
        ValidationUtil.requireNonEmpty(requesterName, "User name");
        ValidationUtil.requireNonEmpty(purpose, "Purpose of reservation");
        ValidationUtil.validateTimeRange(startTime, endTime);
        validateReservationDate(date);

        String dayName = ValidationUtil.toDayName(date);

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String classroomName = classroomDAO.lockClassroomForUpdate(conn, classroomId);
                if (classroomName == null) {
                    throw new ReservationException("Selected classroom does not exist.");
                }

                String conflict = findConflictReason(conn, classroomId, date, dayName, startTime, endTime, null);
                if (conflict != null) {
                    throw new ReservationException(conflict);
                }

                Reservation reservation = new Reservation(
                        classroomId,
                        user.getUserId(),
                        requesterName.trim(),
                        date,
                        startTime,
                        endTime,
                        purpose.trim(),
                        description
                );
                int generatedId = reservationDAO.insert(conn, reservation);
                conn.commit();
                return generatedId;
            } catch (ReservationException | SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new ReservationException("Database error while creating reservation: " + e.getMessage(), e);
        }
    }

    @Override
    public void updateReservation(User user, int reservationId, String requesterName, int classroomId,
                                  LocalDate date, LocalTime startTime, LocalTime endTime,
                                  String purpose, String description)
            throws UnauthorizedOperationException, ReservationException {

        authorizationService.requireCanManageReservations(user);
        ValidationUtil.requireNonEmpty(requesterName, "User name");
        ValidationUtil.requireNonEmpty(purpose, "Purpose of reservation");
        ValidationUtil.validateTimeRange(startTime, endTime);
        validateReservationDate(date);

        String dayName = ValidationUtil.toDayName(date);

        Reservation existing;
        try {
            existing = reservationDAO.findById(reservationId);
        } catch (SQLException e) {
            throw new ReservationException("Database error while loading reservation: " + e.getMessage(), e);
        }
        if (existing == null) {
            throw new ReservationException("Reservation #" + reservationId + " was not found.");
        }
        if (Reservation.STATUS_CANCELLED.equalsIgnoreCase(existing.getStatus())) {
            throw new ReservationException("Cancelled reservations cannot be updated.");
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String classroomName = classroomDAO.lockClassroomForUpdate(conn, classroomId);
                if (classroomName == null) {
                    throw new ReservationException("Selected classroom does not exist.");
                }

                // Re-check availability excluding this reservation's own ID
                String conflict = findConflictReason(
                        conn, classroomId, date, dayName, startTime, endTime, reservationId
                );
                if (conflict != null) {
                    throw new ReservationException(conflict);
                }

                existing.setClassroomId(classroomId);
                existing.setUserName(requesterName.trim());
                existing.setReservationDate(date);
                existing.setStartTime(startTime);
                existing.setEndTime(endTime);
                existing.setPurpose(purpose.trim());
                existing.setDescription(description);

                boolean updated = reservationDAO.update(conn, existing);
                if (!updated) {
                    throw new ReservationException("Failed to update reservation #" + reservationId + ".");
                }
                conn.commit();
            } catch (ReservationException | SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new ReservationException("Database error while updating reservation: " + e.getMessage(), e);
        }
    }

    @Override
    public void cancelReservation(User user, int reservationId)
            throws UnauthorizedOperationException, ReservationException {

        authorizationService.requireCanManageReservations(user);

        try {
            Reservation existing = reservationDAO.findById(reservationId);
            if (existing == null) {
                throw new ReservationException("Reservation #" + reservationId + " was not found.");
            }
            if (Reservation.STATUS_CANCELLED.equalsIgnoreCase(existing.getStatus())) {
                throw new ReservationException("Reservation #" + reservationId + " is already cancelled.");
            }
            boolean cancelled = reservationDAO.cancel(reservationId);
            if (!cancelled) {
                throw new ReservationException("Unable to cancel reservation #" + reservationId + ".");
            }
        } catch (SQLException e) {
            throw new ReservationException("Database error while cancelling reservation: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Reservation> getAllReservations() throws ReservationException {
        try {
            return reservationDAO.findAll();
        } catch (SQLException e) {
            throw new ReservationException("Failed to load reservations: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Reservation> getReservationHistory(Integer classroomId, String status) throws ReservationException {
        try {
            return reservationDAO.findHistory(classroomId, status);
        } catch (SQLException e) {
            throw new ReservationException("Failed to load reservation history: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Reservation> getReservationsForClassroomWeek(int classroomId, LocalDate weekStart,
                                                             LocalDate weekEnd, boolean includeCancelled) throws ReservationException {
        try {
            return reservationDAO.findByClassroomAndDateRange(classroomId, weekStart, weekEnd, includeCancelled);
        } catch (SQLException e) {
            throw new ReservationException("Failed to load weekly reservations: " + e.getMessage(), e);
        }
    }

    @Override
    public int getActiveReservationCount() throws ReservationException {
        try {
            return reservationDAO.countActiveReservations();
        } catch (SQLException e) {
            throw new ReservationException("Failed to count active reservations: " + e.getMessage(), e);
        }
    }

    @Override
    public int getUpcomingReservationCount() throws ReservationException {
        try {
            return reservationDAO.countUpcomingReservations();
        } catch (SQLException e) {
            throw new ReservationException("Failed to count upcoming reservations: " + e.getMessage(), e);
        }
    }

    private void validateReservationDate(LocalDate date) throws ReservationException {
        if (date == null) {
            throw new ReservationException("Reservation date is required.");
        }
        if (date.isBefore(LocalDate.now())) {
            throw new ReservationException("Reservation date cannot be in the past.");
        }
    }

    /**
     * Checks both recurring weekly timetable entries AND active reservations
     * for overlapping intervals: existing_start < new_end AND existing_end > new_start
     */
    private String findConflictReason(Connection conn, int classroomId, LocalDate date, String dayName,
                                      LocalTime startTime, LocalTime endTime,
                                      Integer excludeReservationId) throws SQLException {

        // 1. Check recurring weekly timetable (Monday–Saturday)
        if (ValidationUtil.DAYS_OF_WEEK.contains(dayName)) {
            List<Timetable> classConflicts = timetableDAO.findOverlappingClasses(
                    conn, classroomId, dayName, startTime, endTime
            );
            if (!classConflicts.isEmpty()) {
                Timetable conflict = classConflicts.get(0);
                return "Reservation rejected. Classroom " + conflict.getClassroomName() +
                        " has a scheduled class (" + conflict.getSubjectName() + ") on " +
                        dayName + " from " + conflict.getTimeRangeFormatted() + ".";
            }
        }

        // 2. Check existing active reservations on the same classroom and date
        List<Reservation> resConflicts = reservationDAO.findOverlapping(
                conn, classroomId, date, startTime, endTime, excludeReservationId
        );
        if (!resConflicts.isEmpty()) {
            Reservation conflict = resConflicts.get(0);
            return "Reservation rejected. Classroom " + conflict.getClassroomName() +
                    " is already reserved on " + date + " from " +
                    conflict.getStartTimeFormatted() + " to " + conflict.getEndTimeFormatted() +
                    " (Reservation #" + conflict.getReservationId() + " - " + conflict.getPurpose() + ").";
        }

        return null;
    }
}
