package app;

import java.util.List;
import java.util.Scanner;

import model.Money;
import model.Tag;
import model.TagStatus;
import model.TollLane;
import model.TollPlaza;
import model.Vehicle;
import model.Transaction;
import model.Wallet;

import service.OwnerService;
import service.PaymentProcessor;
import service.PlazaService;
import service.ReportService;
import service.TagService;
import service.TollPaymentService;
import service.TollRateService;
import service.VehicleService;
import service.WalletService;

import storage.InMemoryStore;

import UI.RegistrationMenu;
import UI.ReportMenu;
import UI.TollMenu;

import util.DemoData;
import util.InputReader;
import util.IdGenerator;


public class TagNexApplication {

    public static void main(String[] args) {

        InMemoryStore store =
                new InMemoryStore();

        OwnerService ownerService =
                new OwnerService(store);

        VehicleService vehicleService =
                new VehicleService(
                        store,
                        ownerService
                );

        WalletService walletService =
                new WalletService(store);

        TagService tagService =
                new TagService(
                        store,
                        vehicleService,
                        walletService
                );

        PlazaService plazaService =
                new PlazaService(store);

        TollRateService tollRateService =
                new TollRateService(
                        store,
                        plazaService
                );

        PaymentProcessor paymentProcessor =
                new TollPaymentService(
                        store,
                        tagService,
                        vehicleService,
                        walletService,
                        plazaService,
                        tollRateService
                );

        ReportService reportService =
                new ReportService(store);

        Scanner scanner =
                new Scanner(System.in);

        InputReader input =
                new InputReader(scanner);

        TollMenu tollMenu =
                new TollMenu(
                        input,
                        paymentProcessor,
                        plazaService,
                        tollRateService,
                        tagService,
                        vehicleService
                );

        RegistrationMenu registrationMenu =
                new RegistrationMenu(
                        scanner,
                        ownerService,
                        vehicleService
                );

        ReportMenu reportMenu =
                new ReportMenu(
                        input,
                        reportService,
                        walletService,
                        tagService,
                        vehicleService
                );

        /*
         * DemoData is intentionally empty now.
         *
         * Keeping this call means the rest of the application's
         * initialization structure does not need to change.
         */
        DemoData.seed(
                store,
                ownerService,
                vehicleService,
                walletService,
                tagService,
                plazaService,
                paymentProcessor
        );

        try {

            while (true) {

                System.out.println();
                System.out.println("=================================");
                System.out.println("        TagNex Main Menu");
                System.out.println("=================================");
                System.out.println("1. Owners & Vehicles");
                System.out.println("2. Wallets & FASTags");
                System.out.println("3. Toll Infrastructure");
                System.out.println("4. Toll Processing");
                System.out.println("5. Reports");
                System.out.println("0. Exit");
                System.out.print("Enter your choice: ");

                if (!scanner.hasNextLine()) {
                    return;
                }

                String choice =
                        scanner.nextLine().trim();

                switch (choice) {

                    case "1" ->
                            registrationMenu.run();

                    case "2" ->
                            handleWalletTagMenu(
                                    scanner,
                                    walletService,
                                    tagService,
                                    vehicleService
                            );

                    case "3" ->
                            handlePlazaMenu(
                                    scanner,
                                    plazaService
                            );

                    case "4" -> {

                        try {

                            tollMenu.run();

                        } catch (InterruptedException e) {

                            Thread.currentThread()
                                    .interrupt();

                            System.out.println(
                                    "Toll processing was interrupted."
                            );
                        }
                    }

                    case "5" ->
                            reportMenu.run();

                    case "0" -> {

                        System.out.println(
                                "Exiting TagNex. Goodbye!"
                        );

                        return;
                    }

                    default ->
                            System.out.println(
                                    "Invalid choice. Try again."
                            );
                }
            }

        } finally {

            scanner.close();
        }
    }

    // ==========================================================
    // WALLET & TAG MENU
    // ==========================================================

