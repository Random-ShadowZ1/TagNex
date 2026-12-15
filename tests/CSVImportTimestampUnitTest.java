import UI.TollRateMenu;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Scanner;
import model.TollRate;
import service.CSVImportService;
import service.TollRateService;

public class CSVImportTimestampUnitTest {

    public static void main(String[] args) throws Exception {
        // Zero-DB stub for TollRateService (constructor does not touch DB)
        TollRateService stubRateService = new TollRateService(null) {
            @Override
            public void requirePlazaExists(String plazaId) {
                // No-op in-memory validation stub
            }

            @Override
            public void setAll(List<TollRate> rates) {
                // No-op in-memory persistence stub
            }
        };

        CSVImportService csvService = new CSVImportService(stubRateService);

        // 1. Before any import, timestamp is null and formatted is "N/A"
        assertTrue(csvService.getLastImportTime() == null, "Initial lastImportTime should be null");
        assertTrue("N/A".equals(csvService.getFormattedLastImportTime()),
                "Initial formatted timestamp should be N/A");
        System.out.println("PASS [TS-1 Initial State]: lastImportTime=null, formatted=N/A");

        // 2. Valid CSV import captures LocalDateTime and formats yyyy-MM-dd HH:mm:ss
        Path tempDir = Files.createTempDirectory("tagnex-csv-ts-");
        Path csvFile = tempDir.resolve("rates.csv");
        try {
            Files.writeString(csvFile, "\uFEFFPlazaID,Category,Amount\nP1,CAR,80\nP1,BUS,120\n",
                    StandardCharsets.UTF_8);

            LocalDateTime before = LocalDateTime.now().minusSeconds(1);
            int count = csvService.importRates(csvFile.toString());
            LocalDateTime after = LocalDateTime.now().plusSeconds(1);

            assertTrue(count == 2, "Expected 2 imported rows, got " + count);
            LocalDateTime captured = csvService.getLastImportTime();
            assertTrue(captured != null && !captured.isBefore(before) && !captured.isAfter(after),
                    "Captured timestamp out of expected range");
            String formatted = csvService.getFormattedLastImportTime();
            assertTrue(formatted.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}"),
                    "Unexpected timestamp format: " + formatted);
            System.out.println("PASS [TS-2 Import Capture]: count=" + count + ", Imported at=" + formatted);

            // 3. TollRateMenu displays "Imported at: <timestamp>"
            String menuInput = "3\n" + csvFile + "\n0\n";
            Scanner scanner = new Scanner(new ByteArrayInputStream(menuInput.getBytes(StandardCharsets.UTF_8)));
            PrintStream origOut = System.out;
            ByteArrayOutputStream outBytes = new ByteArrayOutputStream();
            try {
                System.setOut(new PrintStream(outBytes, true, StandardCharsets.UTF_8));
                TollRateMenu menu = new TollRateMenu(scanner, stubRateService, csvService);
                menu.run();
            } finally {
                System.setOut(origOut);
            }
            String uiOut = outBytes.toString(StandardCharsets.UTF_8);
            assertTrue(uiOut.contains("2 toll rate(s) imported successfully."), "Success count message missing");
            assertTrue(uiOut.contains("Imported at: "), "Imported at timestamp line missing in TollRateMenu");
            System.out.println("PASS [TS-3 TollRateMenu Display]: Output contains 'Imported at: ...'");
        } finally {
            Files.deleteIfExists(csvFile);
            Files.deleteIfExists(tempDir);
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
