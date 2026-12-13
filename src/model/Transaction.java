package model;

import java.time.LocalDateTime;

public abstract class Transaction {
// Avoid using private String transactionId; bcz because the transaction record should not change after creation and if we don't use final then it becomes mutable means it can change over time.
    private final String transactionId;
    private final String walletId;
    private final long amount;
    private final long balanceAfter;
    private final String status;
    private final LocalDateTime timestamp;

    public Transaction(
            String transactionId,
            String walletId,
            long amount,
            long balanceAfter,
            String status) {

        this(transactionId, walletId, amount, balanceAfter, status, LocalDateTime.now());
    }

    public Transaction(
            String transactionId,
            String walletId,
            long amount,
            long balanceAfter,
            String status,
            LocalDateTime timestamp) {

        this.transactionId = transactionId;
        this.walletId = walletId;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.status = status;
        this.timestamp = timestamp;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public String getWalletId() {
        return walletId;
    }

    public long getAmount() {
        return amount;
    }

    public long getBalanceAfter() {
        return balanceAfter;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }
}
