package model;

import model.Wallet;
import model.WalletService;

import java.util.List;

public class WalletServiceTest {

    public static void main(String[] args) {

        WalletService service = new WalletService();

        // Create wallets
        Wallet w1 = service.create("OWN-101");
        Wallet w2 = service.create("OWN-102");
        Wallet w3 = service.create("OWN-101");

        // Recharge
        service.recharge("WAL-101", 50000);
        service.recharge("WAL-102", 5000);
        service.recharge("WAL-103", 20000);

        // Find wallet
        Wallet found = service.find("WAL-101");
        System.out.println("Found: " + found.getWalletId());

        // List all wallets
        System.out.println("\nAll Wallets:");

        for (Wallet wallet : service.list()) {
            System.out.println(
                    wallet.getWalletId() + " | " +
                            wallet.getOwnerId() + " | " +
                            wallet.getBalance()
            );
        }

        // Wallets by owner
        System.out.println("\nWallets of OWN-101:");

        List<Wallet> ownerWallets = service.byOwner("OWN-101");

        for (Wallet wallet : ownerWallets) {
            System.out.println(wallet.getWalletId());
        }

        // Low balance wallets
        System.out.println("\nLow Balance Wallets:");

        List<Wallet> lowWallets = service.lowBalance(10000);

        for (Wallet wallet : lowWallets) {
            System.out.println(
                    wallet.getWalletId() + " | " +
                            wallet.getBalance()
            );
        }
    }
}
