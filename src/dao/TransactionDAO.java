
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

    // Read the same MySQL time that history and duplicate receipts will show.
    private LocalDateTime savedTime(Connection connection, long id) throws SQLException {
        String query = "SELECT created_at FROM transactions WHERE transaction_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(query)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Saved transaction not found.");
                }
                return rs.getTimestamp("created_at").toLocalDateTime();
            }
        }
    }

    public TollTransaction insertToll(
            Connection connection,
            String walletId,
            long amountPaise,
            long balanceAfterPaise,
            TransactionStatus status,
            String passageId,
            String tagId,
            long plazaDatabaseId,
            String laneId,
            String message) throws SQLException {

        long walletDatabaseId = walletDatabaseId(walletId);
        long tagDatabaseId = prefixedDatabaseId(tagId, "TAG-");

        if (walletDatabaseId == 0 || tagDatabaseId == 0 || plazaDatabaseId == 0) {
            throw new SQLException("Invalid wallet, tag, or plaza ID.");
        }

        if (amountPaise <= 0 || balanceAfterPaise < 0 || status == null
                || passageId == null || passageId.isBlank()
                || laneId == null || laneId.isBlank()) {
            throw new SQLException("Toll transaction details are incomplete.");
        }

        String query = "INSERT INTO transactions "
                + "(tx_type, wallet_id, amount_paise, balance_after_paise, status, "
                + "passage_id, tag_id, plaza_id, lane_id, message) "
                + "VALUES ('TOLL', ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps =
                     connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, walletDatabaseId);
            ps.setLong(2, amountPaise);
            ps.setLong(3, balanceAfterPaise);
            ps.setString(4, status.name());
            ps.setString(5, passageId);
            ps.setLong(6, tagDatabaseId);
            ps.setLong(7, plazaDatabaseId);
            ps.setString(8, laneId);
            ps.setString(9, message);

            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    long id = rs.getLong(1);
                    return new TollTransaction(
                            "TOLL-" + id,
                            walletId.trim().toUpperCase(Locale.ROOT),
                            amountPaise,
                            balanceAfterPaise,
                            status,
                            passageId,
                            tagId.trim().toUpperCase(Locale.ROOT),
                            PlazaDAO.displayId(plazaDatabaseId),
                            laneId,
                            message,
                            savedTime(connection, id));
                }
            }
        }

        throw new SQLException("Could not save toll transaction.");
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
            throw new IllegalArgumentException("Invalid recharge amount or balance.");
        }

        String query = "INSERT INTO transactions "
                + "(tx_type, wallet_id, amount_paise, balance_after_paise, status) "
                + "VALUES ('RECHARGE', ?, ?, ?, 'SUCCESS')";

        try (PreparedStatement ps =
                     connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, walletDatabaseId);
            ps.setLong(2, amountPaise);
            ps.setLong(3, balanceAfterPaise);

            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    long id = rs.getLong(1);
                    return new RechargeTransaction(
                            "TXN-" + id,
                            walletId.trim().toUpperCase(Locale.ROOT),
                            amountPaise,
                            balanceAfterPaise,
                            TransactionStatus.SUCCESS.name(),
                            savedTime(connection, id));
                }
            }
        }

        throw new SQLException("Could not save recharge transaction.");
    }

    public List<Transaction> findByWalletId(
            Connection connection, String walletId) throws SQLException {

        List<Transaction> transactions = new ArrayList<>();
        long walletDatabaseId = walletDatabaseId(walletId);

        if (walletDatabaseId == 0) {
            return transactions;
        }

        String query = "SELECT * FROM transactions WHERE wallet_id = ? "
                + "ORDER BY created_at DESC, transaction_id DESC";

        try (PreparedStatement ps = connection.prepareStatement(query)) {
            ps.setLong(1, walletDatabaseId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    transactions.add(readTransaction(rs));
                }
            }
        }

        return transactions;
    }

    public List<TollTransaction> findAllTolls(Connection connection) throws SQLException {

        List<TollTransaction> transactions = new ArrayList<>();

        String query = "SELECT * FROM transactions WHERE tx_type = 'TOLL' "
                + "ORDER BY created_at DESC, transaction_id DESC";

        try (PreparedStatement ps = connection.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                transactions.add((TollTransaction) readTransaction(rs));
            }
        }

        return transactions;
    }

    public List<TollTransaction> findTollsByPlazaId(
            Connection connection, long plazaDatabaseId) throws SQLException {

        List<TollTransaction> transactions = new ArrayList<>();

        String query = "SELECT * FROM transactions WHERE tx_type = 'TOLL' "
                + "AND plaza_id = ? ORDER BY created_at DESC, transaction_id DESC";

        try (PreparedStatement ps = connection.prepareStatement(query)) {
            ps.setLong(1, plazaDatabaseId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    transactions.add((TollTransaction) readTransaction(rs));
                }
            }
        }

        return transactions;
    }

    public TollTransaction findTollByPassageId(
            Connection connection, String passageId) throws SQLException {

        if (passageId == null || passageId.isBlank()) {
            return null;
        }
        passageId = passageId.trim().toUpperCase(Locale.ROOT);
        String query = "SELECT * FROM transactions "
                + "WHERE tx_type = 'TOLL' AND passage_id = ?";

        try (PreparedStatement ps = connection.prepareStatement(query)) {
            ps.setString(1, passageId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return (TollTransaction) readTransaction(rs);
                }
            }
        }

        return null;
    }

    public TollTransaction findTollByTransactionId(
            Connection connection, String transactionId) throws SQLException {

        if (transactionId == null || transactionId.isBlank()) {
            return null;
        }

        String id = transactionId.trim().toUpperCase(Locale.ROOT);

        if (!id.matches("TOLL-[1-9][0-9]{0,18}")) {
            return null;
        }

        long dbId;

        try {
            dbId = Long.parseLong(id.substring(5));
        } catch (NumberFormatException e) {
            return null;
        }

        String query = "SELECT * FROM transactions "
                + "WHERE transaction_id = ? AND tx_type = 'TOLL'";

        try (PreparedStatement ps = connection.prepareStatement(query)) {
            ps.setLong(1, dbId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return (TollTransaction) readTransaction(rs);
                }
            }
        }

        return null;
    }

    private Transaction readTransaction(ResultSet rs) throws SQLException {

        String type = rs.getString("tx_type");

        String transactionId = ("TOLL".equals(type) ? "TOLL-" : "TXN-")
                + rs.getLong("transaction_id");

        String walletId = "WAL-" + rs.getLong("wallet_id");

        long amount = rs.getLong("amount_paise");
        long balanceAfter = rs.getLong("balance_after_paise");

        Timestamp createdAt = rs.getTimestamp("created_at");

        if (createdAt == null) {
            throw new SQLException("Transaction timestamp is missing.");
        }

        LocalDateTime timestamp = createdAt.toLocalDateTime();

        TransactionStatus status;

        try {
            status = TransactionStatus.valueOf(rs.getString("status"));
        } catch (IllegalArgumentException e) {
            throw new SQLException("Unknown transaction status.", e);
        }

        if ("RECHARGE".equals(type)) {
            return new RechargeTransaction(
                    transactionId, walletId, amount, balanceAfter,
                    status.name(), timestamp);
        }

        if ("TOLL".equals(type)) {

            long tagId = rs.getLong("tag_id");
            String storedTagId = rs.wasNull() ? null : "TAG-" + tagId;

            long plazaId = rs.getLong("plaza_id");
            String storedPlazaId = rs.wasNull() ? null : PlazaDAO.displayId(plazaId);

            return new TollTransaction(
                    transactionId,
                    walletId,
                    amount,
                    balanceAfter,
                    status,
                    rs.getString("passage_id"),
                    storedTagId,
                    storedPlazaId,
                    rs.getString("lane_id"),
                    rs.getString("message"),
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
