package com.nims.service;

import com.nims.dao.ProductDAO;
import com.nims.dao.TransactionDAO;
import com.nims.model.Transaction;
import java.util.UUID;

/**
 * StockService - the core business logic for stock movements.
 *
 * This handles RECEIVE (goods in) and DEDUCT (goods out).
 * It validates the input, generates the UUID, and calls the DAO
 * to write both the transaction and the stock level update together.
 */
public class StockService {

    private final TransactionDAO transactionDAO = new TransactionDAO();
    private final ProductDAO productDAO = new ProductDAO();

    /**
     * Records stock coming IN (e.g. delivery from a supplier).
     * Increases the product's stock level by the given quantity.
     */
    public void receiveStock(int productId, int quantity,
                             String notes, int userId) {
        if (quantity <= 0) {
            throw new RuntimeException("Quantity must be greater than zero.");
        }

        // Every transaction gets a unique ID for cloud sync
        String uuid = UUID.randomUUID().toString();

        Transaction txn = new Transaction(
            uuid, productId, userId, "RECEIVE", quantity, notes
        );

        try {
            // +quantity because stock is going up
            transactionDAO.insertWithStockUpdate(txn, +quantity);
        } catch (Exception e) {
            throw new RuntimeException("Could not receive stock: " + e.getMessage());
        }
    }

    /**
     * Records stock going OUT (sale, damage, wastage, transfer).
     * Decreases the product's stock level by the given quantity.
     * Throws an error if there is not enough stock.
     */
    public void deductStock(int productId, int quantity,
                            String reason, String notes, int userId) {
        if (quantity <= 0) {
            throw new RuntimeException("Quantity must be greater than zero.");
        }

        try {
            // Check current stock before doing anything
            int currentStock = productDAO.getCurrentQuantity(productId);

            if (currentStock < quantity) {
                throw new RuntimeException(
                    "Not enough stock. Current: " + currentStock
                  + ", Requested: " + quantity
                );
            }

            String uuid = UUID.randomUUID().toString();
            Transaction txn = new Transaction(
                uuid, productId, userId, "DEDUCT", quantity,
                reason + (notes != null ? " - " + notes : "")
            );

            // -quantity because stock is going down
            transactionDAO.insertWithStockUpdate(txn, -quantity);

        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Could not deduct stock: " + e.getMessage());
        }
    }
}