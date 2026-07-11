package com.nims.model;

public class Branch {
    private final int branchId;
    private final String branchName;
    public Branch(int branchId, String branchName) {
        this.branchId = branchId;
        this.branchName = branchName;
    }
    public int getBranchId() { return branchId; }
    public String getBranchName() { return branchName; }
    @Override public String toString() { return branchName; } // so it displays cleanly in a ChoiceBox
}
