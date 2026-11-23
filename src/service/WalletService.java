package service;

import model.RecordNotFoundException;
import model.Wallet;
import model.RechargeTransaction;
import model.Transaction;

import java.util.ArrayList;
import java.util.List;

import storage.InMemoryStore;

public class WalletService {
    private final InMemoryStore store;

    public WalletService(InMemoryStore store) {
        this.store = store;
    }

    public Wallet create(String ownerId) {
        String walletId = "WAL-" + (store.getWallets().size() + 101);

        Wallet wallet = new Wallet(walletId, ownerId);

        store.addWallet(wallet);

        return wallet;
    }

    public Wallet find(String walletId) {

        Wallet wallet = store.getWallet(walletId);

        if (wallet == null) {
            throw new RecordNotFoundException("Wallet not found");
        }

        return wallet;
    }

    public List<Wallet> list() {
        return store.getWallets();
    }

    public List<Wallet> byOwner(String ownerId) {

        List<Wallet> result = new ArrayList<>();

        for (Wallet wallet : store.getWallets()) {

            if (wallet.getOwnerId().equals(ownerId)) {
                result.add(wallet);
            }
        }

        return result;
    }

    public Wallet recharge(String walletId, long amount) {

        Wallet wallet = find(walletId);

        // Recharge wallet
        wallet.credit(amount);

        // Create recharge transaction
        String transactionId = "TXN-" + (store.getTransactions().size() + 101);

        RechargeTransaction transaction = new RechargeTransaction(
                transactionId,
                walletId,
                amount,
                wallet.getBalance(),
                "SUCCESS"
        );

        // Save transaction
        store.addTransaction(transaction);

        return wallet;
    }

    public List<Wallet> lowBalance(long threshold) {

        List<Wallet> result = new ArrayList<>();

        for (Wallet wallet : store.getWallets()) {

            if (wallet.getBalance() < threshold) {
                result.add(wallet);
            }
        }

        return result;
    }

    public List<Transaction> history(String walletId) {

        // Check whether wallet exists
        find(walletId);

        List<Transaction> result = new ArrayList<>();

        for (Transaction transaction : store.getTransactions()) {

            if (transaction.getWalletId().equals(walletId)) {
                result.add(transaction);
            }
        }

        return result;
    }


}
