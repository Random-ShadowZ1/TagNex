package model;

import java.time.LocalDateTime;

public class RechargeTransaction extends Transaction {

    public RechargeTransaction(
            String transactionId,
            String walletId,
            long amount,
            long balanceAfter,
            String status) {

        super(transactionId, walletId, amount, balanceAfter, status);
    }

    public RechargeTransaction(
            String transactionId,
            String walletId,
            long amount,
            long balanceAfter,
            String status,
            LocalDateTime timestamp) {

        super(transactionId, walletId, amount, balanceAfter, status, timestamp);
    }
}
