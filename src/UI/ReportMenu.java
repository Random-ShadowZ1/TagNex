
package UI;

import model.Money;
import model.RecordNotFoundException;
import model.Tag;
import model.TollTransaction;
import model.Transaction;
import model.Vehicle;
import service.AnalyticsService;
import service.ReceiptService;
import service.ReportService;
import service.ReceiptExportService;
import service.TagService;
import service.VehicleService;
import service.WalletService;
import util.InputReader;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

public class ReportMenu {

    private final InputReader input;
    private final ReportService reports;
    private final WalletService wallets;
    private final TagService tags;
    private final VehicleService vehicles;
    private final ReceiptExportService receiptExporter;
    private final AnalyticsMenu analyticsMenu;
    private final ReceiptService receiptService;

    public ReportMenu(InputReader input, ReportService reports,
                      WalletService wallets, TagService tags,
                      VehicleService vehicles) {

        this.input = input;
        this.reports = reports;
        this.wallets = wallets;
        this.tags = tags;
        this.vehicles = vehicles;
        this.receiptExporter = new ReceiptExportService();
        this.analyticsMenu = new AnalyticsMenu(input, new AnalyticsService());
        this.receiptService = new ReceiptService(reports, tags, vehicles);
    }

    public void run() {

        while (true) {

            System.out.println();
            System.out.println("===== Reports =====");
            System.out.println("1. System summary");
            System.out.println("2. Plaza collections");
            System.out.println("3. Category collections");
            System.out.println("4. Wallet history");
            System.out.println("5. Toll history");
            System.out.println("6. Advanced Analytics");
            System.out.println("7. Date-wise Reports");
            System.out.println("8. Generate Digital Receipt");
            System.out.println("9. Low-balance wallets");
            System.out.println("10. Search by Transaction ID");
            System.out.println("11. Search by Passage ID");
            System.out.println("0. Back");

            int choice = input.readInt("Enter your choice: ");

            switch (choice) {
                case 1 -> showSummary();
                case 2 -> showPlazaCollections();
                case 3 -> showCategoryCollections();
                case 4 -> showWalletHistory();
                case 5 -> showTollHistory();
                case 6 -> analyticsMenu.run();
                case 7 -> showDateWiseReports();
                case 8 -> receiptService.openReceiptView(input);
                case 9 -> showLowBalanceWallets();
                case 10 -> searchByTransactionId();
                case 11 -> searchByPassageId();
                case 0 -> {
                    return;
                }
                default -> System.out.println("Invalid choice. Try again.");
            }
        }
    }

    private void showSummary() {

        Map<String, Long> summary = reports.summary();

        System.out.println("\n===== SYSTEM SUMMARY =====");
        System.out.println("Total toll transactions: "
                + summary.getOrDefault("Total_Transactions", 0L));
        System.out.println("Successful tolls: "
                + summary.getOrDefault("Successful_Tolls", 0L));
        System.out.println("Failed tolls: "
                + summary.getOrDefault("Failed_Tolls", 0L));
        System.out.println("Toll collection: "
                + Money.format(summary.getOrDefault("Toll_Collection", 0L)));
    }

    private void showPlazaCollections() {

        Map<String, Long> collections = reports.collectionsByPlaza();

        System.out.println("\n===== COLLECTIONS BY PLAZA =====");

        if (collections.isEmpty()) {
            System.out.println("No successful toll collections yet.");
            return;
        }

        for (Map.Entry<String, Long> entry : collections.entrySet()) {
            System.out.println(
                    entry.getKey() + " -> " + Money.format(entry.getValue()));
        }
    }

    private void showCategoryCollections() {

        Map<String, Long> collections = reports.collectionsByCategory();

        System.out.println("\n===== COLLECTIONS BY CATEGORY =====");

        if (collections.isEmpty()) {
            System.out.println("No successful toll collections yet.");
            return;
        }

        for (Map.Entry<String, Long> entry : collections.entrySet()) {
            System.out.println(
                    entry.getKey() + " -> " + Money.format(entry.getValue()));
        }
    }

    private void showWalletHistory() {

        String walletId =
                input.readRequiredLine("Enter Wallet ID: ").trim();

        try {

            wallets.find(walletId);

            List<Transaction> history = reports.recentFirst(walletId);

            System.out.println("\n===== WALLET HISTORY =====");

            if (history.isEmpty()) {
                System.out.println(
                        "No transactions found for this wallet.");
                return;
            }

            for (Transaction transaction : history) {
                printTransaction(transaction);
            }

        } catch (Exception ex) {
            System.out.println("Error: " + ex.getMessage());
        }
    }

