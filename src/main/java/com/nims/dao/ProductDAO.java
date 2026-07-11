package com.nims.dao;

import com.nims.model.Product;
import com.nims.util.DatabaseManager;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * ProductDAO - all database operations for products and stock_levels.
 */
public class ProductDAO {

    /**
     * Get all products with their current stock quantity.
     * This joins products with stock_levels to show quantity in one call.
     */
    public List<Product> getAllWithStock() throws SQLException {
        String sql = """
            SELECT p.*, COALESCE(s.current_quantity, 0) as qty
            FROM products p
            LEFT JOIN stock_levels s ON p.product_id = s.product_id
            ORDER BY p.name
        """;
        List<Product> list = new ArrayList<>();
        Connection conn = DatabaseManager.getConnection();
        Statement st = conn.createStatement();
        ResultSet rs = st.executeQuery(sql);

        while (rs.next()) {
            Product p = new Product(
                rs.getInt("product_id"),
                rs.getString("name"),
                rs.getString("sku"),
                rs.getString("barcode"),
                rs.getString("category"),
                rs.getString("unit"),
                rs.getInt("min_threshold"),
                rs.getInt("reorder_qty")
            );
            p.setCurrentQuantity(rs.getInt("qty"));
            list.add(p);
        }
        return list;
    }

    /** Search products by name, SKU or barcode (partial match) */
    public List<Product> search(String term) throws SQLException {
        String sql = """
            SELECT p.*, COALESCE(s.current_quantity, 0) as qty
            FROM products p
            LEFT JOIN stock_levels s ON p.product_id = s.product_id
            WHERE p.name LIKE ? OR p.sku LIKE ? OR p.barcode LIKE ?
            ORDER BY p.name
        """;
        List<Product> list = new ArrayList<>();
        Connection conn = DatabaseManager.getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        String pattern = "%" + term + "%";
        ps.setString(1, pattern);
        ps.setString(2, pattern);
        ps.setString(3, pattern);
        ResultSet rs = ps.executeQuery();

        while (rs.next()) {
            Product p = new Product(
                rs.getInt("product_id"), rs.getString("name"),
                rs.getString("sku"), rs.getString("barcode"), rs.getString("category"),
                rs.getString("unit"),   rs.getInt("min_threshold"),
                rs.getInt("reorder_qty")
            );
            p.setCurrentQuantity(rs.getInt("qty"));
            list.add(p);
        }
        return list;
    }

    /** Find a product by exact barcode match */
    public Product findByBarcode(String barcode) throws SQLException {
        if (barcode == null || barcode.trim().isEmpty()) return null;
        String sql = """
            SELECT p.*, COALESCE(s.current_quantity, 0) as qty
            FROM products p
            LEFT JOIN stock_levels s ON p.product_id = s.product_id
            WHERE p.barcode = ?
        """;
        Connection conn = DatabaseManager.getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setString(1, barcode.trim());
        ResultSet rs = ps.executeQuery();

        if (rs.next()) {
            Product p = new Product(
                rs.getInt("product_id"), rs.getString("name"),
                rs.getString("sku"), rs.getString("barcode"), rs.getString("category"),
                rs.getString("unit"), rs.getInt("min_threshold"),
                rs.getInt("reorder_qty")
            );
            p.setCurrentQuantity(rs.getInt("qty"));
            return p;
        }
        return null;
    }

    /**
     * Save a new product. Also creates the stock_levels row with qty=0.
     * Both inserts happen in one transaction so they succeed or fail together.
     */
    public void insert(String name, String sku, String barcode, String category,
                       String unit, int minThreshold,
                       int reorderQty) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        conn.setAutoCommit(false); // Start transaction
        try {
            // Insert the product
            PreparedStatement ps1 = conn.prepareStatement(
                "INSERT INTO products (name, sku, barcode, category, unit, min_threshold, reorder_qty) "
              + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS
            );
            ps1.setString(1, name);
            ps1.setString(2, sku);
            ps1.setString(3, (barcode == null || barcode.isBlank()) ? null : barcode.trim());
            ps1.setString(4, category);
            ps1.setString(5, unit);
            ps1.setInt(6, minThreshold);
            ps1.setInt(7, reorderQty);
            ps1.executeUpdate();

            // Get the new product's ID
            ResultSet keys = ps1.getGeneratedKeys();
            int newProductId = keys.next() ? keys.getInt(1) : -1;

            // Create the stock_levels row starting at 0
            PreparedStatement ps2 = conn.prepareStatement(
                "INSERT INTO stock_levels (product_id, current_quantity) VALUES (?, 0)"
            );
            ps2.setInt(1, newProductId);
            ps2.executeUpdate();

            conn.commit(); // Both succeeded - save both
        } catch (SQLException e) {
            conn.rollback(); // Something failed - undo both
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    /** Get the current stock quantity for one product */
    public int getCurrentQuantity(int productId) throws SQLException {
        String sql = "SELECT current_quantity FROM stock_levels WHERE product_id = ?";
        Connection conn = DatabaseManager.getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setInt(1, productId);
        ResultSet rs = ps.executeQuery();
        return rs.next() ? rs.getInt(1) : 0;
    }

    /** Get all products that are at or below their minimum threshold */
    public List<Product> getLowStockProducts() throws SQLException {
        String sql = """
            SELECT p.*, s.current_quantity as qty
            FROM products p
            JOIN stock_levels s ON p.product_id = s.product_id
            WHERE s.current_quantity <= p.min_threshold
            ORDER BY s.current_quantity ASC
        """;
        List<Product> list = new ArrayList<>();
        Connection conn = DatabaseManager.getConnection();
        Statement st = conn.createStatement();
        ResultSet rs = st.executeQuery(sql);
        while (rs.next()) {
            Product p = new Product(
                rs.getInt("product_id"), rs.getString("name"),
                rs.getString("sku"), rs.getString("barcode"), rs.getString("category"),
                rs.getString("unit"),   rs.getInt("min_threshold"),
                rs.getInt("reorder_qty")
            );
            p.setCurrentQuantity(rs.getInt("qty"));
            list.add(p);
        }
        return list;
    }
}