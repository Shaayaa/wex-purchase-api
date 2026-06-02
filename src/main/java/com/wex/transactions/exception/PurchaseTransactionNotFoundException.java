package com.wex.transactions.exception;

import java.util.UUID;

public class PurchaseTransactionNotFoundException extends RuntimeException {

    private final UUID transactionId;

    public PurchaseTransactionNotFoundException(UUID transactionId) {
        super(String.format("Purchase transaction not found with id: %s", transactionId));
        this.transactionId = transactionId;
    }

    public UUID getTransactionId() {
        return transactionId;
    }
}
