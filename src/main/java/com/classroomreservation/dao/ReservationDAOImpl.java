package com.classroomreservation.dao;

import com.classroomreservation.database.DatabaseConnection;
import com.classroomreservation.model.Reservation;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC implementation of the ReservationDAO interface.
 */
public class ReservationDAOImpl implements ReservationDAO {

    private static final String BASE_SELECT = """
            SELECT r.reservation_id, r.classroom_id, c.classroom_name, r.user_id,
                   r.requester_name, r.reservation_date, r.start_time, r.end_time,
                   r.purpose, r.description, r.status, r.created_at
            FROM reservations r
            JOIN classrooms c ON r.classroom_id = c.classroom_id
            """;

    @Override
    public int insert(Connection conn, Reservation r) throws SQLException {
        String sql = """
                INSERT INTO reservations
                    (classroom_id, user_id, requester_name, reservation_date,
                     start_time, end_time, purpose, description, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'ACTIVE')
                """;
        try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, r.getClassroomId());
            stmt.setInt(2, r.getUserId());
            stmt.setString(3, r.getUserName().trim());
            stmt.setDate(4, Date.valueOf(r.getReservationDate()));
            stmt.setTime(5, Time.valueOf(r.getStartTime()));
            stmt.setTime(6, Time.valueOf(r.getEndTime()));
            stmt.setString(7, r.getPurpose().trim());
            stmt.setString(8, emptyToNull(r.getDescription()));
            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        return 0;
    }

    @Override
    public boolean update(Connection conn, Reservation r) throws SQLException {
        String sql = """
                UPDATE reservations
                SET classroom_id = ?, requester_name = ?, reservation_date = ?,
                    start_time = ?, end_time = ?, purpose = ?, description = ?
                WHERE reservation_id = ? AND status = 'ACTIVE'
                """;
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, r.getClassroomId());
            stmt.setString(2, r.getUserName().trim());
            stmt.setDate(3, Date.valueOf(r.getReservationDate()));
            stmt.setTime(4, Time.valueOf(r.getStartTime()));
            stmt.setTime(5, Time.valueOf(r.getEndTime()));
            stmt.setString(6, r.getPurpose().trim());
            stmt.setString(7, emptyToNull(r.getDescription()));
            stmt.setInt(8, r.getReservationId());
            return stmt.executeUpdate() > 0;
        }
    }

    @Override
    public boolean cancel(int reservationId) throws SQLException {
        String sql = "UPDATE reservations SET status = 'CANCELLED' WHERE reservation_id = ? AND status = 'ACTIVE'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, reservationId);
            return stmt.executeUpdate() > 0;
        }
    }

    @Override
    public Reservation findById(int reservationId) throws SQLException {
        String sql = BASE_SELECT + " WHERE r.reservation_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, reservationId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapReservation(rs);
                }
            }
        }
        return null;
    }

    @Override
    public List<Reservation> findAll() throws SQLException {
        String sql = BASE_SELECT + " ORDER BY r.reservation_date DESC, r.start_time DESC, r.reservation_id DESC";
        List<Reservation> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapReservation(rs));
            }
        }
        return list;
    }

    @Override
    public List<Reservation> findByClassroomAndDate(Connection conn, int classroomId, LocalDate date) throws SQLException {
        String sql = BASE_SELECT + """
                 WHERE r.classroom_id = ?
                   AND r.reservation_date = ?
                   AND r.status = 'ACTIVE'
                 ORDER BY r.start_time
                """;
        List<Reservation> list = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, classroomId);
            stmt.setDate(2, Date.valueOf(date));
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapReservation(rs));
                }
            }
        }
        return list;
    }

    @Override
    public List<Reservation> findByClassroomAndDateRange(int classroomId, LocalDate startDate,
                                                         LocalDate endDate, boolean includeCancelled) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT)
                .append(" WHERE r.classroom_id = ?")
                .append(" AND r.reservation_date BETWEEN ? AND ?");
        if (!includeCancelled) {
            sql.append(" AND r.status = 'ACTIVE'");
        }
        sql.append(" ORDER BY r.reservation_date, r.start_time");

        List<Reservation> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            stmt.setInt(1, classroomId);
            stmt.setDate(2, Date.valueOf(startDate));
            stmt.setDate(3, Date.valueOf(endDate));
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapReservation(rs));
                }
            }
        }
        return list;
    }

    /**
     * Finds overlapping ACTIVE reservations using:
     * existing_start < new_end AND existing_end > new_start
     */
    @Override
    public List<Reservation> findOverlapping(Connection conn, int classroomId, LocalDate date,
                                             LocalTime newStart, LocalTime newEnd,
                                             Integer excludeReservationId) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT)
                .append(" WHERE r.classroom_id = ?")
                .append(" AND r.reservation_date = ?")
                .append(" AND r.status = 'ACTIVE'")
                .append(" AND r.start_time < ?")
                .append(" AND r.end_time > ?");
        if (excludeReservationId != null) {
            sql.append(" AND r.reservation_id <> ?");
        }
        sql.append(" ORDER BY r.start_time");

        List<Reservation> conflicts = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            stmt.setInt(1, classroomId);
            stmt.setDate(2, Date.valueOf(date));
            stmt.setTime(3, Time.valueOf(newEnd));
            stmt.setTime(4, Time.valueOf(newStart));
            if (excludeReservationId != null) {
                stmt.setInt(5, excludeReservationId);
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    conflicts.add(mapReservation(rs));
                }
            }
        }
        return conflicts;
    }

    /**
     * Used when adding a recurring class: checks future/today active reservations
     * that fall on the same day of week and overlap the requested time range.
     */
    @Override
    public List<Reservation> findActiveByDayOfWeek(Connection conn, int classroomId, String dayOfWeek,
                                                   LocalTime newStart, LocalTime newEnd) throws SQLException {
        String sql = BASE_SELECT + """
                 WHERE r.classroom_id = ?
                   AND DAYNAME(r.reservation_date) = ?
                   AND r.reservation_date >= CURDATE()
                   AND r.status = 'ACTIVE'
                   AND r.start_time < ?
                   AND r.end_time > ?
                 ORDER BY r.reservation_date, r.start_time
                """;
        List<Reservation> conflicts = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, classroomId);
            stmt.setString(2, dayOfWeek);
            stmt.setTime(3, Time.valueOf(newEnd));
            stmt.setTime(4, Time.valueOf(newStart));
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    conflicts.add(mapReservation(rs));
                }
            }
        }
        return conflicts;
    }

    @Override
    public List<Reservation> findHistory(Integer classroomId, String status) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (classroomId != null) {
            sql.append(" AND r.classroom_id = ?");
            params.add(classroomId);
        }
        if (status != null && !status.isBlank() && !"All".equalsIgnoreCase(status)) {
            sql.append(" AND r.status = ?");
            params.add(status.toUpperCase());
        }
        sql.append(" ORDER BY r.reservation_date DESC, r.start_time DESC, r.reservation_id DESC");

        List<Reservation> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapReservation(rs));
                }
            }
        }
        return list;
    }

    @Override
    public int countActiveReservations() throws SQLException {
        String sql = "SELECT COUNT(*) FROM reservations WHERE status = 'ACTIVE'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    @Override
    public int countUpcomingReservations() throws SQLException {
        String sql = """
                SELECT COUNT(*) FROM reservations
                WHERE status = 'ACTIVE'
                  AND (reservation_date > CURDATE()
                       OR (reservation_date = CURDATE() AND end_time > CURTIME()))
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private Reservation mapReservation(ResultSet rs) throws SQLException {
        return new Reservation(
                rs.getInt("reservation_id"),
                rs.getInt("classroom_id"),
                rs.getString("classroom_name"),
                rs.getInt("user_id"),
                rs.getString("requester_name"),
                rs.getDate("reservation_date").toLocalDate(),
                rs.getTime("start_time").toLocalTime(),
                rs.getTime("end_time").toLocalTime(),
                rs.getString("purpose"),
                rs.getString("description"),
                rs.getString("status"),
                rs.getTimestamp("created_at")
        );
    }

    private String emptyToNull(String value) {
        return (value == null || value.trim().isEmpty()) ? null : value.trim();
    }
}
