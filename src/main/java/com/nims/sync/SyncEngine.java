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

            updateStatus("SYNCING...", "orange");

            // 1. Push pending transactions
            List<Transaction> pendingTxns = transactionDAO.getPendingTransactions();
            for (Transaction txn : pendingTxns) {
                if (pushToCloud(cloudConn, txn)) {
                    transactionDAO.markSynced(txn.getTxnUuid());
                }
            }

            // 2. Push unsent transfers
            pushTransfers(cloudConn);

            // 3. Pull incoming transfers
            pullTransfers(cloudConn, ConfigLoader.getBranchId());

            cloudConn.close();
            updateStatus("SYNCED", "green");

        } catch (Exception e) {
            // Never let any exception stop the sync engine
            System.err.println("Sync cycle error: " + e.getMessage());
            updateStatus("OFFLINE", "red");
        }
    }

    private void pushTransfers(Connection cloudConn) {
        String fetchLocal = "SELECT * FROM transfers WHERE synced = 0";
        try (Connection localConn = com.nims.util.DatabaseManager.getConnection();
             PreparedStatement ps = localConn.prepareStatement(fetchLocal);
             ResultSet rs = ps.executeQuery()) {
             
             while(rs.next()) {
                 com.nims.model.Transfer t = new com.nims.model.Transfer(
                    rs.getInt("transfer_id"), rs.getString("transfer_uuid"), rs.getInt("product_id"),
                    rs.getInt("quantity"), rs.getInt("from_branch_id"), rs.getInt("to_branch_id"),
                    rs.getString("status"), rs.getString("notes"), rs.getInt("created_by"),
                    rs.getString("created_at"), (Integer) rs.getObject("received_by"), rs.getString("received_at")
                 );
                 if (pushTransferToCloud(cloudConn, t)) {
                     // mark synced
                     try (PreparedStatement update = localConn.prepareStatement("UPDATE transfers SET synced = 1 WHERE transfer_uuid = ?")) {
                         update.setString(1, t.getTransferUuid());
                         update.executeUpdate();
                     }
                 }
             }
        } catch (Exception e) {
            System.err.println("Failed to push transfers: " + e.getMessage());
        }
    }

    private boolean pushTransferToCloud(Connection cloudConn, com.nims.model.Transfer t) {
        String sql = """
            INSERT INTO transfers (transfer_uuid, product_id, quantity, from_branch_id, to_branch_id,
                 status, notes, created_by, created_at, received_by, received_at)
            VALUES (CAST(? AS UUID), ?, ?, ?, ?, ?, ?, ?, CAST(? AS TIMESTAMP), ?, CAST(? AS TIMESTAMP))
            ON CONFLICT (transfer_uuid) DO UPDATE SET 
                 status = excluded.status,
                 received_by = excluded.received_by,
                 received_at = excluded.received_at
        """;
        try (PreparedStatement ps = cloudConn.prepareStatement(sql)) {
            ps.setString(1, t.getTransferUuid());
            ps.setInt(2, t.getProductId());
            ps.setInt(3, t.getQuantity());
            ps.setInt(4, t.getFromBranchId());
            ps.setInt(5, t.getToBranchId());
            ps.setString(6, t.getStatus());
            ps.setString(7, t.getNotes());
            ps.setInt(8, t.getCreatedBy());
            ps.setString(9, t.getCreatedAt());
            ps.setObject(10, t.getReceivedBy());
            ps.setString(11, t.getReceivedAt());
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.err.println("Failed to push transfer " + t.getTransferUuid() + ": " + e.getMessage());
            return false;
        }
    }

    private void pullTransfers(Connection cloudConn, int branchId) {
        String sql = "SELECT * FROM transfers WHERE to_branch_id = ?";
        try (PreparedStatement ps = cloudConn.prepareStatement(sql)) {
            ps.setInt(1, branchId);
            try (ResultSet rs = ps.executeQuery()) {
                com.nims.dao.TransferDAO transferDAO = new com.nims.dao.TransferDAO();
                while(rs.next()) {
                    com.nims.model.Transfer t = new com.nims.model.Transfer(
                        0, rs.getString("transfer_uuid"), rs.getInt("product_id"),
                        rs.getInt("quantity"), rs.getInt("from_branch_id"), rs.getInt("to_branch_id"),
                        rs.getString("status"), rs.getString("notes"), rs.getInt("created_by"),
                        rs.getString("created_at"), (Integer) rs.getObject("received_by"), rs.getString("received_at")
                    );
                    transferDAO.insertIfNotExists(t);
                }
            }
        } catch (Exception e) {
            System.err.println("Failed to pull transfers: " + e.getMessage());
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
            VALUES (CAST(? AS UUID), ?, ?, ?, ?, ?, CAST(? AS TIMESTAMP))
            ON CONFLICT (txn_uuid) DO NOTHING
        """;
        try {
            PreparedStatement ps = cloudConn.prepareStatement(sql);
            ps.setString(1, txn.getTxnUuid());
            ps.setInt(2,    txn.getProductId());
            ps.setInt(3,    ConfigLoader.getBranchId()); // Fix branch_id from 1 to actual branch ID
            ps.setString(4, txn.getTxnType());
            ps.setInt(5,    txn.getQuantity());
            ps.setString(6, txn.getNotes());
            ps.setString(7, txn.getTimestamp());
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