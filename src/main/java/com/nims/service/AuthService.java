package com.nims.service;

import com.nims.dao.UserDAO;
import com.nims.model.User;
import com.nims.util.SessionManager;
import org.mindrot.jbcrypt.BCrypt;

/**
 * AuthService - handles login and user creation.
 *
 * This is where the business logic for authentication lives.
 * It uses UserDAO to talk to the database and BCrypt to check passwords.
 */
public class AuthService {

    private final UserDAO userDAO = new UserDAO();

    /**
     * Tries to log in with the given username and password.
     * Returns the User object if successful.
     * Throws RuntimeException if the credentials are wrong.
     */
    public User login(String username, String password) {
        if (username == null || username.isBlank()) {
            throw new RuntimeException("Please enter your username.");
        }
        if (password == null || password.isBlank()) {
            throw new RuntimeException("Please enter your password.");
        }

        try {
            User user = userDAO.findByUsername(username.trim());

            // We give the same error for wrong username or wrong password
            // so attackers can't tell which one is wrong
            if (user == null || !BCrypt.checkpw(password, user.getPasswordHash())) {
                throw new RuntimeException("Invalid username or password.");
            }

            // Login successful - store the user in the session
            SessionManager.setCurrentUser(user);
            return user;

        } catch (RuntimeException e) {
            throw e; // Pass login errors straight through
        } catch (Exception e) {
            throw new RuntimeException("Login failed: " + e.getMessage());
        }
    }

    /**
     * Creates a new user account.
     * Only managers should call this (enforced in the controller).
     */
    public void createUser(String username, String fullName,
                           String role, String password) {
        if (username == null || username.isBlank()) {
            throw new RuntimeException("Username cannot be empty.");
        }
        if (password == null || password.length() < 6) {
            throw new RuntimeException("Password must be at least 6 characters.");
        }
        if (!role.equals("MANAGER") && !role.equals("STAFF")) {
            throw new RuntimeException("Role must be MANAGER or STAFF.");
        }

        try {
            String hash = BCrypt.hashpw(password, BCrypt.gensalt());
            userDAO.insert(username.trim(), hash, fullName, role);
        } catch (Exception e) {
            if (e.getMessage().contains("UNIQUE")) {
                throw new RuntimeException("Username already exists.");
            }
            throw new RuntimeException("Could not create user: " + e.getMessage());
        }
    }
}