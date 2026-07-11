package com.nims.service;

import com.nims.dao.UserDAO;
import com.nims.model.User;
import org.mindrot.jbcrypt.BCrypt;
import java.util.List;

public class UserService {

    private final UserDAO userDAO = new UserDAO();

    public List<User> getAllUsers() {
        try {
            return userDAO.getAllUsers();
        } catch (Exception e) {
            throw new RuntimeException("Error loading users: " + e.getMessage(), e);
        }
    }

    public void createUser(String username, String plainPassword, String fullName, String role) {
        if (username == null || username.isBlank()) throw new RuntimeException("Username cannot be blank.");
        if (fullName == null || fullName.isBlank()) throw new RuntimeException("Full name cannot be blank.");
        if (role == null || (!role.equals("MANAGER") && !role.equals("STAFF"))) throw new RuntimeException("Role must be MANAGER or STAFF.");
        if (plainPassword == null || plainPassword.length() < 6) throw new RuntimeException("Password must be at least 6 characters.");

        try {
            User existing = userDAO.findByUsername(username);
            if (existing != null) {
                throw new RuntimeException("Username already exists.");
            }
            String hash = BCrypt.hashpw(plainPassword, BCrypt.gensalt());
            userDAO.insert(username, hash, fullName, role);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Error creating user: " + e.getMessage(), e);
        }
    }

    public void changeRole(int userId, String newRole) {
        if (newRole == null || (!newRole.equals("MANAGER") && !newRole.equals("STAFF"))) throw new RuntimeException("Role must be MANAGER or STAFF.");
        
        try {
            if (newRole.equals("STAFF")) {
                int managerCount = userDAO.countManagers();
                if (managerCount <= 1) {
                    throw new RuntimeException("Cannot remove the last manager account.");
                }
            }
            userDAO.updateRole(userId, newRole);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Error changing role: " + e.getMessage(), e);
        }
    }

    public void resetPassword(int userId, String newPlainPassword) {
        if (newPlainPassword == null || newPlainPassword.length() < 6) throw new RuntimeException("Password must be at least 6 characters.");
        try {
            String hash = BCrypt.hashpw(newPlainPassword, BCrypt.gensalt());
            userDAO.updatePassword(userId, hash);
        } catch (Exception e) {
            throw new RuntimeException("Error resetting password: " + e.getMessage(), e);
        }
    }
}
