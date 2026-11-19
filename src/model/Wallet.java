package model;

public class Wallet {
    private String walletId;
    private String ownerId;
    private long balance;

    public Wallet(String walletId, String ownerId){
        this.walletId = walletId;
        this.ownerId = ownerId;
        this.balance = 0;
    }

    public String getWalletId() {
        return walletId;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public long getBalance() {
        return balance;
    }

    public void credit(long amount){
        if (amount <= 0) {
            throw new InvalidInputException("Amount must be positive");
        }

        balance = Math.addExact(balance, amount);
    }

    public void debit(long amount){
        if (amount <= 0) {
            throw new InvalidInputException("Amount must be positive");
        }
        if (balance < amount) {
            throw new InsufficientBalanceException("Insufficient balance");
        }

        balance = balance - amount;
    }
}
