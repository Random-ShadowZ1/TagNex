package UI;

import java.util.List;
import java.util.Scanner;

import model.Money;
import model.Owner;
import model.Role;
import model.RechargeTransaction;
import service.OwnerService;
import model.Tag;
import model.TagStatus;
import model.TollTransaction;
import model.Transaction;
import model.Wallet;
import service.TagService;
import service.WalletService;

public class WalletTagMenu {

    private final Scanner scanner;
    private final OwnerService owners;
    private final WalletService walletService;
    private final TagService tagService;

    public WalletTagMenu(Scanner scanner, OwnerService owners, WalletService walletService,
            TagService tagService) {
        this.scanner = scanner;
        this.owners = owners;
        this.walletService = walletService;
        this.tagService = tagService;
    }

    public void run(Role role) {
        while (true) {
            System.out.println();
            System.out.println("--- Wallets & FASTags Menu ---");
            System.out.println("1. Create wallet for owner");
            System.out.println("2. Recharge wallet");
            if (role == Role.ADMIN) System.out.println("3. List all wallets");
            System.out.println("4. Issue FASTag to vehicle");
            if (role == Role.ADMIN) {
                System.out.println("5. List all FASTags");
                System.out.println("6. Change Tag status (ACTIVE / BLOCKED)");
            }
            System.out.println("7. View wallet transaction history");
            System.out.println("8. View wallets by owner");
            if (role == Role.ADMIN) System.out.println("9. View low-balance wallets");
            System.out.println("0. Back to Main Menu");
            System.out.print("Enter your choice: ");

            if (!scanner.hasNextLine()) {
                return;
            }

            String choice = scanner.nextLine().trim();
            if (!choice.equals("0") && !role.canUseWallet(choice)) {
                System.out.println("Access denied or invalid choice.");
                continue;
            }

            switch (choice) {
                case "1" -> {
                    System.out.print("Enter owner ID: ");
                    if (!scanner.hasNextLine())
                        return;
                    String ownerId = scanner.nextLine().trim();

                    try {
                        Owner owner = owners.findOwnerById(ownerId);
                        if (owner == null) {
                            System.out.println("Owner not found.");
                            continue;
                        }
                        Wallet wallet = walletService.create(owner.getOwnerId());
                        System.out.println("Wallet created successfully! Wallet ID: " + wallet.getWalletId());
                    } catch (Exception ex) {
                        System.out.println("Error: " + ex.getMessage());
                    }
                }

                case "2" -> {
                    System.out.print("Enter Wallet ID: ");
                    if (!scanner.hasNextLine())
                        return;
                    String walletId = scanner.nextLine().trim();

                    System.out.print("Enter recharge amount in Rs (e.g. 500 or 150.50): ");
                    if (!scanner.hasNextLine())
                        return;
                    String amountStr = scanner.nextLine().trim();

                    try {
                        long amountPaise = Money.parse(amountStr);
                        walletService.recharge(walletId, amountPaise);
                        Wallet wallet = walletService.find(walletId);
                        System.out.println("Wallet recharged successfully.");
                        System.out.println("Amount added: " + Money.format(amountPaise));
                        System.out.println("New balance: " + Money.format(wallet.getBalance()));
                    } catch (Exception ex) {
                        System.out.println("Error: " + ex.getMessage());
                    }
                }

                case "3" -> {
                    System.out.println("\n===== ALL WALLETS =====");
                    List<Wallet> wallets = walletService.list();
                    if (wallets.isEmpty()) {
                        System.out.println("No wallets found.");
                    } else {
                        for (Wallet wallet : wallets) {
                            System.out.println("----------------------------------");
                            System.out.println("Wallet ID: " + wallet.getWalletId());
                            System.out.println("Owner ID: " + wallet.getOwnerId());
                            System.out.println("Balance: " + Money.format(wallet.getBalance()));
                        }
                    }
                }

                case "4" -> {
                    System.out.print("Enter vehicle registration number: ");
                    if (!scanner.hasNextLine())
                        return;
                    String registration = scanner.nextLine().trim();

                    System.out.print("Enter Wallet ID: ");
                    if (!scanner.hasNextLine())
                        return;
                    String walletId = scanner.nextLine().trim();

                    try {
                        Tag tag = tagService.issue(registration, walletId);
                        System.out.println("FASTag issued successfully.");
                        System.out.println("Tag ID: " + tag.getTagId());
                    } catch (Exception ex) {
                        System.out.println("Error: " + ex.getMessage());
                    }
                }

                case "5" -> {
                    System.out.println("\n===== ALL FASTAGS =====");
                    List<Tag> allTags = tagService.list();
                    if (allTags.isEmpty()) {
                        System.out.println("No FASTags found.");
                    } else {
                        for (Tag tag : allTags) {
                            System.out.println("----------------------------------");
                            System.out.println("Tag ID: " + tag.getTagId());
                            System.out.println("Vehicle: " + tag.getRegistrationNumber());
                            System.out.println("Wallet ID: " + tag.getWalletId());
                            System.out.println("Status: " + tag.getStatus());
                        }
                    }
                }

                case "6" -> {
                    System.out.print("Enter Tag ID: ");
                    if (!scanner.hasNextLine())
                        return;
                    String tagId = scanner.nextLine().trim();

                    System.out.print("Enter status (ACTIVE/BLOCKED): ");
                    if (!scanner.hasNextLine())
                        return;
                    String status = scanner.nextLine().trim().toUpperCase();

                    try {
                        TagStatus newStatus = TagStatus.valueOf(status);
                        tagService.setStatus(tagId, newStatus);
                        System.out.println("Tag status updated successfully.");
                    } catch (Exception ex) {
                        System.out.println("Error: " + ex.getMessage());
                    }
                }

                case "7" -> {
                    System.out.print("Enter Wallet ID: ");
                    if (!scanner.hasNextLine())
                        return;
                    String walletId = scanner.nextLine().trim();

                    try {
                        List<Transaction> history = walletService.history(walletId);
                        Wallet wallet = walletService.find(walletId);
                        System.out.println("\n===== WALLET HISTORY =====");
                        System.out.println("Wallet ID: " + wallet.getWalletId());
                        System.out.println("Current Balance: " + Money.format(wallet.getBalance()));
                        if (history.isEmpty()) {
                            System.out.println("No transaction history found for this wallet.");
                        } else {
                            for (Transaction transaction : history) {
                                String type = transaction instanceof RechargeTransaction
                                        ? "RECHARGE"
                                        : transaction instanceof TollTransaction ? "TOLL" : "TRANSACTION";
                                System.out.println("----------------------------------");
                                System.out.println("Transaction ID: " + transaction.getTransactionId());
                                System.out.println("Type: " + type);
                                System.out.println("Amount: " + Money.format(transaction.getAmount()));
                                System.out.println("Status: " + transaction.getStatus());
                                System.out.println("Timestamp: " + transaction.getTimestamp());
                            }
                        }
                    } catch (Exception ex) {
                        System.out.println("Error: " + ex.getMessage());
                    }
                }

                case "8" -> {
                    System.out.print("Enter Owner ID: ");
                    if (!scanner.hasNextLine())
                        return;
                    String ownerId = scanner.nextLine().trim();

                    try {
                        List<Wallet> wallets = walletService.byOwner(ownerId);
                        if (wallets.isEmpty()) {
                            System.out.println("No wallets found for this owner.");
                        } else {
                            for (Wallet wallet : wallets) {
                                System.out.println("Wallet ID: " + wallet.getWalletId());
                                System.out.println("Balance: " + Money.format(wallet.getBalance()));
                            }
                        }
                    } catch (Exception ex) {
                        System.out.println("Error: " + ex.getMessage());
                    }
                }

                case "9" -> {
                    System.out.print("Enter balance threshold in Rs: ");
                    if (!scanner.hasNextLine())
                        return;
                    String threshold = scanner.nextLine().trim();

                    try {
                        long thresholdPaise = Money.parse(threshold);
                        List<Wallet> wallets = walletService.lowBalance(thresholdPaise);
                        if (wallets.isEmpty()) {
                            System.out.println("No wallets below this threshold.");
                        } else {
                            for (Wallet wallet : wallets) {
                                System.out.println("Wallet ID: " + wallet.getWalletId());
                                System.out.println("Owner ID: " + wallet.getOwnerId());
                                System.out.println("Balance: " + Money.format(wallet.getBalance()));
                            }
                        }
                    } catch (Exception ex) {
                        System.out.println("Error: " + ex.getMessage());
                    }
                }

                case "0" -> {
                    return;
                }
                default -> System.out.println("Invalid choice.");
            }
        }
    }
}
