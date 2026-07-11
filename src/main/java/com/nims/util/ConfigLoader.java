package com.nims.util;

import java.io.InputStream;
import java.util.Properties;

/**
 * ConfigLoader - reads config.properties file.
 * Use this to get the cloud database URL, user, and password
 * without hardcoding them in your Java code.
 */
public class ConfigLoader {

    private static Properties props;

    // Load the properties file once when the class is first used
    static {
        props = new Properties();
        try {
            InputStream input = ConfigLoader.class.getResourceAsStream("/config.properties");
            if (input != null) {
                props.load(input);
            } else {
                System.err.println("WARNING: config.properties not found! "
                    + "Cloud sync will be disabled. Copy config.properties.example "
                    + "to config.properties and add your credentials.");
            }
        } catch (Exception e) {
            System.err.println("Could not load config.properties: " + e.getMessage());
        }
    }

    // Get any value from config.properties by its key
    public static String get(String key) {
        return props.getProperty(key, "");
    }

    public static int getBranchId() {
        String override = System.getProperty("nims.branchId");
        if (override != null) {
            try { return Integer.parseInt(override.trim()); } catch (Exception ignored) {}
        }
        try { return Integer.parseInt(get("branch.id")); }
        catch (Exception e) { return 1; }
    }

    public static String getBranchName(java.sql.Connection conn) {
        try {
            var ps = conn.prepareStatement("SELECT branch_name FROM branches WHERE branch_id = ?");
            ps.setInt(1, getBranchId());
            var rs = ps.executeQuery();
            if (rs.next()) return rs.getString("branch_name");
        } catch (Exception ignored) {}
        return "Branch " + getBranchId();
    }

    public static String getBranchName() {
        String name = get("branch.name");
        return name.isBlank() ? "Branch 1" : name;
    }
}