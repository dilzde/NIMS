package com.nims.util;

import org.mindrot.jbcrypt.BCrypt;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * DatabaseManager - manages the local SQLite database connection.
 *
 * This class does three things:
 * 1. Opens a connection to the SQLite file on the user's computer.
 * 2. Creates all the tables on first launch if they don't exist yet.
 * 3. Creates a default admin account on first launch.
 *
 * It is a singleton - the whole app shares one connection.
 */
public class DatabaseManager {

    // Where the database file is stored on Windows
    private static final String DB_PATH =
        System.getProperty("user.home")
        + File.separator + "AppData"
        + File.separator + "Local"
        + File.separator + "NIMS"
        + File.separator + "nims_local.db";

    private static final String JDBC_URL = "jdbc:sqlite:" + DB_PATH;

    private static Connection connection;

    // Don't let anyone create an instance of this class
    private DatabaseManager() {}

    /**
     * Returns the single shared connection to SQLite.
     * Creates the database and tables on first call.
     */
    public static Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            setupDatabase();
        }
        return connection;
    }

    /** Call this when the app is closing to clean up the connection */
    public static void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            System.err.println("Error closing database: " + e.getMessage());
        }
    }

    private static void setupDatabase() throws SQLException {
        // Create the NIMS folder in AppData if it doesn't exist
        File dbFile = new File(DB_PATH);
        dbFile.getParentFile().mkdirs();

        // Open the connection
        connection = DriverManager.getConnection(JDBC_URL);

        // These two PRAGMA settings make SQLite safer and more reliable
        Statement st = connection.createStatement();
        st.execute("PRAGMA journal_mode=WAL;");    // Safe concurrent writes
        st.execute("PRAGMA foreign_keys=ON;");     // Enforce relationships
        st.close();

        createTables();
        createDefaultAdmin();
    }

    private static void createTables() throws SQLException {
        Statement st = connection.createStatement();

        // Users table - stores login accounts
        st.execute("""
            CREATE TABLE IF NOT EXISTS users (
                user_id       INTEGER PRIMARY KEY AUTOINCREMENT,
                username      TEXT    NOT NULL UNIQUE,
                password_hash TEXT    NOT NULL,
                full_name     TEXT    NOT NULL,
                role          TEXT    NOT NULL,
                created_at    TEXT    DEFAULT (datetime('now'))
            )
        """);

        // Products table - the stock catalogue
        st.execute("""
            CREATE TABLE IF NOT EXISTS products (
                product_id    INTEGER PRIMARY KEY AUTOINCREMENT,
                name          TEXT    NOT NULL,
                sku           TEXT    NOT NULL UNIQUE,
                category      TEXT    NOT NULL,
                unit          TEXT    NOT NULL DEFAULT 'units',
                min_threshold INTEGER NOT NULL DEFAULT 10,
                reorder_qty   INTEGER NOT NULL DEFAULT 50,
                created_at    TEXT    DEFAULT (datetime('now'))
            )
        """);

        // Stock levels - current quantity per product
        st.execute("""
            CREATE TABLE IF NOT EXISTS stock_levels (
                product_id       INTEGER PRIMARY KEY
                                 REFERENCES products(product_id),
                current_quantity INTEGER NOT NULL DEFAULT 0,
                last_updated     TEXT    DEFAULT (datetime('now'))
            )
        """);

        // Transactions - every stock movement ever recorded
        st.execute("""
            CREATE TABLE IF NOT EXISTS transactions (
                txn_id      INTEGER PRIMARY KEY AUTOINCREMENT,
                txn_uuid    TEXT    NOT NULL UNIQUE,
                product_id  INTEGER NOT NULL REFERENCES products(product_id),
                user_id     INTEGER NOT NULL REFERENCES users(user_id),
                txn_type    TEXT    NOT NULL,
                quantity    INTEGER NOT NULL,
                notes       TEXT,
                timestamp   TEXT    DEFAULT (datetime('now')),
                synced      INTEGER NOT NULL DEFAULT 0
            )
        """);

        // Purchase orders - drafted when stock is low
        st.execute("""
            CREATE TABLE IF NOT EXISTS purchase_orders (
                order_id   INTEGER PRIMARY KEY AUTOINCREMENT,
                product_id INTEGER NOT NULL REFERENCES products(product_id),
                quantity   INTEGER NOT NULL,
                status     TEXT    NOT NULL DEFAULT 'PENDING',
                created_by INTEGER NOT NULL REFERENCES users(user_id),
                created_at TEXT    DEFAULT (datetime('now'))
            )
        """);

        // Sync log - history of every sync attempt
        st.execute("""
            CREATE TABLE IF NOT EXISTS sync_log (
                sync_id      INTEGER PRIMARY KEY AUTOINCREMENT,
                txn_uuid     TEXT    NOT NULL,
                status       TEXT    NOT NULL,
                error_msg    TEXT,
                attempted_at TEXT    DEFAULT (datetime('now'))
            )
        """);

        // Index to speed up finding unsynced transactions
        st.execute("""
            CREATE INDEX IF NOT EXISTS idx_pending
            ON transactions(synced)
        """);

        st.close();
        System.out.println("Database tables ready.");
    }

    private static void createDefaultAdmin() throws SQLException {
        // Only add the admin if the users table is completely empty
        Statement st = connection.createStatement();
        var rs = st.executeQuery("SELECT COUNT(*) FROM users");
        int count = rs.next() ? rs.getInt(1) : 0;
        rs.close();

        if (count == 0) {
            // Hash the password before storing it
            String hash = BCrypt.hashpw("admin123", BCrypt.gensalt());
            st.execute("INSERT INTO users (username, password_hash, full_name, role) "
                     + "VALUES ('admin', '" + hash + "', 'Administrator', 'MANAGER')");
            System.out.println("Default admin created. Username: admin | Password: admin123");
            System.out.println("PLEASE CHANGE THIS PASSWORD AFTER FIRST LOGIN.");
        }
        st.close();
    }
}