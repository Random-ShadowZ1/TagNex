package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import model.TollPlaza;

public class PlazaDAO {

    public TollPlaza save(Connection connection, String name) throws SQLException {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Plaza name cannot be empty.");
        }

        String trimmedName = name.trim();
        String query = "INSERT INTO toll_plazas (name) VALUES (?)";

        try (PreparedStatement statement =
                     connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, trimmedName);
            int rowsAffected = statement.executeUpdate();
            if (rowsAffected != 1) {
                throw new SQLException("Could not save the toll plaza.");
            }

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No plaza ID returned.");
                }
                long databaseId = keys.getLong(1);
                return new TollPlaza(databaseId, displayId(databaseId), trimmedName);
            }
        }
    }

    public TollPlaza findById(Connection connection, String plazaId) throws SQLException {
        long id = databaseId(plazaId);
        if (id == 0) {
            return null;
        }

        String query = "SELECT plaza_id, name FROM toll_plazas WHERE plaza_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return readPlaza(resultSet);
                }
                return null;
            }
        }
    }

    public List<TollPlaza> findAll(Connection connection) throws SQLException {
        List<TollPlaza> plazas = new ArrayList<>();
        String query = "SELECT plaza_id, name FROM toll_plazas ORDER BY plaza_id";

        try (PreparedStatement statement = connection.prepareStatement(query);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                plazas.add(readPlaza(resultSet));
            }
        }
        return plazas;
    }

    private TollPlaza readPlaza(ResultSet resultSet) throws SQLException {
        long databaseId = resultSet.getLong("plaza_id");
        String name = resultSet.getString("name");
        return new TollPlaza(databaseId, displayId(databaseId), name);
    }

    public static String displayId(long databaseId) {
        return "P" + databaseId;
    }

    // MySQL stores 1. The terminal displays P1. Zero means an invalid ID.
    public static long databaseId(String plazaId) {
        if (plazaId == null) {
            return 0;
        }
        String value = plazaId.trim().toUpperCase(Locale.ROOT);
        if (value.matches("P[1-9][0-9]{0,18}")) {
            value = value.substring(1);
        } else if (!value.matches("[1-9][0-9]{0,18}")) {
            return 0;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
