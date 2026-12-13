
package model;

import java.time.LocalDateTime;

public class TollTransaction extends Transaction {

    private final String passageId;
    private final String tagId;
    private final String plazaId;
    private final String laneId;
    private final String message;

    public TollTransaction(
            String transactionId,
            String walletId,
            long amount,
            long balanceAfter,
            TransactionStatus status,
            String passageId,
            String tagId,
            String plazaId,
            String laneId,
            String message) {

        super(transactionId, walletId, amount, balanceAfter,
                status.name());

        this.passageId = passageId;
        this.tagId = tagId;
        this.plazaId = plazaId;
        this.laneId = laneId;
        this.message = message;
    }

    public TollTransaction(
            String transactionId,
            String walletId,
            long amount,
            long balanceAfter,
            TransactionStatus status,
            String passageId,
            String tagId,
            String plazaId,
            String laneId,
            String message,
            LocalDateTime timestamp) {

        super(transactionId, walletId, amount, balanceAfter,
                status.name(), timestamp);

        this.passageId = passageId;
        this.tagId = tagId;
        this.plazaId = plazaId;
        this.laneId = laneId;
        this.message = message;
    }

    public String getPassageId() {
        return passageId;
    }

    public String getTagId() {
        return tagId;
    }

    public String getPlazaId() {
        return plazaId;
    }

    public String getLaneId() {
        return laneId;
    }

    public String getMessage() {
        return message;
    }

    @Override
    public String toString() {
        return "TollTransaction{" +
                "transactionId='" + getTransactionId() + '\'' +
                ", passageId='" + passageId + '\'' +
                ", tagId='" + tagId + '\'' +
                ", plazaId='" + plazaId + '\'' +
                ", laneId='" + laneId + '\'' +
                ", amount=" + getAmount() +
                ", balanceAfter=" + getBalanceAfter() +
                ", status='" + getStatus() + '\'' +
                ", message='" + message + '\'' +
                '}';
    }
}
