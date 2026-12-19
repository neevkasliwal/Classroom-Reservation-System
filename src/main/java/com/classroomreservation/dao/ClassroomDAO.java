package com.classroomreservation.dao;

import com.classroomreservation.database.DatabaseConnection;
import com.classroomreservation.model.Classroom;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC Data Access Object for classroom records.
 */
public class ClassroomDAO {

    public List<Classroom> findAll() throws SQLException {
        String sql = """
                SELECT c.classroom_id, c.classroom_name, c.capacity,
                       COUNT(t.timetable_id) AS active_classes
                FROM classrooms c
                LEFT JOIN timetable t
                       ON c.classroom_id = t.classroom_id AND t.status = 'ACTIVE'
                GROUP BY c.classroom_id, c.classroom_name, c.capacity
                ORDER BY c.classroom_name
                """;
        List<Classroom> classrooms = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                Classroom room = new Classroom(
                        rs.getInt("classroom_id"),
                        rs.getString("classroom_name"),
                        rs.getInt("capacity")
                );
                room.setScheduledClassCount(rs.getInt("active_classes"));
                classrooms.add(room);
            }
        }
        return classrooms;
    }

    public Classroom findById(int classroomId) throws SQLException {
        String sql = "SELECT classroom_id, classroom_name, capacity FROM classrooms WHERE classroom_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, classroomId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new Classroom(
                            rs.getInt("classroom_id"),
                            rs.getString("classroom_name"),
                            rs.getInt("capacity")
                    );
                }
            }
        }
        return null;
    }

    /**
     * Locks the classroom row inside an active transaction to serialize
     * concurrent booking and class-addition requests for the same room.
     */
    public String lockClassroomForUpdate(Connection conn, int classroomId) throws SQLException {
        String sql = "SELECT classroom_name FROM classrooms WHERE classroom_id = ? FOR UPDATE";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, classroomId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("classroom_name");
                }
            }
        }
        return null;
    }
}
