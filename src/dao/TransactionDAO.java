package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import model.RechargeTransaction;
import model.TollTransaction;
import model.Transaction;
import model.TransactionStatus;

public class TransactionDAO {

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
                + "status, passage_id, tag_id, plaza_id, lane_id, message FROM transactions "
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

    private Transaction readTransaction(ResultSet resultSet) throws SQLException {
        String transactionId = "TXN-" + resultSet.getLong("transaction_id");
        String walletId = "WAL-" + resultSet.getLong("wallet_id");
        long amount = resultSet.getLong("amount_paise");
        long balanceAfter = resultSet.getLong("balance_after_paise");
        TransactionStatus status;
        try {
            status = TransactionStatus.valueOf(resultSet.getString("status"));
        } catch (IllegalArgumentException e) {
            throw new SQLException("Unknown transaction status.", e);
        }

        String type = resultSet.getString("tx_type");
        if ("RECHARGE".equals(type)) {
            return new RechargeTransaction(
                    transactionId, walletId, amount, balanceAfter, status.name());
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
                    resultSet.getString("message"));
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
}
