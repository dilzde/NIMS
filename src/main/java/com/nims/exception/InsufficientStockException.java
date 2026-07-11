package com.nims.exception;

public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(int productId, int current, int requested) {
        super("Not enough stock. Current: " + current + ", Requested: " + requested);
    }
}