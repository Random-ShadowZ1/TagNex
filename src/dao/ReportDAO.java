package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import model.RechargeTransaction;
import model.TollTransaction;
import model.Transaction;
import model.TransactionStatus;

public class ReportDAO {

    /**
     * System summary counting only TOLL rows (RECHARGE rows are excluded).
     * Failed tolls contribute 0 to Toll_Collection.
     */
    public Map<String, Long> getSystemSummary(Connection connection) throws SQLException {
        Map<String, Long> summary = new TreeMap<>();
        String query = "SELECT "
                + "COUNT(*) AS total_tolls, "
                + "COALESCE(SUM(CASE WHEN status = 'SUCCESS' THEN 1 ELSE 0 END), 0) AS success_count, "
                + "COALESCE(SUM(CASE WHEN status = 'FAILED' THEN 1 ELSE 0 END), 0) AS failed_count, "
                + "COALESCE(SUM(CASE WHEN status = 'SUCCESS' THEN amount_paise ELSE 0 END), 0) AS total_collection "
                + "FROM transactions WHERE tx_type = 'TOLL'";

        try (PreparedStatement ps = connection.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                summary.put("Total_Transactions", rs.getLong("total_tolls"));
                summary.put("Successful_Tolls", rs.getLong("success_count"));
                summary.put("Failed_Tolls", rs.getLong("failed_count"));
                summary.put("Toll_Collection", rs.getLong("total_collection"));
            }
        }
        return summary;
    }

    /**
     * Total successful toll collection grouped by plaza (display ID like P1).
     */
    public Map<String, Long> getCollectionsByPlaza(Connection connection) throws SQLException {
        Map<String, Long> result = new TreeMap<>();
        String query = "SELECT plaza_id, COALESCE(SUM(amount_paise), 0) AS total_paise "
                + "FROM transactions "
                + "WHERE tx_type = 'TOLL' AND status = 'SUCCESS' "
                + "GROUP BY plaza_id ORDER BY plaza_id";

        try (PreparedStatement ps = connection.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String plazaId = PlazaDAO.displayId(rs.getLong("plaza_id"));
                result.put(plazaId, rs.getLong("total_paise"));
            }
        }
        return result;
    }

    /**
     * Total successful toll collection grouped by vehicle category (CAR, BUS, TRUCK).
     */
    public Map<String, Long> getCollectionsByCategory(Connection connection) throws SQLException {
        Map<String, Long> result = new TreeMap<>();
        String query = "SELECT v.category, COALESCE(SUM(t.amount_paise), 0) AS total_paise "
                + "FROM transactions t "
                + "JOIN tags tg ON t.tag_id = tg.tag_id "
                + "JOIN vehicles v ON tg.registration_number = v.registration_number "
                + "WHERE t.tx_type = 'TOLL' AND t.status = 'SUCCESS' "
                + "GROUP BY v.category ORDER BY v.category";

        try (PreparedStatement ps = connection.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.put(rs.getString("category"), rs.getLong("total_paise"));
            }
        }
        return result;
    }

    /**
     * Full wallet transaction history (TOLL + RECHARGE), newest first.
     */
    public List<Transaction> findWalletHistory(Connection connection, String walletId) throws SQLException {
        List<Transaction> result = new ArrayList<>();
        long walletDbId = parsePrefixedId(walletId, "WAL-");
        if (walletDbId == 0) {
            return result;
        }

        String query = "SELECT * FROM transactions WHERE wallet_id = ? "
                + "ORDER BY created_at DESC, transaction_id DESC";

        try (PreparedStatement ps = connection.prepareStatement(query)) {
            ps.setLong(1, walletDbId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(readTransaction(rs));
                }
            }
        }
        return result;
    }

    /**
     * All toll transactions, newest first.
     */
    public List<TollTransaction> findAllTolls(Connection connection) throws SQLException {
        List<TollTransaction> result = new ArrayList<>();
        String query = "SELECT * FROM transactions WHERE tx_type = 'TOLL' "
                + "ORDER BY created_at DESC, transaction_id DESC";

        try (PreparedStatement ps = connection.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(readTollTransaction(rs));
            }
        }
        return result;
    }

    /**
     * Date-wise toll query using inclusive start and exclusive next-day boundary:
     * created_at >= startDate 00:00:00 AND created_at < (endDate + 1 day) 00:00:00
     */
    public List<TollTransaction> findTollsByDateRange(
            Connection connection, LocalDate startDate, LocalDate endDate) throws SQLException {
        if (startDate == null || endDate == null || endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("Invalid date range.");
        }

        Timestamp startTs = Timestamp.valueOf(startDate.atStartOfDay());
        Timestamp endExclusiveTs = Timestamp.valueOf(endDate.plusDays(1).atStartOfDay());

        String query = "SELECT * FROM transactions "
                + "WHERE tx_type = 'TOLL' AND created_at >= ? AND created_at < ? "
                + "ORDER BY created_at DESC, transaction_id DESC";

        List<TollTransaction> result = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(query)) {
            ps.setTimestamp(1, startTs);
            ps.setTimestamp(2, endExclusiveTs);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(readTollTransaction(rs));
                }
            }
        }
        return result;
    }

    /**
     * Maps tag display ID (e.g. TAG-101) to [registrationNumber, category] in one query.
     */
    public Map<String, String[]> getTagVehicleMap(Connection connection) throws SQLException {
        Map<String, String[]> map = new TreeMap<>();
        String query = "SELECT tg.tag_id, v.registration_number, v.category "
                + "FROM tags tg JOIN vehicles v ON tg.registration_number = v.registration_number";

        try (PreparedStatement ps = connection.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String tagId = "TAG-" + rs.getLong("tag_id");
                map.put(tagId, new String[]{
                        rs.getString("registration_number"),
                        rs.getString("category")
                });
            }
        }
        return map;
    }

    /**
     * Filtered toll history by optional plazaId, vehicle category, and status.
     * Blank or null filters match all values.
     */
    public List<TollTransaction> findTollHistory(
            Connection connection, String plazaId, String category, String status) throws SQLException {

        StringBuilder sql = new StringBuilder(
                "SELECT t.* FROM transactions t "
                + "LEFT JOIN tags tg ON t.tag_id = tg.tag_id "
                + "LEFT JOIN vehicles v ON tg.registration_number = v.registration_number "
                + "WHERE t.tx_type = 'TOLL'");

        List<Object> params = new ArrayList<>();

        if (plazaId != null && !plazaId.trim().isEmpty()) {
            long plazaDbId = PlazaDAO.databaseId(plazaId);
            if (plazaDbId == 0) {
                return new ArrayList<>();
            }
            sql.append(" AND t.plaza_id = ?");
            params.add(plazaDbId);
        }

        if (category != null && !category.trim().isEmpty()) {
            sql.append(" AND v.category = ?");
            params.add(category.trim().toUpperCase(Locale.ROOT));
        }

        if (status != null && !status.trim().isEmpty()) {
            sql.append(" AND t.status = ?");
            params.add(status.trim().toUpperCase(Locale.ROOT));
        }

        sql.append(" ORDER BY t.created_at DESC, t.transaction_id DESC");

        List<TollTransaction> result = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(readTollTransaction(rs));
                }
            }
        }
        return result;
    }

    private Transaction readTransaction(ResultSet rs) throws SQLException {
        String txType = rs.getString("tx_type");
        if ("TOLL".equalsIgnoreCase(txType)) {
            return readTollTransaction(rs);
        }

        long id = rs.getLong("transaction_id");
        String walletId = "WAL-" + rs.getLong("wallet_id");
        long amount = rs.getLong("amount_paise");
        long balanceAfter = rs.getLong("balance_after_paise");
        String status = rs.getString("status");
        LocalDateTime createdAt = rs.getTimestamp("created_at").toLocalDateTime();

        return new RechargeTransaction("TXN-" + id, walletId, amount, balanceAfter, status, createdAt);
    }

    private TollTransaction readTollTransaction(ResultSet rs) throws SQLException {
        long id = rs.getLong("transaction_id");
        String walletId = "WAL-" + rs.getLong("wallet_id");
        long amount = rs.getLong("amount_paise");
        long balanceAfter = rs.getLong("balance_after_paise");
        TransactionStatus status = TransactionStatus.valueOf(rs.getString("status"));
        String passageId = rs.getString("passage_id");
        String tagId = "TAG-" + rs.getLong("tag_id");
        String plazaId = PlazaDAO.displayId(rs.getLong("plaza_id"));
        String laneId = rs.getString("lane_id");
        String message = rs.getString("message");
        LocalDateTime createdAt = rs.getTimestamp("created_at").toLocalDateTime();

        return new TollTransaction(
                "TOLL-" + id, walletId, amount, balanceAfter,
                status, passageId, tagId, plazaId, laneId, message, createdAt);
    }

    private long parsePrefixedId(String value, String prefix) {
        if (value == null) {
            return 0;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (normalized.startsWith(prefix)) {
            normalized = normalized.substring(prefix.length());
        }
        if (!normalized.matches("[1-9][0-9]{0,18}")) {
            return 0;
        }
        try {
            return Long.parseLong(normalized);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
