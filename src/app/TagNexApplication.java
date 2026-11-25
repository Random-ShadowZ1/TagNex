package app;

import UI.PlazaMenu;
import UI.RegistrationMenu;
import UI.ReportMenu;
import UI.TollMenu;
import UI.WalletTagMenu;
import java.util.Scanner;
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
import util.DemoData;
import util.InputReader;

public class TagNexApplication {

    public static void main(String[] args) {
        InMemoryStore store = new InMemoryStore();

        OwnerService ownerService = new OwnerService(store);
        VehicleService vehicleService = new VehicleService(store, ownerService);
        WalletService walletService = new WalletService(store);
        TagService tagService = new TagService(store, vehicleService, walletService);
        PlazaService plazaService = new PlazaService(store);
        TollRateService tollRateService = new TollRateService(store, plazaService);

        PaymentProcessor paymentProcessor = new TollPaymentService(
                store, tagService, vehicleService, walletService, plazaService, tollRateService);

        ReportService reportService = new ReportService(store);

        Scanner scanner = new Scanner(System.in);
        InputReader input = new InputReader(scanner);

        TollMenu tollMenu = new TollMenu(
                input, paymentProcessor, plazaService, tollRateService, tagService, vehicleService);

        RegistrationMenu registrationMenu = new RegistrationMenu(scanner, ownerService, vehicleService);

        PlazaMenu plazaMenu = new PlazaMenu(scanner, plazaService);

        ReportMenu reportMenu = new ReportMenu(input, reportService, walletService, tagService, vehicleService);
        WalletTagMenu walletTagMenu = new WalletTagMenu(scanner, walletService, tagService, vehicleService);

        // DemoData is intentionally empty. Keeping the call preserves app structure.
        DemoData.seed(store, ownerService, vehicleService, walletService, tagService, plazaService, paymentProcessor);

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

                String choice = scanner.nextLine().trim();

                switch (choice) {
                    case "1" -> registrationMenu.run();
                    case "2" -> walletTagMenu.run();
                    case "3" -> plazaMenu.run();
                    case "4" -> {
                        try {
                            tollMenu.run();
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            System.out.println("Toll processing was interrupted.");
                        }
                    }
                    case "5" -> reportMenu.run();
                    case "0" -> {
                        System.out.println("Exiting TagNex. Goodbye!");
                        return;
                    }
                    default -> System.out.println("Invalid choice. Try again.");
                }
            }
        } finally {
            scanner.close();
        }
    }

}