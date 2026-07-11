package com.nims.model;

/**
 * User - represents a login account in NIMS.
 * This is a simple data holder (model) with no logic.
 */
public class User {
    private int userId;
    private String username;
    private String passwordHash;
    private String fullName;
    private String role;       // Either "MANAGER" or "STAFF"

    public User(int userId, String username, String passwordHash,
                String fullName, String role) {
        this.userId = userId;
        this.username = username;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
    }

    // Getters
    public int getUserId()         { return userId; }
    public String getUsername()    { return username; }
    public String getPasswordHash(){ return passwordHash; }
    public String getFullName()    { return fullName; }
    public String getRole()        { return role; }
}