package com.nims.util;

import com.nims.model.User;

/**
 * SessionManager - remembers who is currently logged in.
 *
 * After a successful login, the User object is stored here.
 * Every controller can call SessionManager.getCurrentUser()
 * to find out who is logged in and what their role is.
 */
public class SessionManager {

    private static User currentUser;

    public static void setCurrentUser(User user) {
        currentUser = user;
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static boolean isManager() {
        return currentUser != null && "MANAGER".equals(currentUser.getRole());
    }

    public static void clear() {
        currentUser = null;
    }
}