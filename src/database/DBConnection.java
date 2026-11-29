package database;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class DBConnection {

    private DBConnection() {
    }

    // The caller owns this connection. Never share it between worker threads.
    public static Connection getConnection() throws SQLException {
        Properties settings = new Properties();
        try (Reader reader = Files.newBufferedReader(Path.of("db.properties"))) {
            settings.load(reader);
        } catch (IOException | IllegalArgumentException e) {
            throw new SQLException("Cannot read db.properties. Check the setup guide.", e);
        }

        String url = settings.getProperty("db.url", "").trim();
        String username = settings.getProperty("db.username", "").trim();
        String password = settings.getProperty("db.password");
        if (!url.startsWith("jdbc:mysql://") || username.isEmpty() || password == null) {
            throw new SQLException("Check db.url, db.username and db.password in db.properties.");
        }

        return DriverManager.getConnection(url, username, password);
    }
}
