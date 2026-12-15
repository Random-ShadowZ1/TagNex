package model;

public class TollReceipt {

    private final TollTransaction transaction;
    private final boolean replay;

    public TollReceipt(TollTransaction transaction) {
        this(transaction,false);
    }

    public TollReceipt(TollTransaction transaction, boolean replay) {
        if (transaction == null) {
            throw new IllegalArgumentException("Transaction cannot be null");
        }

        this.transaction = transaction;
        this.replay = replay;
    }

    public TollTransaction getTransaction() {
        return transaction;
    }

    public boolean isReplay() {
        return replay;
    }

    @Override
    public String toString() {
        return "TollReceipt{" +
                "transaction=" + transaction +
                ", replay=" + replay +
                '}';
    }
}
