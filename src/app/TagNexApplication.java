package app;

import UI.LoginMenu;
import UI.PlazaMenu;
import UI.RegistrationMenu;
import UI.ReportMenu;
import UI.TollMenu;
import UI.TollRateMenu;
import UI.WalletTagMenu;
import java.util.NoSuchElementException;
import java.util.Scanner;
import model.Role;
import model.User;
import service.AuthService;
import service.CSVImportService;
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
import util.InputReader;

public class TagNexApplication {

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            run(scanner);
        } catch (NoSuchElementException e) {
            System.out.println("Input closed.");
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
            System.out.println("Run database/schema.sql and check the tagnex_phase2 URL in db.properties.");
        }
    }

    private static void run(Scanner scanner) {
        InMemoryStore store = new InMemoryStore();
        OwnerService owners = new OwnerService();
        VehicleService vehicles = new VehicleService();
        WalletService wallets = new WalletService();
        TagService tags = new TagService();
        PlazaService plazas = new PlazaService(store);
        TollRateService rates = new TollRateService(store, plazas);
        PaymentProcessor payments = new TollPaymentService(store, tags, vehicles, wallets, plazas, rates);
        ReportService reports = new ReportService(store, vehicles, tags, plazas);
        CSVImportService csvImport = new CSVImportService(rates);
        TollRateMenu tollRateMenu = new TollRateMenu(scanner, rates, csvImport);
        InputReader input = new InputReader(scanner);
        LoginMenu login = new LoginMenu(scanner, new AuthService());
        RegistrationMenu registration = new RegistrationMenu(scanner, owners, vehicles);
        WalletTagMenu walletMenu = new WalletTagMenu(scanner, owners, wallets, tags);
        PlazaMenu plazaMenu = new PlazaMenu(scanner, plazas, tollRateMenu);
        TollMenu tollMenu = new TollMenu(input, payments, plazas, rates, tags, vehicles, reports);
        ReportMenu reportMenu = new ReportMenu(input, reports, wallets, tags, vehicles);

        while (true) {
            User user = login.run();
            if (user == null) return;
            Role role = user.getRole();
            System.out.println("Welcome, " + user.getUsername() + "!");

            while (true) {
                System.out.println("\n=== TagNex | " + role + " ===");
                System.out.println("1. Owners & Vehicles");
                System.out.println("2. Wallets & FASTags");
                if (role == Role.ADMIN) System.out.println("3. Toll Infrastructure");
                System.out.println("4. Toll Processing");
                if (role == Role.ADMIN) {
                    System.out.println("5. Reports");
                    System.out.println("6. Traffic Simulation");
                }
                System.out.println("7. Logout");
                if (role == Role.ADMIN) System.out.println("8. Employee Management");
                System.out.println("0. Exit");
                System.out.print("Enter your choice: ");
                if (!scanner.hasNextLine()) return;
                String choice = scanner.nextLine().trim();
                if (choice.equals("0")) return;
                if (choice.equals("7")) {
                    System.out.println("Logged out.");
                    break;
                }
                if (!role.canOpen(choice)) {
                    System.out.println("Access denied or invalid choice.");
                    continue;
                }
                try {
                    switch (choice) {
                        case "1" -> registration.run(role);
                        case "2" -> walletMenu.run(role);
                        case "3" -> plazaMenu.run();
                        case "4" -> tollMenu.run(role);
                        case "5" -> reportMenu.run();
                        case "6" -> tollMenu.runSimulation(role);
                        case "8" -> login.manageOperators(user);
                        default -> System.out.println("Invalid choice.");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    System.out.println("Toll processing was interrupted.");
                    return;
                } catch (IllegalStateException e) {
                    System.out.println(e.getMessage());
                }
            }
        }
    }
}
