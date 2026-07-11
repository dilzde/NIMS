package com.nims.service;

import com.nims.dao.ProductDAO;
import com.nims.model.Product;
import java.util.List;

public class ProductService {

    private final ProductDAO productDAO = new ProductDAO();

    /** Get every product with its current stock quantity */
    public List<Product> getAllWithStock() {
        try {
            return productDAO.getAllWithStock();
        } catch (Exception e) {
            throw new RuntimeException("Could not load products: " + e.getMessage());
        }
    }

    /** Search products by name, SKU or barcode */
    public List<Product> search(String term) {
        try {
            return productDAO.search(term);
        } catch (Exception e) {
            throw new RuntimeException("Search failed: " + e.getMessage());
        }
    }

    /** Find a product by exact barcode match */
    public Product findByBarcode(String barcode) {
        try {
            return productDAO.findByBarcode(barcode);
        } catch (Exception e) {
            throw new RuntimeException("Could not find product by barcode: " + e.getMessage());
        }
    }

    /** Add a new product. Throws clear errors for duplicate SKU or blank fields. */
    public void addProduct(String name, String sku, String barcode, String category,
                           String unit, int minThreshold, int reorderQty) {
        if (name == null || name.isBlank())     throw new RuntimeException("Product name is required.");
        if (sku  == null || sku.isBlank())      throw new RuntimeException("SKU is required.");
        if (category == null || category.isBlank()) throw new RuntimeException("Category is required.");
        if (minThreshold < 0)                   throw new RuntimeException("Threshold cannot be negative.");

        try {
            productDAO.insert(name.trim(), sku.trim().toUpperCase(), barcode,
                              category.trim(), unit.trim(), minThreshold, reorderQty);
        } catch (Exception e) {
            if (e.getMessage() != null && e.getMessage().contains("UNIQUE")) {
                if (e.getMessage().contains("barcode")) {
                    throw new RuntimeException("A product with barcode '" + barcode + "' already exists.");
                }
                throw new RuntimeException("A product with SKU '" + sku + "' already exists.");
            }
            throw new RuntimeException("Could not add product: " + e.getMessage());
        }
    }

    /** Get products that are at or below their minimum threshold */
    public List<Product> getLowStockProducts() {
        try {
            return productDAO.getLowStockProducts();
        } catch (Exception e) {
            throw new RuntimeException("Could not load alerts: " + e.getMessage());
        }
    }
}