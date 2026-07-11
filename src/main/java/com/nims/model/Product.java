package com.nims.model;

/**
 * Product - represents one item in the stock catalogue.
 */
public class Product {
    private int productId;
    private String name;
    private String sku;
    private String barcode;
    private String category;
    private String unit;
    private int minThreshold;
    private int reorderQty;
    private int currentQuantity; // Joined from stock_levels

    public Product(int productId, String name, String sku, String barcode, String category,
                   String unit, int minThreshold, int reorderQty) {
        this.productId = productId;
        this.name = name;
        this.sku = sku;
        this.barcode = barcode;
        this.category = category;
        this.unit = unit;
        this.minThreshold = minThreshold;
        this.reorderQty = reorderQty;
    }

    // Getters
    public int    getProductId()      { return productId; }
    public String getName()           { return name; }
    public String getSku()            { return sku; }
    public String getBarcode()        { return barcode; }
    public String getCategory()       { return category; }
    public String getUnit()           { return unit; }
    public int    getMinThreshold()   { return minThreshold; }
    public int    getReorderQty()     { return reorderQty; }
    public int    getCurrentQuantity(){ return currentQuantity; }

    // Setter for stock quantity (set after joining with stock_levels)
    public void setCurrentQuantity(int qty) { this.currentQuantity = qty; }

    // Returns "LOW" if below threshold, "OK" if fine
    public String getStatus() {
        return currentQuantity <= minThreshold ? "LOW" : "OK";
    }
}