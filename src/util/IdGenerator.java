package util;

import database.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public final class IdGenerator {
    private static final long STARTING_NUMBER = 100;
    private static long currentNumber = -1;

    private IdGenerator() {
    }

    public static synchronized String nextPassageId() {
        if (currentNumber < 0) {
            currentNumber = loadStartingNumber();
        }
        currentNumber++;
        return "PSG-" + currentNumber;
    }

    private static long loadStartingNumber() {
        long maxNumber = STARTING_NUMBER;
        String query = "SELECT MAX(CAST(SUBSTRING(passage_id, 5) AS UNSIGNED)) AS max_id "
                + "FROM transactions WHERE passage_id REGEXP '^PSG-[0-9]+$'";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(query);
             ResultSet resultSet = statement.executeQuery()) {
            if (resultSet.next()) {
                long dbMax = resultSet.getLong("max_id");
                if (dbMax > maxNumber) {
                    maxNumber = dbMax;
                }
            }
        } catch (SQLException | IllegalStateException ignored) {
            // Fall back to STARTING_NUMBER if the database is unavailable.
        }
        return maxNumber;
    }
}
