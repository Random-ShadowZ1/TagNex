
package service;

import model.Money;
import model.TollTransaction;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class ReceiptExportService {

    private static final Path RECEIPT_FOLDER =
            Path.of("output", "receipts");

    public Path export(
            TollTransaction transaction,
            String vehicleRegistration,
            String vehicleCategory) {

        if (transaction == null) {
            throw new IllegalArgumentException("Transaction cannot be null.");
        }

        if (!"SUCCESS".equalsIgnoreCase(transaction.getStatus())) {
            throw new IllegalArgumentException(
                    "Only successful toll transactions can have receipts.");
        }

        String transactionId = transaction.getTransactionId();
        String safeFileName = transactionId.replaceAll("[^A-Za-z0-9._-]", "_");

        Path receiptFile = RECEIPT_FOLDER.resolve(safeFileName + ".txt");

        StringBuilder content = new StringBuilder();

        content.append("========================================\n");
        content.append("             TAGNEX TOLL RECEIPT         \n");
        content.append("========================================\n\n");

        content.append("Transaction ID: ")
                .append(transaction.getTransactionId()).append("\n");

        content.append("Passage ID: ")
                .append(transaction.getPassageId()).append("\n");

        content.append("Vehicle Registration: ")
                .append(vehicleRegistration == null ? "N/A" : vehicleRegistration)
                .append("\n");

        content.append("Vehicle Category: ")
                .append(vehicleCategory == null ? "N/A" : vehicleCategory)
                .append("\n");

        content.append("FASTag ID: ")
                .append(transaction.getTagId()).append("\n");

        content.append("Wallet ID: ")
                .append(transaction.getWalletId()).append("\n");

        content.append("Plaza ID: ")
                .append(transaction.getPlazaId()).append("\n");

        content.append("Lane ID: ")
                .append(transaction.getLaneId()).append("\n");

        content.append("----------------------------------------\n");

        content.append("Amount Paid: ")
                .append(Money.format(transaction.getAmount())).append("\n");

        content.append("Balance After: ")
                .append(Money.format(transaction.getBalanceAfter())).append("\n");

        content.append("Payment Status: ")
                .append(transaction.getStatus()).append("\n");

        content.append("Date/Time: ")
                .append(transaction.getTimestamp()).append("\n");

        content.append("Message: ")
                .append(transaction.getMessage()).append("\n");

        content.append("\n========================================\n");
        content.append("        Thank you for using TagNex!      \n");
        content.append("========================================\n");

        try {
            Files.createDirectories(RECEIPT_FOLDER);

            Files.writeString(
                    receiptFile,
                    content.toString(),
                    StandardCharsets.UTF_8
            );

            return receiptFile;

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Could not export receipt: " + e.getMessage(), e);
        }
    }
}
