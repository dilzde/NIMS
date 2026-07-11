package com.nims.dao;

import com.nims.model.User;
import com.nims.util.DatabaseManager;
import java.sql.*;

/**
 * UserDAO - all database operations for the users table.
 * DAO = Data Access Object. This class is the only place that
 * writes SQL for users. No SQL anywhere else for users.
 */
public class UserDAO {

    /** Find a user by their username. Returns null if not found. */
    public User findByUsername(String username) throws SQLException {
        String sql = "SELECT * FROM users WHERE username = ?";
        Connection conn = DatabaseManager.getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setString(1, username);
        ResultSet rs = ps.executeQuery();

        if (rs.next()) {
            return new User(
                rs.getInt("user_id"),
                rs.getString("username"),
                rs.getString("password_hash"),
                rs.getString("full_name"),
                rs.getString("role")
            );
        }
        return null; // User not found
    }

    /** Save a new user to the database */
    public void insert(String username, String passwordHash,
                       String fullName, String role) throws SQLException {
        String sql = "INSERT INTO users (username, password_hash, full_name, role) "
                   + "VALUES (?, ?, ?, ?)";
        Connection conn = DatabaseManager.getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setString(1, username);
        ps.setString(2, passwordHash);
        ps.setString(3, fullName);
        ps.setString(4, role);
        ps.executeUpdate();
    }

    /** Update a user's password hash */
    public void updatePassword(int userId, String newHash) throws SQLException {
        String sql = "UPDATE users SET password_hash = ? WHERE user_id = ?";
        Connection conn = DatabaseManager.getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setString(1, newHash);
        ps.setInt(2, userId);
        ps.executeUpdate();
    }
}