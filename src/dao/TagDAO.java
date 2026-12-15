package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import model.Tag;
import model.TagStatus;

public class TagDAO {

    public Tag save(Connection connection, Tag tag) throws SQLException {
        long walletDatabaseId = walletDatabaseId(tag.getWalletId());
        if (walletDatabaseId == 0) {
            throw new SQLException("Invalid wallet ID.");
        }
        if (tag.getRegistrationNumber() == null || tag.getStatus() == null) {
            throw new SQLException("Tag registration and status are required.");
        }

        String query = "INSERT INTO tags (registration_number, wallet_id, status) VALUES (?, ?, ?)";
        try (PreparedStatement preparedStatement =
                     connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
            preparedStatement.setString(1, tag.getRegistrationNumber());
            preparedStatement.setLong(2, walletDatabaseId);
            preparedStatement.setString(3, tag.getStatus().name());
            int rowsAffected = preparedStatement.executeUpdate();
            if (rowsAffected != 1) {
                throw new SQLException("Could not save the tag.");
            }

            try (ResultSet resultSet = preparedStatement.getGeneratedKeys()) {
                if (!resultSet.next()) {
                    throw new SQLException("No tag ID returned.");
                }
                Tag savedTag = new Tag(
                        "TAG-" + resultSet.getLong(1),
                        tag.getRegistrationNumber(),
                        "WAL-" + walletDatabaseId);
                savedTag.setStatus(tag.getStatus());
                return savedTag;
            }
        }
    }

    public Tag findById(Connection connection, String tagId) throws SQLException {
        return findById(connection, tagId, false);
    }

    // Hold the tag status stable until the payment transaction finishes.
    public Tag findForPayment(Connection connection, String tagId) throws SQLException {
        return findById(connection, tagId, true);
    }

    private Tag findById(Connection connection, String tagId, boolean lock) throws SQLException {
        long id = tagDatabaseId(tagId);
        if (id == 0) {
            return null;
        }

        String query = "SELECT tag_id, registration_number, wallet_id, status FROM tags WHERE tag_id = ?"
                + (lock ? " FOR SHARE" : "");
        try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {
            preparedStatement.setLong(1, id);
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                if (resultSet.next()) {
                    return readTag(resultSet);
                }
                return null;
            }
        }
    }

    public Tag findByVehicle(Connection connection, String registration) throws SQLException {
        if (registration == null || registration.isBlank()) {
            return null;
        }

        String query = "SELECT tag_id, registration_number, wallet_id, status FROM tags "
                + "WHERE registration_number = ?";
        try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {
            preparedStatement.setString(1, registration.trim().toUpperCase(Locale.ROOT));
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                if (resultSet.next()) {
                    return readTag(resultSet);
                }
                return null;
            }
        }
    }

    public List<Tag> findAll(Connection connection) throws SQLException {
        List<Tag> tags = new ArrayList<>();
        String query = "SELECT tag_id, registration_number, wallet_id, status FROM tags ORDER BY tag_id";
        try (PreparedStatement preparedStatement = connection.prepareStatement(query);
             ResultSet resultSet = preparedStatement.executeQuery()) {
            while (resultSet.next()) {
                tags.add(readTag(resultSet));
            }
        }
        return tags;
    }

    public void updateStatus(Connection connection, String tagId, TagStatus status) throws SQLException {
        long id = tagDatabaseId(tagId);
        if (id == 0) {
            throw new SQLException("Invalid tag ID.");
        }
        if (status == null) {
            throw new SQLException("Tag status is required.");
        }

        String query = "UPDATE tags SET status = ? WHERE tag_id = ?";
        try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {
            preparedStatement.setString(1, status.name());
            preparedStatement.setLong(2, id);
            int rowsAffected = preparedStatement.executeUpdate();
            if (rowsAffected == 0 && findById(connection, tagId) == null) {
                throw new SQLException("Tag not found.");
            }
        }
    }

    private Tag readTag(ResultSet resultSet) throws SQLException {
        Tag tag = new Tag(
                "TAG-" + resultSet.getLong("tag_id"),
                resultSet.getString("registration_number"),
                "WAL-" + resultSet.getLong("wallet_id"));
        try {
            tag.setStatus(TagStatus.valueOf(resultSet.getString("status")));
        } catch (IllegalArgumentException e) {
            throw new SQLException("Unknown tag status.", e);
        }
        return tag;
    }

    private long tagDatabaseId(String tagId) {
        if (tagId == null) {
            return 0;
        }
        String value = tagId.trim().toUpperCase(Locale.ROOT);
        if (!value.matches("TAG-[1-9][0-9]{0,18}")) {
            return 0;
        }
        try {
            return Long.parseLong(value.substring(4));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private long walletDatabaseId(String walletId) {
        if (walletId == null) {
            return 0;
        }
        String value = walletId.trim().toUpperCase(Locale.ROOT);
        if (!value.matches("WAL-[1-9][0-9]{0,18}")) {
            return 0;
        }
        try {
            return Long.parseLong(value.substring(4));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
