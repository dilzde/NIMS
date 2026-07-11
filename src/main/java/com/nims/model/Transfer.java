package com.nims.model;

public class Transfer {
    private final int transferId;
    private final String transferUuid;
    private final int productId;
    private final int quantity;
    private final int fromBranchId;
    private final int toBranchId;
    private final String status;
    private final String notes;
    private final int createdBy;
    private final String createdAt;
    private final Integer receivedBy;
    private final String receivedAt;

    public Transfer(int transferId, String transferUuid, int productId, int quantity,
                    int fromBranchId, int toBranchId, String status, String notes,
                    int createdBy, String createdAt, Integer receivedBy, String receivedAt) {
        this.transferId = transferId;
        this.transferUuid = transferUuid;
        this.productId = productId;
        this.quantity = quantity;
        this.fromBranchId = fromBranchId;
        this.toBranchId = toBranchId;
        this.status = status;
        this.notes = notes;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
        this.receivedBy = receivedBy;
        this.receivedAt = receivedAt;
    }

    public int getTransferId() { return transferId; }
    public String getTransferUuid() { return transferUuid; }
    public int getProductId() { return productId; }
    public int getQuantity() { return quantity; }
    public int getFromBranchId() { return fromBranchId; }
    public int getToBranchId() { return toBranchId; }
    public String getStatus() { return status; }
    public String getNotes() { return notes; }
    public int getCreatedBy() { return createdBy; }
    public String getCreatedAt() { return createdAt; }
    public Integer getReceivedBy() { return receivedBy; }
    public String getReceivedAt() { return receivedAt; }
}