    private void showTollHistory() {

        System.out.println("\n===== TOLL HISTORY FILTER =====");
        System.out.println("Leave a field blank for all.");

        System.out.print("Plaza ID: ");
        String plazaId = input.readLine().trim().toUpperCase();

        System.out.print("Vehicle category (CAR/TRUCK/BUS): ");
        String category = input.readLine().trim().toUpperCase();

        System.out.print("Status (SUCCESS/FAILED): ");
        String status = input.readLine().trim().toUpperCase();

        if (!category.isEmpty()
                && !category.equals("CAR")
                && !category.equals("TRUCK")
                && !category.equals("BUS")) {

            System.out.println(
                    "Invalid category. Use CAR, TRUCK, BUS or blank.");
            return;
        }

        if (!status.isEmpty()
                && !status.equals("SUCCESS")
                && !status.equals("FAILED")) {

            System.out.println(
                    "Invalid status. Use SUCCESS, FAILED or blank.");
            return;
        }

        List<TollTransaction> history =
                reports.tollHistory(plazaId, category, status);

        System.out.println("\n===== TOLL HISTORY =====");

        if (history.isEmpty()) {
            System.out.println(
                    "No toll transactions matched the filters.");
            return;
        }

        for (TollTransaction toll : history) {
            printTollTransaction(toll);
        }
    }

