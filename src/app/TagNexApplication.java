package app;

import java.util.List;
import java.util.Scanner;

import model.Money;
import model.Owner;
import model.Tag;
import model.TagStatus;
import model.TollLane;
import model.TollPlaza;
import model.Transaction;
import model.Vehicle;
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

import UI.ReportMenu;
import UI.TollMenu;

import util.DemoData;
import util.InputReader;


public class TagNexApplication {

    public static void main(String[] args) {

        // ==========================================
        // CREATE SHARED STORE
        // ==========================================

        InMemoryStore store = new InMemoryStore();


        // ==========================================
        // CREATE SERVICES
        // ==========================================

        OwnerService ownerService =
                new OwnerService();

        VehicleService vehicleService =
                new VehicleService(ownerService);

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


        // ==========================================
        // CREATE ONE SHARED INPUT READER
        // ==========================================

        Scanner scanner =
                new Scanner(System.in);

        InputReader input =
                new InputReader(scanner);


        // ==========================================
        // CREATE MENUS
        // ==========================================

        TollMenu tollMenu =
                new TollMenu(
                        input,
                        paymentProcessor,
                        plazaService,
                        tollRateService
                );

        ReportMenu reportMenu =
                new ReportMenu(
                        input,
                        reportService,
                        walletService
                );


        // ==========================================
        // LOAD DEMO DATA
        // ==========================================

        DemoData.seed(
                store,
                ownerService,
                vehicleService,
                walletService,
                tagService,
                plazaService,
                tollRateService
        );


        // ==========================================
        // MAIN APPLICATION LOOP
        // ==========================================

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

                    // ==================================
                    // OWNERS & VEHICLES
                    // ==================================

                    case "1" ->
                            handleOwnerVehicleMenu(
                                    scanner,
                                    ownerService,
                                    vehicleService
                            );


                    // ==================================
                    // WALLETS & FASTAGS
                    // ==================================

                    case "2" ->
                            handleWalletTagMenu(
                                    scanner,
                                    walletService,
                                    tagService
                            );


                    // ==================================
                    // TOLL INFRASTRUCTURE
                    // ==================================

                    case "3" ->
                            handlePlazaMenu(
                                    scanner,
                                    plazaService
                            );


                    // ==================================
                    // TOLL PROCESSING
                    // ==================================

                    case "4" -> {

                        try {

                            tollMenu.run();

                        } catch (InterruptedException e) {

                            Thread.currentThread().interrupt();

                            System.out.println(
                                    "Toll processing was interrupted."
                            );
                        }
                    }


                    // ==================================
                    // REPORTS
                    // ==================================

                    case "5" ->
                            reportMenu.run();


                    // ==================================
                    // EXIT
                    // ==================================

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


    // ==========================================
    // 1. OWNER & VEHICLE MENU
    // ==========================================

    private static void handleOwnerVehicleMenu(
            Scanner scanner,
            OwnerService ownerService,
            VehicleService vehicleService) {

        while (true) {

            System.out.println();
            System.out.println("--- Owners & Vehicles Menu ---");
            System.out.println("1. Add owner");
            System.out.println("2. List owners");
            System.out.println("3. Find owner by ID");
            System.out.println("4. Register vehicle");
            System.out.println("5. List vehicles");
            System.out.println("0. Back to Main Menu");
            System.out.print("Enter your choice: ");


            if (!scanner.hasNextLine()) {
                return;
            }

            String choice =
                    scanner.nextLine().trim();


            switch (choice) {

                case "1" -> {

                    System.out.print(
                            "Enter owner name: "
                    );

                    if (!scanner.hasNextLine()) {
                        return;
                    }

                    String ownerName =
                            scanner.nextLine().trim();


                    if (ownerName.isBlank()) {

                        System.out.println(
                                "Owner name cannot be blank."
                        );

                    } else {

                        Owner owner =
                                ownerService.registerOwner(
                                        ownerName
                                );

                        System.out.println(
                                "Owner registered. Your ID is "
                                        + owner.getOwnerId()
                                        + "."
                        );
                    }
                }


                case "2" ->
                        ownerService.displayOwners();


                case "3" -> {

                    System.out.print(
                            "Enter owner ID: "
                    );

                    if (!scanner.hasNextLine()) {
                        return;
                    }

                    String ownerId =
                            scanner.nextLine().trim();


                    Owner owner =
                            ownerService.findOwnerById(
                                    ownerId
                            );


                    if (owner == null) {

                        System.out.println(
                                "Owner not found."
                        );

                    } else {

                        System.out.println(
                                "Found: " + owner
                        );
                    }
                }


                case "4" ->
                        registerVehicle(
                                scanner,
                                vehicleService
                        );


                case "5" ->
                        vehicleService.displayVehicles();


                case "0" ->{

                    return;
                }


                default ->
                        System.out.println(
                                "Invalid choice. Try again."
                        );
            }
        }
    }


    // ==========================================
    // REGISTER VEHICLE
    // ==========================================

    private static void registerVehicle(
            Scanner scanner,
            VehicleService vehicleService) {

        System.out.print(
                "Enter owner ID: "
        );

        if (!scanner.hasNextLine()) {
            return;
        }

        String ownerId =
                scanner.nextLine().trim();


        System.out.print(
                "Enter vehicle registration number "
                        + "(e.g. PB65AB1234): "
        );

        if (!scanner.hasNextLine()) {
            return;
        }

        String regNumber =
                scanner.nextLine().trim();


        System.out.print(
                "Enter category "
                        + "(CAR, BUS, or TRUCK): "
        );

        if (!scanner.hasNextLine()) {
            return;
        }

        String category =
                scanner.nextLine().trim();


        try {

            Vehicle vehicle =
                    vehicleService.registerVehicle(
                            ownerId,
                            regNumber,
                            category
                    );

            System.out.println(
                    "Vehicle registered: "
                            + vehicle
            );

        } catch (Exception exception) {

            System.out.println(
                    "Error: "
                            + exception.getMessage()
            );
        }
    }


    // ==========================================
    // 2. WALLET & TAG MENU
    // ==========================================

    private static void handleWalletTagMenu(
            Scanner scanner,
            WalletService walletService,
            TagService tagService) {

        while (true) {

            System.out.println();
            System.out.println("--- Wallets & FASTags Menu ---");
            System.out.println("1. Create wallet for owner");
            System.out.println("2. Recharge wallet");
            System.out.println("3. List all wallets");
            System.out.println("4. Issue FASTag to vehicle");
            System.out.println("5. List all FASTags");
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

                        long paise =
                                Money.parse(
                                        amountStr
                                );

                        Wallet wallet =
                                walletService.recharge(
                                        walletId,
                                        paise
                                );

                        System.out.println(
                                "Recharge successful! "
                                        + "New Balance: "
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

                    List<Wallet> wallets =
                            walletService.list();


                    if (wallets.isEmpty()) {

                        System.out.println(
                                "No wallets created yet."
                        );

                    } else {

                        System.out.println(
                                "Registered Wallets:"
                        );

                        for (Wallet w :
                                wallets) {

                            System.out.println(
                                    "- "
                                            + w.getWalletId()
                                            + " (Owner: "
                                            + w.getOwnerId()
                                            + ", Balance: "
                                            + Money.format(
                                                    w.getBalance()
                                            )
                                            + ")"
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

                    String reg =
                            scanner.nextLine().trim();


                    System.out.print(
                            "Enter Wallet ID to link: "
                    );

                    if (!scanner.hasNextLine()) {
                        return;
                    }

                    String walletId =
                            scanner.nextLine().trim();


                    try {

                        Tag tag =
                                tagService.issue(
                                        reg,
                                        walletId
                                );

                        System.out.println(
                                "Tag issued successfully! "
                                        + "Tag ID: "
                                        + tag.getTagId()
                                        + " (Status: "
                                        + tag.getStatus()
                                        + ")"
                        );

                    } catch (Exception ex) {

                        System.out.println(
                                "Error: "
                                        + ex.getMessage()
                        );
                    }
                }


                case "5" -> {

                    List<Tag> tags =
                            tagService.list();


                    if (tags.isEmpty()) {

                        System.out.println(
                                "No FASTags issued yet."
                        );

                    } else {

                        System.out.println(
                                "Issued FASTags:"
                        );

                        for (Tag t :
                                tags) {

                            System.out.println(
                                    "- "
                                            + t.getTagId()
                                            + " -> Vehicle: "
                                            + t.getRegistrationNumber()
                                            + ", Wallet: "
                                            + t.getWalletId()
                                            + ", Status: "
                                            + t.getStatus()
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
                            "Enter new status "
                                    + "(ACTIVE or BLOCKED): "
                    );

                    if (!scanner.hasNextLine()) {
                        return;
                    }

                    String statusStr =
                            scanner.nextLine()
                                    .trim()
                                    .toUpperCase();


                    try {

                        TagStatus status =
                                TagStatus.valueOf(
                                        statusStr
                                );

                        tagService.setStatus(
                                tagId,
                                status
                        );

                        System.out.println(
                                "Tag "
                                        + tagId
                                        + " status updated to "
                                        + status
                        );

                    } catch (
                            IllegalArgumentException ex) {

                        System.out.println(
                                "Invalid status. "
                                        + "Choose either ACTIVE "
                                        + "or BLOCKED."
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

                        List<Transaction> transactions =
                                walletService.history(
                                        walletId
                                );


                        if (transactions.isEmpty()) {

                            System.out.println(
                                    "No transactions found "
                                            + "for this wallet."
                            );

                        } else {

                            System.out.println(
                                    "\n===== WALLET TRANSACTION HISTORY ====="
                            );


                            for (Transaction transaction :
                                    transactions) {

                                System.out.println(
                                        "----------------------------------"
                                );

                                System.out.println(
                                        "Transaction ID: "
                                                + transaction
                                                .getTransactionId()
                                );

                                System.out.println(
                                        "Amount: "
                                                + Money.format(
                                                        transaction
                                                        .getAmount()
                                                )
                                );

                                System.out.println(
                                        "Balance After: "
                                                + Money.format(
                                                        transaction
                                                        .getBalanceAfter()
                                                )
                                );

                                System.out.println(
                                        "Status: "
                                                + transaction
                                                .getStatus()
                                );

                                System.out.println(
                                        "Date/Time: "
                                                + transaction
                                                .getTimestamp()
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


                case "8" -> {

                    System.out.print(
                            "Enter Owner ID: "
                    );

                    if (!scanner.hasNextLine()) {
                        return;
                    }

                    String ownerId =
                            scanner.nextLine().trim();


                    List<Wallet> wallets =
                            walletService.byOwner(
                                    ownerId
                            );


                    if (wallets.isEmpty()) {

                        System.out.println(
                                "No wallets found "
                                        + "for this owner."
                        );

                    } else {

                        System.out.println(
                                "\n===== OWNER WALLETS ====="
                        );


                        for (Wallet wallet :
                                wallets) {

                            System.out.println(
                                    "--------------------------------"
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


                case "9" -> {

                    System.out.print(
                            "Enter balance threshold in Rs: "
                    );

                    if (!scanner.hasNextLine()) {
                        return;
                    }

                    String amountStr =
                            scanner.nextLine().trim();


                    try {

                        long threshold =
                                Money.parse(
                                        amountStr
                                );

                        List<Wallet> wallets =
                                walletService.lowBalance(
                                        threshold
                                );


                        if (wallets.isEmpty()) {

                            System.out.println(
                                    "No low-balance wallets found."
                            );

                        } else {

                            System.out.println(
                                    "\n===== LOW BALANCE WALLETS ====="
                            );


                            for (Wallet wallet :
                                    wallets) {

                                System.out.println(
                                        "--------------------------------"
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

                    } catch (Exception ex) {

                        System.out.println(
                                "Error: "
                                        + ex.getMessage()
                        );
                    }
                }


                case "0" ->{

                    return;
                }


                default ->
                        System.out.println(
                                "Invalid choice. Try again."
                        );
            }
        }
    }


    // ==========================================
    // 3. TOLL PLAZA MENU
    // ==========================================

    private static void handlePlazaMenu(
            Scanner scanner,
            PlazaService plazaService) {

        while (true) {

            System.out.println();
            System.out.println(
                    "--- Toll Infrastructure Menu ---"
            );
            System.out.println("1. Add Toll Plaza");
            System.out.println("2. Add Lane to Plaza");
            System.out.println("3. List Plazas & Lanes");
            System.out.println("0. Back to Main Menu");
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
                            "Enter Plaza ID (e.g. P1): "
                    );

                    if (!scanner.hasNextLine()) {
                        return;
                    }

                    String id =
                            scanner.nextLine().trim();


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

                    } catch (Exception ex) {

                        System.out.println(
                                "Error: "
                                        + ex.getMessage()
                        );
                    }
                }


                case "2" -> {

                    System.out.print(
                            "Enter Plaza ID: "
                    );

                    if (!scanner.hasNextLine()) {
                        return;
                    }

                    String plazaId =
                            scanner.nextLine().trim();


                    System.out.print(
                            "Enter Lane ID (e.g. L1): "
                    );

                    if (!scanner.hasNextLine()) {
                        return;
                    }

                    String laneId =
                            scanner.nextLine().trim();


                    try {

                        TollLane lane =
                                plazaService.addLane(
                                        laneId,
                                        plazaId
                                );

                        System.out.println(
                                "Lane added: "
                                        + lane.getLaneId()
                                        + " under Plaza "
                                        + lane.getPlazaId()
                        );

                    } catch (Exception ex) {

                        System.out.println(
                                "Error: "
                                        + ex.getMessage()
                        );
                    }
                }


                case "3" -> {

                    List<TollPlaza> plazas =
                            plazaService.list();


                    if (plazas.isEmpty()) {

                        System.out.println(
                                "No Toll Plazas added yet."
                        );

                    } else {

                        System.out.println(
                                "Toll Plazas & Lanes:"
                        );


                        for (TollPlaza p :
                                plazas) {

                            System.out.println(
                                    "Plaza: "
                                            + p.getPlazaId()
                                            + " - "
                                            + p.getName()
                            );


                            List<TollLane> lanes =
                                    plazaService.lanesAt(
                                            p.getPlazaId()
                                    );


                            if (lanes.isEmpty()) {

                                System.out.println(
                                        "  (No lanes yet)"
                                );

                            } else {

                                for (TollLane l :
                                        lanes) {

                                    System.out.println(
                                            "  -> Lane "
                                                    + l.getLaneId()
                                    );
                                }
                            }
                        }
                    }
                }


                case "0" ->{
                    return;
                }


                default ->
                        System.out.println(
                                "Invalid choice. Try again."
                        );
            }
        }
    }
}