package util;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class ReceiptFileWriter {

    public Path write(Path receiptFile, String content) {
        if (receiptFile == null) {
            throw new IllegalArgumentException("Receipt file path cannot be null.");
        }
        if (content == null) {
            throw new IllegalArgumentException("Receipt content cannot be null.");
        }

        try {
            Path parent = receiptFile.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }

            try (BufferedWriter writer = Files.newBufferedWriter(receiptFile, StandardCharsets.UTF_8)) {
                writer.write(content);
            }

            return receiptFile;
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Could not export receipt: " + e.getMessage(), e);
        }
    }
}
