package com.nims.sync;

import com.nims.dao.TransactionDAO;
import com.nims.model.Transaction;
import com.nims.util.ConfigLoader;
import javafx.application.Platform;
import javafx.scene.control.Label;
import java.sql.*;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * SyncEngine - the background sync thread.
 *
 * This runs quietly in the background every 30 seconds.
 * When internet is available, it pushes all unsent transactions
 * from SQLite to the PostgreSQL cloud database.
 *
 * It updates the sync status label on the dashboard so the user
 * can always see what is happening.
 */
public class SyncEngine {

    private final TransactionDAO transactionDAO = new TransactionDAO();
    private ScheduledExecutorService scheduler;
    private Label syncStatusLabel; // Reference to the dashboard label

    /** Call this after login to start the sync engine */
    public void start(Label statusLabel) {
        this.syncStatusLabel = statusLabel;

        // Create a single background thread that runs every 30 seconds
        scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread t = new Thread(runnable, "NIMS-SyncThread");
            t.setDaemon(true); // Stops automatically when app closes
            return t;
        });

        scheduler.scheduleWithFixedDelay(this::runSyncCycle, 5, 30, TimeUnit.SECONDS);
        System.out.println("Sync engine started.");
    }

    /** Call this when the application is closing */
    public void stop() {
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
    }

    /**
     * One sync cycle. This runs every 30 seconds.
     * All exceptions are caught here so the thread never crashes.
     */
    private void runSyncCycle() {
        try {
            // Try to get a connection to PostgreSQL
            Connection cloudConn = getCloudConnection();
            if (cloudConn == null) {
                updateStatus("OFFLINE", "red");
                return;
            }

            // Get all transactions not yet sent to the cloud
            List<Transaction> pending = transactionDAO.getPendingTransactions();

            if (pending.isEmpty()) {
                updateStatus("SYNCED", "green");
                cloudConn.close();
                return;
            }

            updateStatus("SYNCING...", "orange");

            int successCount = 0;
            for (Transaction txn : pending) {
                boolean pushed = pushToCloud(cloudConn, txn);
                if (pushed) {
                    transactionDAO.markSynced(txn.getTxnUuid());
                    successCount++;
                }
            }

            cloudConn.close();

            if (successCount == pending.size()) {
                updateStatus("SYNCED", "green");
            } else {
                updateStatus("PARTIAL SYNC", "orange");
            }

        } catch (Exception e) {
            // Never let any exception stop the sync engine
            System.err.println("Sync cycle error: " + e.getMessage());
            updateStatus("OFFLINE", "red");
        }
    }

    /**
     * Pushes one transaction to PostgreSQL.
     * Uses ON CONFLICT DO NOTHING so if it's already there, no error occurs.
     * Returns true if the push succeeded (even if it was already there).
     */
    private boolean pushToCloud(Connection cloudConn, Transaction txn) {
        String sql = """
            INSERT INTO transactions
                (txn_uuid, product_id, branch_id, txn_type, quantity, notes, timestamp)
            VALUES (CAST(? AS UUID), ?, 1, ?, ?, ?, CAST(? AS TIMESTAMP))
            ON CONFLICT (txn_uuid) DO NOTHING
        """;
        try {
            PreparedStatement ps = cloudConn.prepareStatement(sql);
            ps.setString(1, txn.getTxnUuid());
            ps.setInt(2,    txn.getProductId());
            ps.setString(3, txn.getTxnType());
            ps.setInt(4,    txn.getQuantity());
            ps.setString(5, txn.getNotes());
            ps.setString(6, txn.getTimestamp());
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.err.println("Failed to push " + txn.getTxnUuid() + ": " + e.getMessage());
            return false;
        }
    }

    /** Try to connect to the PostgreSQL cloud database. Returns null if offline. */
    private Connection getCloudConnection() {
        try {
            String url  = ConfigLoader.get("db.cloud.url");
            String user = ConfigLoader.get("db.cloud.user");
            String pass = ConfigLoader.get("db.cloud.password");

            if (url.isBlank()) return null; // Not configured yet

            Connection conn = DriverManager.getConnection(url, user, pass);
            conn.setNetworkTimeout(Executors.newSingleThreadExecutor(), 5000);
            return conn;
        } catch (Exception e) {
            return null; // Offline or credentials wrong
        }
    }

    /** Safely update the sync status label on the JavaFX UI thread */
    private void updateStatus(String text, String color) {
        if (syncStatusLabel == null) return;
        Platform.runLater(() -> {
            syncStatusLabel.setText(text);
            syncStatusLabel.setStyle("-fx-text-fill: " + color + "; -fx-font-weight: bold;");
        });
    }
}