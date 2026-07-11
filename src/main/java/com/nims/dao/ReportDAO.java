package com.nims.dao;

import com.nims.util.DatabaseManager;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Holds one row of data for the reports screen.
 * A simple inner class so we don't need a separate model file.
 */
public class ReportDAO {

    public static class ReportRow {
        public String productName, sku, txnType, notes, performedBy, timestamp, syncStatus;
        public int quantity;
    }

    /** Get all transactions between two dates, joined with product and user info */
    public List<ReportRow> getByDateRange(String fromDate, String toDate) throws SQLException {
        String sql = """
            SELECT t.txn_type, t.quantity, t.notes, t.timestamp,
                   t.synced,
                   p.name as product_name, p.sku,
                   u.username as performed_by
            FROM transactions t
            JOIN products p ON t.product_id = p.product_id
            JOIN users    u ON t.user_id    = u.user_id
            WHERE date(t.timestamp) BETWEEN date(?) AND date(?)
            ORDER BY t.timestamp DESC
        """;
        List<ReportRow> list = new ArrayList<>();
        Connection conn = DatabaseManager.getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setString(1, fromDate);
        ps.setString(2, toDate);
        ResultSet rs = ps.executeQuery();
        while (rs.next()) {
            ReportRow row = new ReportRow();
            row.productName  = rs.getString("product_name");
            row.sku          = rs.getString("sku");
            row.txnType      = rs.getString("txn_type");
            row.quantity     = rs.getInt("quantity");
            row.notes        = rs.getString("notes") != null ? rs.getString("notes") : "";
            row.performedBy  = rs.getString("performed_by");
            row.timestamp    = rs.getString("timestamp");
            row.syncStatus   = rs.getInt("synced") == 1 ? "SYNCED" : "PENDING";
            list.add(row);
        }
        return list;
    }
}