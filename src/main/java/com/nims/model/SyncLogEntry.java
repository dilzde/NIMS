package com.nims.model;

public class SyncLogEntry {
    private int syncId;
    private String txnUuid;
    private String status;
    private String errorMsg;
    private String attemptedAt;

    public SyncLogEntry(int syncId, String txnUuid, String status,
                        String errorMsg, String attemptedAt) {
        this.syncId = syncId;
        this.txnUuid = txnUuid;
        this.status = status;
        this.errorMsg = errorMsg;
        this.attemptedAt = attemptedAt;
    }

    public int    getSyncId()      { return syncId; }
    public String getTxnUuid()     { return txnUuid; }
    public String getStatus()      { return status; }
    public String getErrorMsg()    { return errorMsg != null ? errorMsg : ""; }
    public String getAttemptedAt() { return attemptedAt; }
}