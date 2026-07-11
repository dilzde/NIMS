package com.nims.service;

import com.nims.dao.ProductDAO;
import com.nims.dao.TransferDAO;
import com.nims.model.Branch;
import com.nims.model.Transfer;
import com.nims.util.ConfigLoader;
import java.util.List;
import java.util.UUID;

public class TransferService {

    private final TransferDAO transferDAO = new TransferDAO();
    private final ProductDAO productDAO = new ProductDAO();

    public List<Branch> getAllBranches() {
        try {
            return transferDAO.getAllBranches();
        } catch (Exception e) {
            throw new RuntimeException("Could not load branches: " + e.getMessage());
        }
    }

    public void createTransfer(int productId, int quantity, int toBranchId, String notes, int userId) {
        if (quantity <= 0) {
            throw new RuntimeException("Quantity must be greater than 0.");
        }
        if (toBranchId == ConfigLoader.getBranchId()) {
            throw new RuntimeException("Cannot transfer to the same branch.");
        }

        try {
            int currentQty = productDAO.getCurrentQuantity(productId);
            if (currentQty < quantity) {
                throw new RuntimeException("Not enough stock. You have " + currentQty + " available.");
            }

            Transfer t = new Transfer(
                0, UUID.randomUUID().toString(), productId, quantity,
                ConfigLoader.getBranchId(), toBranchId, "PENDING", notes,
                userId, null, null, null
            );
            transferDAO.createOutgoingTransfer(t);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Transfer failed: " + e.getMessage());
        }
    }

    public List<Transfer> getIncomingPending() {
        try {
            return transferDAO.getIncomingPending(ConfigLoader.getBranchId());
        } catch (Exception e) {
            throw new RuntimeException("Could not load pending transfers: " + e.getMessage());
        }
    }

    public void confirmReceipt(int transferId, int productId, int quantity, int userId) {
        try {
            transferDAO.confirmReceipt(transferId, productId, quantity, userId);
        } catch (Exception e) {
            throw new RuntimeException("Could not confirm receipt: " + e.getMessage());
        }
    }
}