    private void searchByTransactionId() {

        String id =
                input.readRequiredLine("Enter Transaction ID: ").trim();

        try {

            TollTransaction toll =
                    reports.findTollByTransactionId(id);

            if (toll == null) {
                System.out.println("Transaction not found.");
                return;
            }

            System.out.println("\n===== TRANSACTION DETAILS =====");

            printTollTransaction(toll);

            offerReceiptExport(toll);

        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private void searchByPassageId() {

        String id =
                input.readRequiredLine("Enter Passage ID: ").trim();

        try {

            TollTransaction toll =
                    reports.findTollByPassageId(id);

            if (toll == null) {
                System.out.println("Passage not found.");
                return;
            }

            System.out.println("\n===== PASSAGE DETAILS =====");

            printTollTransaction(toll);

            offerReceiptExport(toll);

        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private void offerReceiptExport(TollTransaction toll) {

        if (!"SUCCESS".equalsIgnoreCase(toll.getStatus())) {
            System.out.println(
                    "Receipt export is available only for successful payments.");
            return;
        }

        System.out.println("\nDo you want to export this receipt?");
        System.out.println("1. Yes");
        System.out.println("0. No");

        int choice = input.readInt("Enter choice: ");

        if (choice != 1) {
            System.out.println("Receipt export skipped.");
            return;
        }

        try {

            Vehicle vehicle = findVehicleForTag(toll.getTagId());

            String registration = vehicle == null
                    ? "N/A"
                    : vehicle.getRegistrationNumber();

            String category = vehicle == null
                    ? "N/A"
                    : vehicle.getCategory();

            Path receiptPath = receiptExporter.export(
                    toll,
                    registration,
                    category
            );

            System.out.println("\nReceipt exported successfully!");
            System.out.println(
                    "Saved at: " + receiptPath.toAbsolutePath());

            System.out.println(
                    "This was an existing transaction. No new payment was processed.");

        } catch (RuntimeException e) {
            System.out.println(
                    "Receipt export failed: " + e.getMessage());
        }
    }

    private void showDateWiseReports() {
        while (true) {
            System.out.println("\n===== DATE-WISE REPORTS =====");
            System.out.println("1. Today's Collection");
            System.out.println("2. Last 7 Days Collection");
            System.out.println("3. Monthly Collection");
            System.out.println("4. Custom Date Range");
            System.out.println("0. Back");

            int choice = input.readInt("Enter your choice: ");
            LocalDate today = LocalDate.now();
            LocalDate start;
            LocalDate end;

            switch (choice) {
                case 1 -> {
                    start = today;
                    end = today;
                }
                case 2 -> {
                    start = today.minusDays(6);
                    end = today;
                }
                case 3 -> {
                    start = today.withDayOfMonth(1);
                    end = today;
                }
                case 4 -> {
                    try {
                        start = LocalDate.parse(input.readRequiredLine("Enter start date (YYYY-MM-DD): "));
                        end = LocalDate.parse(input.readRequiredLine("Enter end date (YYYY-MM-DD): "));
                    } catch (DateTimeParseException e) {
                        System.out.println("Invalid date format. Use YYYY-MM-DD.");
                        continue;
                    }
                }
                case 0 -> { return; }
                default -> {
                    System.out.println("Invalid choice. Try again.");
                    continue;
                }
            }

            try {
                List<TollTransaction> tolls = reports.tollsByDateRange(start, end);
                long totalCollection = reports.collectionForRange(tolls);
                long successCount = tolls.stream()
                        .filter(t -> "SUCCESS".equalsIgnoreCase(t.getStatus())).count();
                long failedCount = tolls.stream()
                        .filter(t -> "FAILED".equalsIgnoreCase(t.getStatus())).count();

                System.out.println("\n===== REPORT: " + start + " to " + end + " =====");
                System.out.println("Successful tolls: " + successCount);
                System.out.println("Failed tolls (excluded): " + failedCount);
                System.out.println("Total Collection: " + Money.format(totalCollection));

                for (TollTransaction toll : tolls) {
                    printTollTransaction(toll);
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private void showLowBalanceWallets() {

        String threshold =
                input.readRequiredLine("Enter balance threshold in Rs: ");

        try {

            long thresholdPaise = Money.parse(threshold);

            List<model.Wallet> lowBalance =
                    wallets.lowBalance(thresholdPaise);

            System.out.println("\n===== LOW-BALANCE WALLETS =====");

            if (lowBalance.isEmpty()) {
                System.out.println(
                        "No wallets below this threshold.");
                return;
            }

            for (model.Wallet wallet : lowBalance) {

                System.out.println("----------------------------------");
                System.out.println("Wallet ID: " + wallet.getWalletId());
                System.out.println("Owner ID: " + wallet.getOwnerId());
                System.out.println(
                        "Balance: " + Money.format(wallet.getBalance()));
            }

        } catch (Exception ex) {
            System.out.println("Error: " + ex.getMessage());
        }
    }

    private void printTransaction(Transaction transaction) {

        if (transaction instanceof TollTransaction toll) {
            printTollTransaction(toll);
            return;
        }

        System.out.println("----------------------------------");
        System.out.println(
                "Transaction ID: " + transaction.getTransactionId());
        System.out.println("Transaction Type: WALLET RECHARGE");
        System.out.println(
                "Amount: " + Money.format(transaction.getAmount()));
        System.out.println(
                "Balance After: " + Money.format(transaction.getBalanceAfter()));
        System.out.println("Status: " + transaction.getStatus());
        System.out.println("Date/Time: " + transaction.getTimestamp());
    }

    private void printTollTransaction(TollTransaction toll) {

        Vehicle vehicle = findVehicleForTag(toll.getTagId());

        System.out.println("----------------------------------");
        System.out.println(
                "Transaction ID: " + toll.getTransactionId());
        System.out.println(
                "Passage ID: " + toll.getPassageId());

        if (vehicle != null) {
            System.out.println(
                    "Vehicle Registration: " + vehicle.getRegistrationNumber());
            System.out.println(
                    "Vehicle Category: " + vehicle.getCategory());
        }

        System.out.println("Tag ID: " + toll.getTagId());
        System.out.println("Plaza ID: " + toll.getPlazaId());
        System.out.println("Lane ID: " + toll.getLaneId());

        boolean isSuccess = "SUCCESS".equalsIgnoreCase(toll.getStatus());
        System.out.println("Amount Deducted: " + (isSuccess
                ? Money.format(toll.getAmount())
                : Money.format(0) + " (Attempted: " + Money.format(toll.getAmount()) + ")"));
        System.out.println(
                "Balance After: " + Money.format(toll.getBalanceAfter()));
        System.out.println("Status: " + toll.getStatus());
        System.out.println("Message: " + toll.getMessage());
        System.out.println("Date/Time: " + toll.getTimestamp());
    }

    private Vehicle findVehicleForTag(String tagId) {
        try {
            Tag tag = tags.find(tagId);
            return tag == null
                    ? null
                    : vehicles.findVehicleByRegistration(tag.getRegistrationNumber());
        } catch (RecordNotFoundException e) {
            return null;
        }
    }
}
