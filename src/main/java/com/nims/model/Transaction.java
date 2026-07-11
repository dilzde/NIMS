package com.nims.model;

/**
 * Transaction - represents one stock movement (receive, deduct, etc).
 */
public class Transaction {
    private int txnId;
    private String txnUuid;    // Unique ID used for cloud sync
    private int productId;
    private int userId;
    private String txnType;    // RECEIVE, DEDUCT, TRANSFER, ADJUSTMENT
    private int quantity;
    private String notes;
    private String timestamp;
    private boolean synced;

    // Constructor for creating a new transaction (before saving to DB)
    public Transaction(String txnUuid, int productId, int userId,
                       String txnType, int quantity, String notes) {
        this.txnUuid = txnUuid;
        this.productId = productId;
        this.userId = userId;
        this.txnType = txnType;
        this.quantity = quantity;
        this.notes = notes;
        this.synced = false;
    }

    // Full constructor (when loading from DB)
    public Transaction(int txnId, String txnUuid, int productId, int userId,
                       String txnType, int quantity, String notes,
                       String timestamp, boolean synced) {
        this.txnId = txnId;
        this.txnUuid = txnUuid;
        this.productId = productId;
        this.userId = userId;
        this.txnType = txnType;
        this.quantity = quantity;
        this.notes = notes;
        this.timestamp = timestamp;
        this.synced = synced;
    }

    // Getters
    public int    getTxnId()      { return txnId; }
    public String getTxnUuid()    { return txnUuid; }
    public int    getProductId()  { return productId; }
    public int    getUserId()     { return userId; }
    public String getTxnType()    { return txnType; }
    public int    getQuantity()   { return quantity; }
    public String getNotes()      { return notes; }
    public String getTimestamp()  { return timestamp; }
    public boolean isSynced()     { return synced; }
}