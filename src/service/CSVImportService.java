package service;

import model.Money;
import model.TollRate;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CSVImportService {

    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final TollRateService tollRateService;
    private LocalDateTime lastImportTime;

    public CSVImportService(TollRateService tollRateService) {
        this.tollRateService = tollRateService;
    }

    public LocalDateTime getLastImportTime() {
        return lastImportTime;
    }

    public String getFormattedLastImportTime() {
        return lastImportTime == null ? "N/A" : lastImportTime.format(TIMESTAMP_FORMAT);
    }

    // Import toll rates atomically from CSV file (all-or-nothing)
    public int importRates(String filePath) throws IOException {

        List<TollRate> parsedRates = new ArrayList<>();
        int lineNumber = 0;
        boolean headerChecked = false;

        try (BufferedReader reader =
                     Files.newBufferedReader(Path.of(filePath))) {

            String line;

            while ((line = reader.readLine()) != null) {

                lineNumber++;
                // Some spreadsheet programs write a UTF-8 byte order mark.
                if (lineNumber == 1 && line.startsWith("\uFEFF")) {
                    line = line.substring(1);
                }

                // Skip empty lines
                if (line.isBlank()) {
                    continue;
                }

                // Skip optional CSV header on the first non-blank line
                if (!headerChecked) {
                    headerChecked = true;
                    if (line.trim().equalsIgnoreCase("PlazaID,Category,Amount")) {
                        continue;
                    }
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
                    tollRateService.requirePlazaExists(plazaId);
                    long amountPaise = Money.parse(amount);
                    parsedRates.add(new TollRate(plazaId, category, amountPaise));
                } catch (RuntimeException e) {
                    throw new IOException(
                            "Invalid data at CSV line " + lineNumber
                                    + ": " + e.getMessage(), e);
                }
            }
        }

        if (parsedRates.isEmpty()) {
            throw new IOException("CSV file contains no toll rates to import.");
        }

        try {
            tollRateService.setAll(parsedRates);
            this.lastImportTime = LocalDateTime.now();
        } catch (RuntimeException e) {
            throw new IOException(
                    "CSV import failed and was rolled back: " + e.getMessage(), e);
        }

        return parsedRates.size();
    }
}
