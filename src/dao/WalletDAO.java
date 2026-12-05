package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Locale;
import model.Wallet;

public class WalletDAO {

    public Wallet save(Connection connection, String ownerId) throws SQLException {
        long ownerDatabaseId = OwnerDAO.databaseId(ownerId);
        if (ownerDatabaseId == 0) {
            throw new SQLException("Invalid owner ID.");
        }

        String query = "INSERT INTO wallets (owner_id) VALUES (?)";
        try (PreparedStatement preparedStatement =
                     connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
            preparedStatement.setLong(1, ownerDatabaseId);
            int rowsAffected = preparedStatement.executeUpdate();
            if (rowsAffected != 1) {
                throw new SQLException("Could not save the wallet.");
            }

            try (ResultSet resultSet = preparedStatement.getGeneratedKeys()) {
                if (!resultSet.next()) {
                    throw new SQLException("No wallet ID returned.");
                }
                return new Wallet("WAL-" + resultSet.getLong(1), "OWN-" + ownerDatabaseId);
            }
        }
    }

    public Wallet findById(Connection connection, String walletId) throws SQLException {
        long id = walletDatabaseId(walletId);
        if (id == 0) {
            return null;
        }

        String query = "SELECT wallet_id, owner_id, balance_paise FROM wallets WHERE wallet_id = ?";
        try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {
            preparedStatement.setLong(1, id);
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                if (resultSet.next()) {
                    return readWallet(resultSet);
                }
                return null;
            }
        }
    }

    public Wallet findByOwnerId(Connection connection, String ownerId) throws SQLException {
        long id = OwnerDAO.databaseId(ownerId);
        if (id == 0) {
            return null;
        }

        String query = "SELECT wallet_id, owner_id, balance_paise FROM wallets WHERE owner_id = ?";
        try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {
            preparedStatement.setLong(1, id);
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                if (resultSet.next()) {
                    return readWallet(resultSet);
                }
                return null;
            }
        }
    }

    private Wallet readWallet(ResultSet resultSet) throws SQLException {
        String walletId = "WAL-" + resultSet.getLong("wallet_id");
        String ownerId = "OWN-" + resultSet.getLong("owner_id");
        long balance = resultSet.getLong("balance_paise");
        Wallet wallet = new Wallet(walletId, ownerId);
        if (balance > 0) {
            wallet.credit(balance);
        }
        return wallet;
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
