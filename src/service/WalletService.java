package service;

import model.RecordNotFoundException;
import model.Wallet;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class WalletService {
    private final HashMap<String, Wallet> wallets;
    public WalletService(){
        wallets = new HashMap<>();
    }

    public Wallet create(String ownerId){
        String walletId = "WAL-" + (wallets.size()+101);
        Wallet wallet = new Wallet(walletId, ownerId);
        wallets.put(walletId, wallet);
        return wallet;
    }

    public Wallet find(String walletId){
        Wallet wallet = wallets.get(walletId);
        if(wallet == null){
            throw new RecordNotFoundException("Wallet not found");
        }

        return wallet;
    }

    public List<Wallet> list() {
        return new ArrayList<>(wallets.values());
    }

    public List<Wallet> byOwner(String ownerId) {

        List<Wallet> result = new ArrayList<>();

        for (Wallet wallet : wallets.values()) {

            if (wallet.getOwnerId().equals(ownerId)) {
                result.add(wallet);
            }
        }

        return result;
    }

    public Wallet recharge(String walletId, long amount) {

        Wallet wallet = find(walletId);

        wallet.credit(amount);

        return wallet;
    }

    public List<Wallet> lowBalance(long threshold) {

        List<Wallet> result = new ArrayList<>();

        for (Wallet wallet : wallets.values()) {

            if (wallet.getBalance() < threshold) {
                result.add(wallet);
            }
        }

        return result;
    }


}