    private static void handleWalletTagMenu(
            Scanner scanner,
            WalletService walletService,
            TagService tagService,
            VehicleService vehicleService) {

        while (true) {

            System.out.println();
            System.out.println(
                    "--- Wallets & FASTags Menu ---"
            );

            System.out.println(
                    "1. Create wallet for owner"
            );

            System.out.println(
                    "2. Recharge wallet"
            );

            System.out.println(
                    "3. List all wallets"
            );

            System.out.println(
                    "4. Issue FASTag to vehicle"
            );

            System.out.println(
                    "5. List all FASTags"
            );

            System.out.println(
                    "6. Change Tag status (ACTIVE / BLOCKED)"
            );

            System.out.println(
                    "7. View wallet transaction history"
            );

            System.out.println(
                    "8. View wallets by owner"
            );

            System.out.println(
                    "9. View low-balance wallets"
            );

            System.out.println(
                    "0. Back to Main Menu"
            );

            System.out.print(
                    "Enter your choice: "
            );

            if (!scanner.hasNextLine()) {
                return;
            }

            String choice =
                    scanner.nextLine().trim();

            switch (choice) {

                case "1" -> {

                    System.out.print(
                            "Enter owner ID: "
                    );

                    if (!scanner.hasNextLine()) {
                        return;
                    }

                    String ownerId =
                            scanner.nextLine().trim();

                    try {

                        Wallet wallet =
                                walletService.create(
                                        ownerId
                                );

                        System.out.println(
                                "Wallet created successfully! "
                                        + "Wallet ID: "
                                        + wallet.getWalletId()
                        );

                    } catch (Exception ex) {

                        System.out.println(
                                "Error: "
                                        + ex.getMessage()
                        );
                    }
                }

                case "2" -> {

                    System.out.print(
                            "Enter Wallet ID: "
                    );

                    if (!scanner.hasNextLine()) {
                        return;
                    }

                    String walletId =
                            scanner.nextLine().trim();

                    System.out.print(
                            "Enter recharge amount in Rs "
                                    + "(e.g. 500 or 150.50): "
                    );

                    if (!scanner.hasNextLine()) {
                        return;
                    }

                    String amountStr =
                            scanner.nextLine().trim();

                    try {

                        long amountPaise =
                                Money.parse(
                                        amountStr
                                );

                        walletService.recharge(
                                walletId,
                                amountPaise
                        );

                        Wallet wallet =
                                walletService.find(
                                        walletId
                                );

                        System.out.println(
                                "Wallet recharged successfully."
                        );

                        System.out.println(
                                "Amount added: "
                                        + Money.format(
                                                amountPaise
                                        )
                        );

                        System.out.println(
                                "New balance: "
                                        + Money.format(
                                                wallet.getBalance()
                                        )
                        );

                    } catch (Exception ex) {

                        System.out.println(
                                "Error: "
                                        + ex.getMessage()
                        );
                    }
                }

                case "3" -> {

                    System.out.println(
                            "\n===== ALL WALLETS ====="
                    );

                    List<Wallet> wallets =
                            walletService.list();

                    if (wallets.isEmpty()) {

                        System.out.println(
                                "No wallets found."
                        );

                    } else {

                        for (Wallet wallet :
                                wallets) {

                            System.out.println(
                                    "----------------------------------"
                            );

                            System.out.println(
                                    "Wallet ID: "
                                            + wallet.getWalletId()
                            );

                            System.out.println(
                                    "Owner ID: "
                                            + wallet.getOwnerId()
                            );

                            System.out.println(
                                    "Balance: "
                                            + Money.format(
                                                    wallet.getBalance()
                                            )
                            );
                        }
                    }
                }

                case "4" -> {

                    System.out.print(
                            "Enter vehicle registration number: "
                    );

                    if (!scanner.hasNextLine()) {
                        return;
                    }

                    String registration =
                            scanner.nextLine().trim();

                    System.out.print(
                            "Enter Wallet ID: "
                    );

                    if (!scanner.hasNextLine()) {
                        return;
                    }

                    String walletId =
                            scanner.nextLine().trim();

                    try {

                        Tag tag =
                                tagService.issue(
                                        registration,
                                        walletId
                                );

                        System.out.println(
                                "FASTag issued successfully."
                        );

                        System.out.println(
                                "Tag ID: "
                                        + tag.getTagId()
                        );

                    } catch (Exception ex) {

                        System.out.println(
                                "Error: "
                                        + ex.getMessage()
                        );
                    }
                }

                case "5" -> {

                    System.out.println(
                            "\n===== ALL FASTAGS ====="
                    );

                    List<Tag> allTags =
                            tagService.list();

                    if (allTags.isEmpty()) {

                        System.out.println(
                                "No FASTags found."
                        );

                    } else {

                        for (Tag tag :
                                allTags) {

                            System.out.println(
                                    "----------------------------------"
                            );

                            System.out.println(
                                    "Tag ID: "
                                            + tag.getTagId()
                            );

                            System.out.println(
                                    "Vehicle: "
                                            + tag.getRegistrationNumber()
                            );

                            System.out.println(
                                    "Wallet ID: "
                                            + tag.getWalletId()
                            );

                            System.out.println(
                                    "Status: "
                                            + tag.getStatus()
                            );
                        }
                    }
                }

                case "6" -> {

                    System.out.print(
                            "Enter Tag ID: "
                    );

                    if (!scanner.hasNextLine()) {
                        return;
                    }

                    String tagId =
                            scanner.nextLine().trim();

                    System.out.print(
                            "Enter status (ACTIVE/BLOCKED): "
                    );

                    if (!scanner.hasNextLine()) {
                        return;
                    }

                    String status =
                            scanner.nextLine()
                                    .trim()
                                    .toUpperCase();

                    try {

                        TagStatus newStatus =
                                TagStatus.valueOf(
                                        status
                                );

                        tagService.setStatus(
                                tagId,
                                newStatus
                        );

                        System.out.println(
                                "Tag status updated successfully."
                        );

                    } catch (Exception ex) {

                        System.out.println(
                                "Error: "
                                        + ex.getMessage()
                        );
                    }
                }

                case "7" -> {

                    System.out.print(
                            "Enter Wallet ID: "
                    );

                    if (!scanner.hasNextLine()) {
                        return;
                    }

                    String walletId =
                            scanner.nextLine().trim();

                    try {

                        Wallet wallet =
                                walletService.find(
                                        walletId
                                );

                        System.out.println(
                                "\n===== WALLET HISTORY ====="
                        );

                        System.out.println(
                                "Wallet ID: "
                                        + wallet.getWalletId()
                        );

                        System.out.println(
                                "Current Balance: "
                                        + Money.format(
                                                wallet.getBalance()
                                        )
                        );

                    } catch (Exception ex) {

                        System.out.println(
                                "Error: "
                                        + ex.getMessage()
                        );
                    }
                }

                case "8" -> {

                    System.out.print(
                            "Enter Owner ID: "
                    );

                    if (!scanner.hasNextLine()) {
                        return;
                    }

                    String ownerId =
                            scanner.nextLine().trim();

                    try {

                        List<Wallet> wallets =
                                walletService.byOwner(
                                        ownerId
                                );

                        if (wallets.isEmpty()) {

                            System.out.println(
                                    "No wallets found for this owner."
                            );

                        } else {

                            for (Wallet wallet :
                                    wallets) {

                                System.out.println(
                                        "Wallet ID: "
                                                + wallet.getWalletId()
                                );

                                System.out.println(
                                        "Balance: "
                                                + Money.format(
                                                        wallet.getBalance()
                                                )
                                );
                            }
                        }

                    } catch (Exception ex) {

                        System.out.println(
                                "Error: "
                                        + ex.getMessage()
                        );
                    }
                }

                case "9" -> {

                    System.out.print(
                            "Enter balance threshold in Rs: "
                    );

                    if (!scanner.hasNextLine()) {
                        return;
                    }

                    String threshold =
                            scanner.nextLine().trim();

                    try {

                        long thresholdPaise =
                                Money.parse(
                                        threshold
                                );

                        List<Wallet> wallets =
                                walletService.lowBalance(
                                        thresholdPaise
                                );

                        if (wallets.isEmpty()) {

                            System.out.println(
                                    "No wallets below this threshold."
                            );

                        } else {

                            for (Wallet wallet :
                                    wallets) {

                                System.out.println(
                                        "Wallet ID: "
                                                + wallet.getWalletId()
                                );

                                System.out.println(
                                        "Owner ID: "
                                                + wallet.getOwnerId()
                                );

                                System.out.println(
                                        "Balance: "
                                                + Money.format(
                                                        wallet.getBalance()
                                                )
                                );
                            }
                        }

                    } catch (Exception ex) {

                        System.out.println(
                                "Error: "
                                        + ex.getMessage()
                        );
                    }
                }

                case "0" -> {
                    return;
                }

                default ->
                        System.out.println(
                                "Invalid choice."
                        );
            }
        }
    }

