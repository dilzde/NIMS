package com.nims.model;

public class StockLevel {
    private int productId;
    private int currentQuantity;
    private String lastUpdated;

    public StockLevel(int productId, int currentQuantity, String lastUpdated) {
        this.productId = productId;
        this.currentQuantity = currentQuantity;
        this.lastUpdated = lastUpdated;
    }

    public int    getProductId()       { return productId; }
    public int    getCurrentQuantity() { return currentQuantity; }
    public String getLastUpdated()     { return lastUpdated; }
}