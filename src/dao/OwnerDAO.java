package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import model.Owner;

public class OwnerDAO {

    public Owner save(Connection connection, String name) throws SQLException {
        String query = "INSERT INTO owners (name) VALUES (?)";

        try (PreparedStatement preparedStatement =
                     connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
            preparedStatement.setString(1, name);
            int rowsAffected = preparedStatement.executeUpdate();
            if (rowsAffected != 1) {
                throw new SQLException("Could not save the owner.");
            }

            try (ResultSet resultSet = preparedStatement.getGeneratedKeys()) {
                if (!resultSet.next()) {
                    throw new SQLException("No owner ID returned.");
                }
                return new Owner("OWN-" + resultSet.getLong(1), name);
            }
        }
    }

    public Owner findById(Connection connection, String ownerId) throws SQLException {
        long id = databaseId(ownerId);
        if (id == 0) {
            return null;
        }

        String query = "SELECT owner_id, name FROM owners WHERE owner_id = ?";
        try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {
            preparedStatement.setLong(1, id);
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                if (resultSet.next()) {
                    return readOwner(resultSet);
                }
                return null;
            }
        }
    }

    public List<Owner> findAll(Connection connection) throws SQLException {
        List<Owner> owners = new ArrayList<>();
        String query = "SELECT owner_id, name FROM owners ORDER BY owner_id";
        try (PreparedStatement preparedStatement = connection.prepareStatement(query);
             ResultSet resultSet = preparedStatement.executeQuery()) {
            while (resultSet.next()) {
                owners.add(readOwner(resultSet));
            }
        }
        return owners;
    }

    private Owner readOwner(ResultSet resultSet) throws SQLException {
        String ownerId = "OWN-" + resultSet.getLong("owner_id");
        String name = resultSet.getString("name");
        return new Owner(ownerId, name);
    }

    // MySQL stores 12. The terminal displays OWN-12. Zero means an invalid ID.
    public static long databaseId(String ownerId) {
        if (ownerId == null) {
            return 0;
        }
        String value = ownerId.trim().toUpperCase(Locale.ROOT);
        if (!value.matches("OWN-[1-9][0-9]{0,18}")) {
            return 0;
        }
        try {
            return Long.parseLong(value.substring(4));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
