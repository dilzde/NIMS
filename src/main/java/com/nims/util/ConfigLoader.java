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
            InputStream input = ConfigLoader.class
                .getResourceAsStream("/config.properties");
            if (input != null) {
                props.load(input);
            }
        } catch (Exception e) {
            System.err.println("Could not load config.properties: " + e.getMessage());
        }
    }

    // Get any value from config.properties by its key
    public static String get(String key) {
        return props.getProperty(key, "");
    }
}