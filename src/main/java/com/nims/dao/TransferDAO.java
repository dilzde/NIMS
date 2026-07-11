package com.nims.dao;

import com.nims.model.Branch;
import com.nims.model.Transfer;
import com.nims.util.DatabaseManager;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TransferDAO {

    public List<Branch> getAllBranches() throws SQLException {
        String sql = "SELECT * FROM branches ORDER BY branch_name";
        List<Branch> list = new ArrayList<>();
        Connection conn = DatabaseManager.getConnection();
        Statement st = conn.createStatement();
        ResultSet rs = st.executeQuery(sql);
        while (rs.next()) {
            list.add(new Branch(rs.getInt("branch_id"), rs.getString("branch_name")));
        }
        return list;
    }

    /**
     * Create an OUTGOING transfer: deducts stock at THIS branch immediately
     * (the goods are physically leaving now) and records a PENDING transfer
     * row that the destination branch will see once it syncs.
     */
    public void createOutgoingTransfer(Transfer t) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        conn.setAutoCommit(false);
        try {
            PreparedStatement ps1 = conn.prepareStatement("""
                INSERT INTO transfers
                    (transfer_uuid, product_id, quantity, from_branch_id, to_branch_id,
                     status, notes, created_by, synced)
                VALUES (?, ?, ?, ?, ?, 'PENDING', ?, ?, 0)
            """);
            ps1.setString(1, t.getTransferUuid());
            ps1.setInt(2, t.getProductId());
            ps1.setInt(3, t.getQuantity());
            ps1.setInt(4, t.getFromBranchId());
            ps1.setInt(5, t.getToBranchId());
            ps1.setString(6, t.getNotes());
            ps1.setInt(7, t.getCreatedBy());
            ps1.executeUpdate();

            PreparedStatement ps2 = conn.prepareStatement("""
                UPDATE stock_levels SET current_quantity = current_quantity - ?,
                       last_updated = datetime('now') WHERE product_id = ?
            """);
            ps2.setInt(1, t.getQuantity());
            ps2.setInt(2, t.getProductId());
            ps2.executeUpdate();

            conn.commit();
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    /** Transfers addressed TO this branch that are still PENDING (i.e. awaiting receipt here). */
    public List<Transfer> getIncomingPending(int thisBranchId) throws SQLException {
        String sql = "SELECT * FROM transfers WHERE to_branch_id = ? AND status = 'PENDING' ORDER BY created_at";
        List<Transfer> list = new ArrayList<>();
        Connection conn = DatabaseManager.getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setInt(1, thisBranchId);
        ResultSet rs = ps.executeQuery();
        while (rs.next()) {
            list.add(new Transfer(
                rs.getInt("transfer_id"), rs.getString("transfer_uuid"), rs.getInt("product_id"),
                rs.getInt("quantity"), rs.getInt("from_branch_id"), rs.getInt("to_branch_id"),
                rs.getString("status"), rs.getString("notes"), rs.getInt("created_by"),
                rs.getString("created_at"), (Integer) rs.getObject("received_by"), rs.getString("received_at")
            ));
        }
        return list;
    }

    /**
     * Confirm receipt: adds stock at THIS (destination) branch and marks the
     * transfer RECEIVED. This is the step that closes the loop.
     */
    public void confirmReceipt(int transferId, int productId, int quantity, int receivedByUserId) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        conn.setAutoCommit(false);
        try {
            PreparedStatement ps1 = conn.prepareStatement("""
                UPDATE transfers SET status = 'RECEIVED', received_by = ?,
                       received_at = datetime('now'), synced = 0 WHERE transfer_id = ?
            """);
            ps1.setInt(1, receivedByUserId);
            ps1.setInt(2, transferId);
            ps1.executeUpdate();

            // Make sure a stock_levels row exists at this branch for this product before adding to it
            PreparedStatement ps2 = conn.prepareStatement(
                "INSERT INTO stock_levels (product_id, current_quantity) VALUES (?, 0) " +
                "ON CONFLICT(product_id) DO NOTHING"
            );
            ps2.setInt(1, productId);
            ps2.executeUpdate();

            PreparedStatement ps3 = conn.prepareStatement("""
                UPDATE stock_levels SET current_quantity = current_quantity + ?,
                       last_updated = datetime('now') WHERE product_id = ?
            """);
            ps3.setInt(1, quantity);
            ps3.setInt(2, productId);
            ps3.executeUpdate();

            conn.commit();
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    public void insertIfNotExists(Transfer t) throws SQLException {
        String sql = """
            INSERT INTO transfers (transfer_uuid, product_id, quantity, from_branch_id, to_branch_id,
                 status, notes, created_by, created_at, received_by, received_at, synced)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1)
            ON CONFLICT(transfer_uuid) DO UPDATE SET 
                 status = excluded.status,
                 received_by = excluded.received_by,
                 received_at = excluded.received_at,
                 synced = 1
        """;
        Connection conn = DatabaseManager.getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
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
    }
}
