package model;

public class RechargeTransaction extends Transaction {

    public RechargeTransaction(
            String transactionId,
            String walletId,
            long amount,
            long balanceAfter,
            String status) {

        super(transactionId, walletId, amount, balanceAfter, status);
    }
}