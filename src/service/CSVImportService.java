package service;
import model.Money;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

public class CSVImportService {

    private final TollRateService tollRateService;

    public CSVImportService(TollRateService tollRateService) {
        this.tollRateService = tollRateService;
    }

    // Import toll rates from CSV file
    public int importRates(String filePath) throws IOException {

        int importedCount = 0;
        int lineNumber = 0;

        try (BufferedReader reader =
                     Files.newBufferedReader(Path.of(filePath))) {

            String line;

            while ((line = reader.readLine()) != null) {

                lineNumber++;

                // Skip empty lines
                if (line.isBlank()) {
                    continue;
                }

                // Skip CSV header
                if (lineNumber == 1
                        && line.trim().equalsIgnoreCase(
                        "PlazaID,Category,Amount")) {
                    continue;
                }

                String[] values = line.split(",", -1);

                if (values.length != 3) {
                    throw new IOException(
                            "Invalid CSV format at line " + lineNumber);
                }

                String plazaId = values[0].trim();
                String category = values[1].trim()
                        .toUpperCase(Locale.ROOT);
                String amount = values[2].trim();

                try {
                    long amountPaise = Money.parse(amount);

                    tollRateService.set(
                            plazaId,
                            category,
                            amountPaise
                    );

                    importedCount++;

                } catch (RuntimeException e) {
                    throw new IOException(
                            "Invalid data at CSV line " + lineNumber
                                    + ": " + e.getMessage(), e);
                }
            }
        }

        return importedCount;
    }
}