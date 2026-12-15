import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import model.TollTransaction;
import model.TransactionStatus;
import service.ReceiptExportService;

public class ReceiptExportUnitTest {

    public static void main(String[] args) throws Exception {
        Path folder = Files.createTempDirectory("tagnex-receipts-");
        try {
            checkReceipts(folder);
        } finally {
            Files.deleteIfExists(folder.resolve("TOLL-998.txt"));
            Files.deleteIfExists(folder.resolve("TOLL-999.txt"));
            Files.deleteIfExists(folder);
        }
    }

    private static void checkReceipts(Path folder) throws Exception {
        ReceiptExportService exporter = new ReceiptExportService(folder);

        // 1. Null transaction rejection
        boolean nullRejected = false;
        try {
            exporter.export(null, "PB01AB1234", "CAR");
        } catch (IllegalArgumentException expected) {
            nullRejected = "Transaction cannot be null.".equals(expected.getMessage());
        }
        assertTrue(nullRejected, "Null transaction should be rejected");
        System.out.println("PASS [Receipt-1 Null Transaction]: Rejected with IllegalArgumentException");

        // 2. FAILED transaction rejection
        TollTransaction failedTx = new TollTransaction(
                "TOLL-998", "WAL-101", 8000, 2000, TransactionStatus.FAILED,
                "PSG-FAIL-998", "TAG-101", "P1", "P1-L1",
                "Insufficient wallet balance", LocalDateTime.of(2026, 12, 8, 12, 0));
        boolean failedRejected = false;
        try {
            exporter.export(failedTx, "PB01AB1234", "CAR");
        } catch (IllegalArgumentException expected) {
            failedRejected = "Only successful toll transactions can have receipts.".equals(expected.getMessage());
        }
        assertTrue(failedRejected, "FAILED transaction should be rejected");
        assertTrue(!Files.exists(folder.resolve("TOLL-998.txt")),
                "No receipt file should be created for FAILED transaction");
        System.out.println("PASS [Receipt-2 FAILED Transaction]: Rejected and no file created");

        // 3. SUCCESS transaction export + UTF-8 content + field verification + cleanup
        TollTransaction successTx = new TollTransaction(
                "TOLL-999", "WAL-101", 8000, 7000, TransactionStatus.SUCCESS,
                "PSG-OK-999", "TAG-101", "P1", "P1-L1",
                "Toll payment successful", LocalDateTime.of(2026, 12, 8, 12, 5));
        Path exported = exporter.export(successTx, "PB01AB1234", "CAR");
        assertTrue(exported.equals(folder.resolve("TOLL-999.txt")),
                "Unexpected receipt path: " + exported);
        assertTrue(Files.exists(exported), "Receipt file was not created");
        String content = Files.readString(exported, StandardCharsets.UTF_8);

        assertTrue(content.contains("Transaction ID: TOLL-999"), "Missing Transaction ID");
        assertTrue(content.contains("Passage ID: PSG-OK-999"), "Missing Passage ID");
        assertTrue(content.contains("Vehicle Registration: PB01AB1234"), "Missing Vehicle Registration");
        assertTrue(content.contains("Vehicle Category: CAR"), "Missing Vehicle Category");
        assertTrue(content.contains("FASTag ID: TAG-101"), "Missing FASTag ID");
        assertTrue(content.contains("Wallet ID: WAL-101"), "Missing Wallet ID");
        assertTrue(content.contains("Plaza ID: P1"), "Missing Plaza ID");
        assertTrue(content.contains("Lane ID: P1-L1"), "Missing Lane ID");
        assertTrue(content.contains("Amount Paid: Rs. 80.00"), "Missing Amount Paid");
        assertTrue(content.contains("Balance After: Rs. 70.00"), "Missing Balance After");
        assertTrue(content.contains("Payment Status: SUCCESS"), "Missing Payment Status");
        assertTrue(content.contains("Date/Time: 2026-12-08T12:05"), "Missing Date/Time");
        assertTrue(content.contains("Message: Toll payment successful"), "Missing Message");
        System.out.println("PASS [Receipt-3 SUCCESS Export & Fields]: Exported UTF-8 file and verified all 13 fields");

        // 4. Re-export / null vehicle fallback check (overwrites same file cleanly without payment)
        Path reExported = exporter.export(successTx, null, null);
        String reContent = Files.readString(reExported, StandardCharsets.UTF_8);
        assertTrue(reContent.contains("Vehicle Registration: N/A")
                && reContent.contains("Vehicle Category: N/A"),
                "Null vehicle fallback to N/A failed");
        System.out.println("PASS [Receipt-4 Re-export & N/A Fallback]: Re-exported cleanly without DB/payment");
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
