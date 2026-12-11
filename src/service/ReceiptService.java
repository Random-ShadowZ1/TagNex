package service;

import java.nio.file.Path;
import model.Money;
import model.RecordNotFoundException;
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
        System.out.println("0. Back");

        int option = input.readInt("Enter choice: ");
        if (option == 0) {
            return;
        }

        TollTransaction toll;
        if (option == 1) {
            String txId = input.readRequiredLine("Enter Transaction ID (e.g. TOLL-101): ").trim();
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
        } catch (RecordNotFoundException e) {
            return null;
        }
    }
}