    // ==========================================================
    // TOLL INFRASTRUCTURE
    // ==========================================================

    private static void handlePlazaMenu(
            Scanner scanner,
            PlazaService plazaService) {

        while (true) {

            System.out.println();

            System.out.println(
                    "--- Toll Infrastructure Menu ---"
            );

            System.out.println(
                    "1. Add Toll Plaza"
            );

            System.out.println(
                    "2. List Plazas & Lanes"
            );

            System.out.println(
                    "0. Back"
            );

            System.out.print(
                    "Enter your choice: "
            );

            if (!scanner.hasNextLine()) {
                return;
            }

            String choice =
                    scanner.nextLine().trim();

            switch (choice) {

                case "1" -> {

                    String id =
                            IdGenerator.nextPlazaId();

                    System.out.println(
                            "Generated Plaza ID: "
                                    + id
                    );

                    System.out.print(
                            "Enter Plaza Name: "
                    );

                    if (!scanner.hasNextLine()) {
                        return;
                    }

                    String name =
                            scanner.nextLine().trim();

                    try {

                        TollPlaza plaza =
                                plazaService.add(
                                        id,
                                        name
                                );

                        System.out.println(
                                "Plaza added: "
                                        + plaza.getPlazaId()
                                        + " - "
                                        + plaza.getName()
                        );

                        System.out.println(
                                "Automatically created lanes:"
                        );

                        System.out.println(
                                plaza.getPlazaId()
                                        + "-L1 -> CAR -> Rs. 80.00"
                        );

                        System.out.println(
                                plaza.getPlazaId()
                                        + "-L2 -> TRUCK -> Rs. 100.00"
                        );

                        System.out.println(
                                plaza.getPlazaId()
                                        + "-L3 -> BUS -> Rs. 100.00"
                        );

                    } catch (Exception ex) {

                        System.out.println(
                                "Error: "
                                        + ex.getMessage()
                        );
                    }
                }

                case "2" -> {

                    List<TollPlaza> plazas =
                            plazaService.list();

                    if (plazas.isEmpty()) {

                        System.out.println(
                                "No Toll Plazas added yet."
                        );

                    } else {

                        System.out.println(
                                "\n===== TOLL PLAZAS & LANES ====="
                        );

                        for (TollPlaza p :
                                plazas) {

                            System.out.println(
                                    "\nPlaza: "
                                            + p.getPlazaId()
                                            + " - "
                                            + p.getName()
                            );

                            for (TollLane lane :
                                    plazaService.lanesAt(
                                            p.getPlazaId()
                                    )) {

                                System.out.println(
                                        "  "
                                                + lane.getLaneId()
                                                + " - "
                                                + lane.getCategory()
                                                + " - "
                                                + lane.getPlazaId()
                                );
                            }
                        }
                    }
                }

                case "0" -> {
                    return;
                }

                default ->
                        System.out.println(
                                "Invalid choice."
                        );
            }
        }
    }
}