package com.nims.dao;

import com.nims.model.SyncLogEntry;
import com.nims.util.DatabaseManager;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SyncLogDAO {

    /** Record the result of a sync attempt */
    public void log(String txnUuid, String status, String errorMsg) {
        try {
            String sql = "INSERT INTO sync_log (txn_uuid, status, error_msg) VALUES (?, ?, ?)";
            Connection conn = DatabaseManager.getConnection();
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, txnUuid);
            ps.setString(2, status);
            ps.setString(3, errorMsg);
            ps.executeUpdate();
        } catch (SQLException e) {
            // Don't crash the sync engine if logging fails
            System.err.println("Could not write sync log: " + e.getMessage());
        }
    }

    /** Get all sync log entries, newest first */
    public List<SyncLogEntry> getAll() throws SQLException {
        String sql = "SELECT * FROM sync_log ORDER BY attempted_at DESC LIMIT 200";
        List<SyncLogEntry> list = new ArrayList<>();
        Connection conn = DatabaseManager.getConnection();
        Statement st = conn.createStatement();
        ResultSet rs = st.executeQuery(sql);
        while (rs.next()) {
            list.add(new SyncLogEntry(
                rs.getInt("sync_id"),
                rs.getString("txn_uuid"),
                rs.getString("status"),
                rs.getString("error_msg"),
                rs.getString("attempted_at")
            ));
        }
        return list;
    }
}