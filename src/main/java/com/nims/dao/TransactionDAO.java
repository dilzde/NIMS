package com.nims.dao;

import com.nims.model.Transaction;
import com.nims.util.DatabaseManager;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * TransactionDAO - saves and retrieves stock transactions.
 *
 * The most important method here is insertWithStockUpdate().
 * It writes the transaction AND updates the stock level in ONE
 * database operation so they can never get out of sync.
 */
public class TransactionDAO {

    /**
     * Saves a transaction and updates the stock level at the same time.
     * quantityDelta is positive for RECEIVE (+50) and negative for DEDUCT (-20).
     *
     * If either write fails, BOTH are rolled back so the data stays clean.
     */
    public void insertWithStockUpdate(Transaction txn,
                                      int quantityDelta) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        conn.setAutoCommit(false); // Start transaction block

        try {
            // Step 1: Write the transaction record
            PreparedStatement ps1 = conn.prepareStatement(
                "INSERT INTO transactions "
              + "(txn_uuid, product_id, user_id, txn_type, quantity, notes, synced) "
              + "VALUES (?, ?, ?, ?, ?, ?, 0)"
            );
            ps1.setString(1, txn.getTxnUuid());
            ps1.setInt(2,    txn.getProductId());
            ps1.setInt(3,    txn.getUserId());
            ps1.setString(4, txn.getTxnType());
            ps1.setInt(5,    txn.getQuantity());
            ps1.setString(6, txn.getNotes());
            ps1.executeUpdate();

            // Step 2: Update the stock level (+ for receive, - for deduct)
            PreparedStatement ps2 = conn.prepareStatement(
                "UPDATE stock_levels "
              + "SET current_quantity = current_quantity + ?, "
              + "    last_updated = datetime('now') "
              + "WHERE product_id = ?"
            );
            ps2.setInt(1, quantityDelta);
            ps2.setInt(2, txn.getProductId());
            ps2.executeUpdate();

            conn.commit(); // Both worked - save everything

        } catch (SQLException e) {
            conn.rollback(); // Something went wrong - undo everything
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    /** Get all transactions that have not been sent to the cloud yet */
    public List<Transaction> getPendingTransactions() throws SQLException {
        String sql = "SELECT * FROM transactions WHERE synced = 0 ORDER BY timestamp";
        List<Transaction> list = new ArrayList<>();
        Connection conn = DatabaseManager.getConnection();
        Statement st = conn.createStatement();
        ResultSet rs = st.executeQuery(sql);
        while (rs.next()) {
            list.add(new Transaction(
                rs.getInt("txn_id"),      rs.getString("txn_uuid"),
                rs.getInt("product_id"),  rs.getInt("user_id"),
                rs.getString("txn_type"), rs.getInt("quantity"),
                rs.getString("notes"),    rs.getString("timestamp"),
                rs.getInt("synced") == 1
            ));
        }
        return list;
    }

    /** Mark a transaction as successfully synced to the cloud */
    public void markSynced(String txnUuid) throws SQLException {
        String sql = "UPDATE transactions SET synced = 1 WHERE txn_uuid = ?";
        Connection conn = DatabaseManager.getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setString(1, txnUuid);
        ps.executeUpdate();
    }
}