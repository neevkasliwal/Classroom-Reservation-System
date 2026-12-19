package com.classroomreservation.dao;

import com.classroomreservation.database.DatabaseConnection;
import com.classroomreservation.model.Timetable;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC Data Access Object for recurring weekly timetable entries.
 */
public class TimetableDAO {

    private static final String BASE_SELECT = """
            SELECT t.timetable_id, t.classroom_id, c.classroom_name, t.subject_name,
                   t.day_of_week, t.start_time, t.end_time, t.faculty_name,
                   t.section_info, t.status, t.created_by, t.cancelled_by, t.cancelled_at
            FROM timetable t
            JOIN classrooms c ON t.classroom_id = c.classroom_id
            """;

    public List<Timetable> findByClassroom(int classroomId, boolean includeCancelled) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT)
                .append(" WHERE t.classroom_id = ?");
        if (!includeCancelled) {
            sql.append(" AND t.status = 'ACTIVE'");
        }
        sql.append(" ORDER BY FIELD(t.day_of_week, 'Monday','Tuesday','Wednesday','Thursday','Friday','Saturday'), t.start_time");

        List<Timetable> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            stmt.setInt(1, classroomId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapTimetable(rs));
                }
            }
        }
        return list;
    }

    public List<Timetable> findActiveClasses(Integer classroomId, String dayOfWeek) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT)
                .append(" WHERE t.status = 'ACTIVE'");
        List<Object> params = new ArrayList<>();

        if (classroomId != null) {
            sql.append(" AND t.classroom_id = ?");
            params.add(classroomId);
        }
        if (dayOfWeek != null && !dayOfWeek.isBlank() && !"All".equalsIgnoreCase(dayOfWeek)) {
            sql.append(" AND t.day_of_week = ?");
            params.add(dayOfWeek);
        }
        sql.append(" ORDER BY c.classroom_name, FIELD(t.day_of_week, 'Monday','Tuesday','Wednesday','Thursday','Friday','Saturday'), t.start_time");

        List<Timetable> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapTimetable(rs));
                }
            }
        }
        return list;
    }

    public List<Timetable> findByClassroomAndDay(int classroomId, String dayOfWeek) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            return findByClassroomAndDay(conn, classroomId, dayOfWeek);
        }
    }

    /**
     * Overloaded method accepting an existing transactional Connection.
     */
    public List<Timetable> findByClassroomAndDay(Connection conn, int classroomId, String dayOfWeek) throws SQLException {
        String sql = BASE_SELECT + " WHERE t.classroom_id = ? AND t.day_of_week = ? AND t.status = 'ACTIVE' ORDER BY t.start_time";
        List<Timetable> list = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, classroomId);
            stmt.setString(2, dayOfWeek);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapTimetable(rs));
                }
            }
        }
        return list;
    }

    /**
     * Finds overlapping ACTIVE timetable entries using the condition:
     * existing_start < new_end AND existing_end > new_start
     */
    public List<Timetable> findOverlappingClasses(Connection conn, int classroomId, String dayOfWeek,
                                                  LocalTime newStart, LocalTime newEnd) throws SQLException {
        String sql = BASE_SELECT + """
                 WHERE t.classroom_id = ?
                   AND t.day_of_week = ?
                   AND t.status = 'ACTIVE'
                   AND t.start_time < ?
                   AND t.end_time > ?
                 ORDER BY t.start_time
                """;
        List<Timetable> conflicts = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, classroomId);
            stmt.setString(2, dayOfWeek);
            stmt.setTime(3, Time.valueOf(newEnd));
            stmt.setTime(4, Time.valueOf(newStart));
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    conflicts.add(mapTimetable(rs));
                }
            }
        }
        return conflicts;
    }

    public int insert(Connection conn, Timetable entry) throws SQLException {
        String sql = """
                INSERT INTO timetable
                    (classroom_id, subject_name, day_of_week, start_time, end_time,
                     faculty_name, section_info, status, created_by)
                VALUES (?, ?, ?, ?, ?, ?, ?, 'ACTIVE', ?)
                """;
        try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, entry.getClassroomId());
            stmt.setString(2, entry.getSubjectName());
            stmt.setString(3, entry.getDayOfWeek());
            stmt.setTime(4, Time.valueOf(entry.getStartTime()));
            stmt.setTime(5, Time.valueOf(entry.getEndTime()));
            stmt.setString(6, emptyToNull(entry.getFacultyName()));
            stmt.setString(7, emptyToNull(entry.getSectionInfo()));
            stmt.setInt(8, entry.getCreatedBy());
            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        return 0;
    }

    /**
     * Soft-cancels a scheduled class by updating its status to CANCELLED.
     * Never permanently deletes the record.
     */
    public boolean cancelClass(int timetableId, int cancelledByUserId) throws SQLException {
        String sql = """
                UPDATE timetable
                SET status = 'CANCELLED', cancelled_by = ?, cancelled_at = CURRENT_TIMESTAMP
                WHERE timetable_id = ? AND status = 'ACTIVE'
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, cancelledByUserId);
            stmt.setInt(2, timetableId);
            return stmt.executeUpdate() > 0;
        }
    }

    public Timetable findById(int timetableId) throws SQLException {
        String sql = BASE_SELECT + " WHERE t.timetable_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, timetableId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapTimetable(rs);
                }
            }
        }
        return null;
    }

    private Timetable mapTimetable(ResultSet rs) throws SQLException {
        int cancelledByVal = rs.getInt("cancelled_by");
        Integer cancelledBy = rs.wasNull() ? null : cancelledByVal;
        int createdByVal = rs.getInt("created_by");
        Integer createdBy = rs.wasNull() ? null : createdByVal;

        return new Timetable(
                rs.getInt("timetable_id"),
                rs.getInt("classroom_id"),
                rs.getString("classroom_name"),
                rs.getString("subject_name"),
                rs.getString("day_of_week"),
                rs.getTime("start_time").toLocalTime(),
                rs.getTime("end_time").toLocalTime(),
                rs.getString("faculty_name"),
                rs.getString("section_info"),
                rs.getString("status"),
                createdBy,
                cancelledBy,
                rs.getTimestamp("cancelled_at")
        );
    }

    private String emptyToNull(String value) {
        return (value == null || value.trim().isEmpty()) ? null : value.trim();
    }
}
