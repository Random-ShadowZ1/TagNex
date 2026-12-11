
package UI;

import java.io.IOException;
import java.util.List;
import java.util.Scanner;

import model.Money;
import model.TollRate;
import service.CSVImportService;
import service.TollRateService;

public class TollRateMenu {

    private final Scanner scanner;
    private final TollRateService tollRateService;
    private final CSVImportService csvImportService;

    public TollRateMenu(Scanner scanner,
                        TollRateService tollRateService,
                        CSVImportService csvImportService) {
        this.scanner = scanner;
        this.tollRateService = tollRateService;
        this.csvImportService = csvImportService;
    }

    public void run() {
        while (true) {
            System.out.println();
            System.out.println("--- Toll Rate Management Menu ---");
            System.out.println("1. View Toll Rates");
            System.out.println("2. Update Toll Rate");
            System.out.println("3. Import Toll Rates from CSV");
            System.out.println("0. Back");
            System.out.print("Enter your choice: ");

            if (!scanner.hasNextLine()) {
                return;
            }

            String choice = scanner.nextLine().trim();

            switch (choice) {

                case "1" -> viewTollRates();

                case "2" -> updateTollRate();

                case "3" -> importFromCSV();

                case "0" -> {
                    return;
                }

                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private void viewTollRates() {
        try {
            List<TollRate> rates = tollRateService.list();

            if (rates.isEmpty()) {
                System.out.println("No toll rates available.");
                return;
            }

            System.out.println("\n===== TOLL RATES =====");

            for (TollRate rate : rates) {
                System.out.println(
                        "Plaza: " + rate.getPlazaId()
                                + " | Category: " + rate.getCategory()
                                + " | Amount: " + Money.format(rate.getAmountPaise())
                );
            }

        } catch (Exception ex) {
            System.out.println("Error: " + ex.getMessage());
        }
    }

    private void updateTollRate() {
        try {
            System.out.print("Enter Plaza ID (e.g. P1): ");
            String plazaId = scanner.nextLine().trim();

            System.out.print("Enter Vehicle Category (CAR/BUS/TRUCK): ");
            String category = scanner.nextLine().trim().toUpperCase();

            System.out.print("Enter New Amount (in Rs.): ");
            String amountInput = scanner.nextLine().trim();

            long amountPaise = Money.parse(amountInput);

            tollRateService.set(plazaId, category, amountPaise);

            System.out.println("Toll rate updated successfully!");

        } catch (Exception ex) {
            System.out.println("Error: " + ex.getMessage());
        }
    }

    private void importFromCSV() {
        try {
            System.out.print("Enter CSV file path: ");
            String filePath = scanner.nextLine().trim();

            int count = csvImportService.importRates(filePath);

            System.out.println(count + " toll rate(s) imported successfully.");
            System.out.println("Imported at: " + csvImportService.getFormattedLastImportTime());

        } catch (IOException ex) {
            System.out.println("CSV Import Error: " + ex.getMessage());

        } catch (Exception ex) {
            System.out.println("Error: " + ex.getMessage());
        }
    }
}
