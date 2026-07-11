package com.nims.model;

public class PurchaseOrder {
    private int orderId;
    private int productId;
    private String productName;  // joined from products table
    private int quantity;
    private String status;       // PENDING, APPROVED, DISMISSED
    private int createdBy;
    private String createdAt;

    public PurchaseOrder(int orderId, int productId, String productName,
                         int quantity, String status,
                         int createdBy, String createdAt) {
        this.orderId = orderId;
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
        this.status = status;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
    }

    public int    getOrderId()     { return orderId; }
    public int    getProductId()   { return productId; }
    public String getProductName() { return productName; }
    public int    getQuantity()    { return quantity; }
    public String getStatus()      { return status; }
    public int    getCreatedBy()   { return createdBy; }
    public String getCreatedAt()   { return createdAt; }
}