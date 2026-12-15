package service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import model.Money;
import model.Tag;
import model.TollTransaction;
import model.Vehicle;
import util.InputReader;
import util.ReceiptFileWriter;

public class ReceiptService {

    private final ReportService reports;
    private final TagService tags;
    private final VehicleService vehicles;
    private final ReceiptFileWriter fileWriter;

    public ReceiptService(ReportService reports, TagService tags, VehicleService vehicles) {
        this.reports = reports;
        this.tags = tags;
        this.vehicles = vehicles;
        this.fileWriter = new ReceiptFileWriter();
    }

    /**
     * Shared receipt screen used by both Admin (5.8) and Operator shortcut (4.3).
     * Builds receipt from saved DB values and writes to receipts/<transaction-id>.txt.
     */
    public void openReceiptView(InputReader input) {
        System.out.println("\n===== GENERATE DIGITAL RECEIPT =====");
        System.out.println("1. Search by Transaction ID");
        System.out.println("2. Search by Passage ID");
        System.out.println("3. Open Saved Receipt by ID");
        System.out.println("0. Back");

        int option = input.readInt("Enter choice: ");
        if (option == 0) {
            return;
        }

        if (option == 3) {
            openSavedReceiptFile(input);
            return;
        }

        TollTransaction toll;
        if (option == 1) {
            String txId = normalizeTransactionId(
                    input.readRequiredLine("Enter Transaction ID (e.g. TOLL-101): "));
            toll = reports.findTollByTransactionId(txId);
        } else if (option == 2) {
            String passageId = input.readRequiredLine("Enter Passage ID: ").trim();
            toll = reports.findTollByPassageId(passageId);
        } else {
            System.out.println("Invalid option.");
            return;
        }

        if (toll == null) {
            System.out.println("No matching toll transaction found.");
            return;
        }

        String formatted = formatReceipt(toll);
        System.out.println("\n" + formatted);

        if (!"SUCCESS".equalsIgnoreCase(toll.getStatus())) {
            System.out.println("Note: Receipt file export is only available for successful payments.");
            return;
        }

        String safeId = toll.getTransactionId().replaceAll("[^A-Za-z0-9._-]", "_");
        Path savedPath = fileWriter.write(Path.of("receipts", safeId + ".txt"), formatted);
        System.out.println("Receipt saved at: " + savedPath.toAbsolutePath());
    }

    private void openSavedReceiptFile(InputReader input) {
        String txId = normalizeTransactionId(
                input.readRequiredLine("Enter Transaction ID (e.g. TOLL-101): "));
        if (!txId.matches("TOLL-[1-9][0-9]{0,18}")) {
            System.out.println("Enter a valid toll transaction ID.");
            return;
        }
        Path receiptFile = Path.of("receipts", txId + ".txt");

        if (!Files.exists(receiptFile)) {
            System.out.println("No saved receipt file found for " + txId + ".");
            return;
        }

        try {
            System.out.println("\n" + Files.readString(receiptFile, StandardCharsets.UTF_8));
            System.out.println("Loaded from: " + receiptFile.toAbsolutePath());
        } catch (IOException e) {
            System.out.println("Could not read receipt file: " + e.getMessage());
        }
    }

    private String normalizeTransactionId(String raw) {
        String id = raw.trim().toUpperCase(Locale.ROOT);
        return id.matches("[1-9][0-9]*") ? "TOLL-" + id : id;
    }

    public String formatReceipt(TollTransaction toll) {
        Vehicle vehicle = findVehicle(toll.getTagId());
        String registration = vehicle == null ? "N/A" : vehicle.getRegistrationNumber();
        String category = vehicle == null ? "N/A" : vehicle.getCategory();
        boolean success = "SUCCESS".equalsIgnoreCase(toll.getStatus());

        return "========================================\n"
                + "             TAGNEX TOLL RECEIPT        \n"
                + "========================================\n"
                + "Transaction ID   : " + toll.getTransactionId() + "\n"
                + "Passage ID       : " + toll.getPassageId() + "\n"
                + "Vehicle Reg.     : " + registration + "\n"
                + "Vehicle Category : " + category + "\n"
                + "FASTag ID        : " + toll.getTagId() + "\n"
                + "Wallet ID        : " + toll.getWalletId() + "\n"
                + "Plaza ID         : " + toll.getPlazaId() + "\n"
                + "Lane ID          : " + toll.getLaneId() + "\n"
                + "----------------------------------------\n"
                + "Amount Deducted  : " + (success ? Money.format(toll.getAmount()) : Money.format(0)) + "\n"
                + "Balance After    : " + Money.format(toll.getBalanceAfter()) + "\n"
                + "Status           : " + toll.getStatus() + "\n"
                + "Date/Time        : " + toll.getTimestamp() + "\n"
                + "Message          : " + toll.getMessage() + "\n"
                + "========================================\n";
    }

    private Vehicle findVehicle(String tagId) {
        try {
            Tag tag = tags.find(tagId);
            return tag == null ? null : vehicles.findVehicleByRegistration(tag.getRegistrationNumber());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
