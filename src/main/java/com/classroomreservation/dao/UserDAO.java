package com.classroomreservation.dao;

import com.classroomreservation.database.DatabaseConnection;
import com.classroomreservation.model.ClassRepresentative;
import com.classroomreservation.model.Teacher;
import com.classroomreservation.model.User;
import com.classroomreservation.util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * JDBC Data Access Object for user authentication and lookup.
 */
public class UserDAO {

    /**
     * Authenticates a user by username and plain password (verified against PBKDF2 hash).
     * Returns a Teacher or ClassRepresentative subclass instance, demonstrating Polymorphism.
     */
    public User authenticate(String username, String plainPassword) throws SQLException {
        String sql = "SELECT user_id, name, username, password_hash, role FROM users WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String storedHash = rs.getString("password_hash");
                    if (PasswordUtil.verifyPassword(plainPassword, storedHash)) {
                        return mapUser(rs);
                    }
                }
            }
        }
        return null;
    }

    public User findByUsername(String username) throws SQLException {
        String sql = "SELECT user_id, name, username, password_hash, role FROM users WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapUser(rs);
                }
            }
        }
        return null;
    }

    private User mapUser(ResultSet rs) throws SQLException {
        int userId = rs.getInt("user_id");
        String name = rs.getString("name");
        String username = rs.getString("username");
        String passwordHash = rs.getString("password_hash");
        String role = rs.getString("role");

        if (User.ROLE_TEACHER.equalsIgnoreCase(role)) {
            return new Teacher(userId, name, username, passwordHash);
        }
        return new ClassRepresentative(userId, name, username, passwordHash);
    }
}
