package com.nims.dao;

import com.nims.model.PurchaseOrder;
import com.nims.util.DatabaseManager;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PurchaseOrderDAO {

    /** Save a new draft purchase order */
    public void insert(int productId, int quantity, int createdBy) throws SQLException {
        String sql = "INSERT INTO purchase_orders (product_id, quantity, status, created_by) "
                   + "VALUES (?, ?, 'PENDING', ?)";
        Connection conn = DatabaseManager.getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setInt(1, productId);
        ps.setInt(2, quantity);
        ps.setInt(3, createdBy);
        ps.executeUpdate();
    }

    /** Get all orders (joined with product name) */
    public List<PurchaseOrder> getAll() throws SQLException {
        String sql = """
            SELECT po.*, p.name as product_name
            FROM purchase_orders po
            JOIN products p ON po.product_id = p.product_id
            ORDER BY po.created_at DESC
        """;
        List<PurchaseOrder> list = new ArrayList<>();
        Connection conn = DatabaseManager.getConnection();
        Statement st = conn.createStatement();
        ResultSet rs = st.executeQuery(sql);
        while (rs.next()) {
            list.add(new PurchaseOrder(
                rs.getInt("order_id"),
                rs.getInt("product_id"),
                rs.getString("product_name"),
                rs.getInt("quantity"),
                rs.getString("status"),
                rs.getInt("created_by"),
                rs.getString("created_at")
            ));
        }
        return list;
    }

    /** Change an order's status to APPROVED or DISMISSED */
    public void updateStatus(int orderId, String status) throws SQLException {
        String sql = "UPDATE purchase_orders SET status = ? WHERE order_id = ?";
        Connection conn = DatabaseManager.getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setString(1, status);
        ps.setInt(2, orderId);
        ps.executeUpdate();
    }
}