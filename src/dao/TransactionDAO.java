package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import model.RechargeTransaction;
import model.TollTransaction;
import model.Transaction;
import model.TransactionStatus;

public class TransactionDAO {

    public TollTransaction insertToll(
            Connection connection,
            String walletId,
            long amountPaise,
            long balanceAfterPaise,
            TransactionStatus status,
            String passageId,
            String tagId,
            long plazaDatabaseId,
            String plazaId,
            String laneId,
            String message) throws SQLException {
        long walletDatabaseId = walletDatabaseId(walletId);
        long tagDatabaseId = prefixedDatabaseId(tagId, "TAG-");
        if (walletDatabaseId == 0 || tagDatabaseId == 0 || plazaDatabaseId == 0) {
            throw new SQLException("Invalid wallet, tag, or plaza ID.");
        }
        if (amountPaise <= 0 || balanceAfterPaise < 0 || status == null
                || passageId == null || passageId.isBlank() || laneId == null || laneId.isBlank()) {
            throw new SQLException("Toll transaction details are incomplete.");
        }

        String query = "INSERT INTO transactions "
                + "(tx_type, wallet_id, amount_paise, balance_after_paise, status, "
                + "passage_id, tag_id, plaza_id, lane_id, message) "
                + "VALUES ('TOLL', ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement preparedStatement =
                     connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
            preparedStatement.setLong(1, walletDatabaseId);
            preparedStatement.setLong(2, amountPaise);
            preparedStatement.setLong(3, balanceAfterPaise);
            preparedStatement.setString(4, status.name());
            preparedStatement.setString(5, passageId);
            preparedStatement.setLong(6, tagDatabaseId);
            preparedStatement.setLong(7, plazaDatabaseId);
            preparedStatement.setString(8, laneId);
            preparedStatement.setString(9, message);
            int rowsAffected = preparedStatement.executeUpdate();
            if (rowsAffected != 1) {
                throw new SQLException("Could not save the toll transaction.");
            }

            try (ResultSet resultSet = preparedStatement.getGeneratedKeys()) {
                if (!resultSet.next()) {
                    throw new SQLException("No transaction ID returned.");
                }
                return new TollTransaction(
                        "TOLL-" + resultSet.getLong(1),
                        walletId.trim().toUpperCase(Locale.ROOT),
                        amountPaise,
                        balanceAfterPaise,
                        status,
                        passageId,
                        tagId.trim().toUpperCase(Locale.ROOT),
                        plazaId.trim(),
                        laneId,
                        message);
            }
        }
    }

    public RechargeTransaction insertRecharge(
            Connection connection,
            String walletId,
            long amountPaise,
            long balanceAfterPaise) throws SQLException {
        long walletDatabaseId = walletDatabaseId(walletId);
        if (walletDatabaseId == 0) {
            throw new SQLException("Invalid wallet ID.");
        }
        if (amountPaise <= 0 || balanceAfterPaise < 0) {
            throw new IllegalArgumentException("Recharge amount must be positive and balance cannot be negative.");
        }

        String query = "INSERT INTO transactions "
                + "(tx_type, wallet_id, amount_paise, balance_after_paise, status) "
                + "VALUES ('RECHARGE', ?, ?, ?, 'SUCCESS')";
        try (PreparedStatement preparedStatement =
                     connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
            preparedStatement.setLong(1, walletDatabaseId);
            preparedStatement.setLong(2, amountPaise);
            preparedStatement.setLong(3, balanceAfterPaise);
            int rowsAffected = preparedStatement.executeUpdate();
            if (rowsAffected != 1) {
                throw new SQLException("Could not save the recharge transaction.");
            }

            try (ResultSet resultSet = preparedStatement.getGeneratedKeys()) {
                if (!resultSet.next()) {
                    throw new SQLException("No transaction ID returned.");
                }
                return new RechargeTransaction(
                        "TXN-" + resultSet.getLong(1),
                        walletId.trim().toUpperCase(Locale.ROOT),
                        amountPaise,
                        balanceAfterPaise,
                        TransactionStatus.SUCCESS.name());
            }
        }
    }

    public List<Transaction> findByWalletId(Connection connection, String walletId) throws SQLException {
        List<Transaction> transactions = new ArrayList<>();
        long walletDatabaseId = walletDatabaseId(walletId);
        if (walletDatabaseId == 0) {
            return transactions;
        }

        String query = "SELECT transaction_id, tx_type, wallet_id, amount_paise, balance_after_paise, "
                + "status, created_at, passage_id, tag_id, plaza_id, lane_id, message FROM transactions "
                + "WHERE wallet_id = ? ORDER BY created_at DESC, transaction_id DESC";
        try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {
            preparedStatement.setLong(1, walletDatabaseId);
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                while (resultSet.next()) {
                    transactions.add(readTransaction(resultSet));
                }
            }
        }
        return transactions;
    }

    public List<TollTransaction> findAllTolls(Connection connection) throws SQLException {
        List<TollTransaction> transactions = new ArrayList<>();
        String query = "SELECT transaction_id, tx_type, wallet_id, amount_paise, balance_after_paise, "
                + "status, created_at, passage_id, tag_id, plaza_id, lane_id, message FROM transactions "
                + "WHERE tx_type = 'TOLL' ORDER BY created_at DESC, transaction_id DESC";
        try (PreparedStatement preparedStatement = connection.prepareStatement(query);
             ResultSet resultSet = preparedStatement.executeQuery()) {
            while (resultSet.next()) {
                transactions.add((TollTransaction) readTransaction(resultSet));
            }
        }
        return transactions;
    }

    public List<TollTransaction> findTollsByPlazaId(Connection connection, long plazaDatabaseId)
            throws SQLException {
        List<TollTransaction> transactions = new ArrayList<>();
        String query = "SELECT transaction_id, tx_type, wallet_id, amount_paise, balance_after_paise, "
                + "status, created_at, passage_id, tag_id, plaza_id, lane_id, message FROM transactions "
                + "WHERE tx_type = 'TOLL' AND plaza_id = ? ORDER BY created_at DESC, transaction_id DESC";
        try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {
            preparedStatement.setLong(1, plazaDatabaseId);
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                while (resultSet.next()) {
                    transactions.add((TollTransaction) readTransaction(resultSet));
                }
            }
        }
        return transactions;
    }

    public TollTransaction findTollByPassageId(Connection connection, String passageId) throws SQLException {
        if (passageId == null || passageId.isBlank()) {
            return null;
        }

        String query = "SELECT transaction_id, tx_type, wallet_id, amount_paise, balance_after_paise, "
                + "status, created_at, passage_id, tag_id, plaza_id, lane_id, message FROM transactions "
                + "WHERE tx_type = 'TOLL' AND passage_id = ?";
        try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {
            preparedStatement.setString(1, passageId);
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                if (resultSet.next()) {
                    Transaction transaction = readTransaction(resultSet);
                    return (TollTransaction) transaction;
                }
                return null;
            }
        }
    }

    private Transaction readTransaction(ResultSet resultSet) throws SQLException {
        String type = resultSet.getString("tx_type");
        String transactionId = ("TOLL".equals(type) ? "TOLL-" : "TXN-")
                + resultSet.getLong("transaction_id");
        String walletId = "WAL-" + resultSet.getLong("wallet_id");
        long amount = resultSet.getLong("amount_paise");
        long balanceAfter = resultSet.getLong("balance_after_paise");
        Timestamp createdAt = resultSet.getTimestamp("created_at");
        if (createdAt == null) {
            throw new SQLException("Transaction timestamp is missing.");
        }
        LocalDateTime timestamp = createdAt.toLocalDateTime();
        TransactionStatus status;
        try {
            status = TransactionStatus.valueOf(resultSet.getString("status"));
        } catch (IllegalArgumentException e) {
            throw new SQLException("Unknown transaction status.", e);
        }

        if ("RECHARGE".equals(type)) {
            return new RechargeTransaction(
                    transactionId, walletId, amount, balanceAfter, status.name(), timestamp);
        }
        if ("TOLL".equals(type)) {
            long tagId = resultSet.getLong("tag_id");
            String storedTagId = resultSet.wasNull() ? null : "TAG-" + tagId;
            long plazaId = resultSet.getLong("plaza_id");
            String storedPlazaId = resultSet.wasNull() ? null : Long.toString(plazaId);
            return new TollTransaction(
                    transactionId,
                    walletId,
                    amount,
                    balanceAfter,
                    status,
                    resultSet.getString("passage_id"),
                    storedTagId,
                    storedPlazaId,
                    resultSet.getString("lane_id"),
                    resultSet.getString("message"),
                    timestamp);
        }
        throw new SQLException("Unknown transaction type.");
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

    private long prefixedDatabaseId(String value, String prefix) {
        if (value == null) {
            return 0;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!normalized.matches(prefix + "[1-9][0-9]{0,18}")) {
            return 0;
        }
        try {
            return Long.parseLong(normalized.substring(prefix.length()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

}
