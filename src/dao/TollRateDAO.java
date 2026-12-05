
package dao;

import model.TollRate;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TollRateDAO {

    // Get all toll rates
    public List<TollRate> findAll(Connection connection)
            throws SQLException {

        List<TollRate> rates = new ArrayList<>();

        String query =
                "SELECT r.plaza_id, r.category, r.amount_paise, "
                        + "COALESCE(MIN(SUBSTRING_INDEX(l.lane_id, '-L', 1)), "
                        + "CONCAT('P', r.plaza_id)) AS display_plaza_id "
                        + "FROM toll_rates r "
                        + "LEFT JOIN toll_lanes l "
                        + "ON r.plaza_id = l.plaza_id AND r.category = l.category "
                        + "GROUP BY r.plaza_id, r.category, r.amount_paise "
                        + "ORDER BY r.plaza_id, r.category";

        try (PreparedStatement ps = connection.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                rates.add(readRate(rs));
            }
        }

        return rates;
    }

    // Get rates for a particular plaza
    public List<TollRate> findByPlazaId(
            Connection connection, String plazaId)
            throws SQLException {

        List<TollRate> rates = new ArrayList<>();
        long databaseId = toDatabaseId(connection, plazaId);

        String query =
                "SELECT r.plaza_id, r.category, r.amount_paise, "
                        + "COALESCE(MIN(SUBSTRING_INDEX(l.lane_id, '-L', 1)), "
                        + "CONCAT('P', r.plaza_id)) AS display_plaza_id "
                        + "FROM toll_rates r "
                        + "LEFT JOIN toll_lanes l "
                        + "ON r.plaza_id = l.plaza_id AND r.category = l.category "
                        + "WHERE r.plaza_id = ? "
                        + "GROUP BY r.plaza_id, r.category, r.amount_paise "
                        + "ORDER BY r.category";

        try (PreparedStatement ps = connection.prepareStatement(query)) {

            ps.setLong(1, databaseId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rates.add(readRate(rs));
                }
            }
        }

        return rates;
    }

    // Find rate for a plaza and vehicle category
    public TollRate findByPlazaAndCategory(
            Connection connection,
            String plazaId,
            String category) throws SQLException {

        long databaseId = toDatabaseId(connection, plazaId);
        String normalizedCategory = normalizeCategory(category);

        String query =
                "SELECT r.plaza_id, r.category, r.amount_paise, "
                        + "COALESCE(MIN(SUBSTRING_INDEX(l.lane_id, '-L', 1)), "
                        + "CONCAT('P', r.plaza_id)) AS display_plaza_id "
                        + "FROM toll_rates r "
                        + "LEFT JOIN toll_lanes l "
                        + "ON r.plaza_id = l.plaza_id AND r.category = l.category "
                        + "WHERE r.plaza_id = ? AND r.category = ? "
                        + "GROUP BY r.plaza_id, r.category, r.amount_paise";

        try (PreparedStatement ps = connection.prepareStatement(query)) {

            ps.setLong(1, databaseId);
            ps.setString(2, normalizedCategory);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return readRate(rs);
                }
            }
        }

        return null;
    }

    // Insert a new rate or update an existing rate
    public void saveOrUpdate(
            Connection connection, TollRate rate)
            throws SQLException {

        if (rate == null) {
            throw new IllegalArgumentException("Toll rate cannot be null.");
        }

        long databaseId = toDatabaseId(connection, rate.getPlazaId());
        String category = normalizeCategory(rate.getCategory());

        if (rate.getAmountPaise() <= 0) {
            throw new IllegalArgumentException("Rate must be positive.");
        }

        String query =
                "INSERT INTO toll_rates "
                        + "(plaza_id, category, amount_paise) "
                        + "VALUES (?, ?, ?) "
                        + "ON DUPLICATE KEY UPDATE "
                        + "amount_paise = VALUES(amount_paise), "
                        + "updated_at = CURRENT_TIMESTAMP";

        try (PreparedStatement ps = connection.prepareStatement(query)) {

            ps.setLong(1, databaseId);
            ps.setString(2, category);
            ps.setLong(3, rate.getAmountPaise());

            ps.executeUpdate();
        }
    }

    // Convert database row into TollRate object
    private TollRate readRate(ResultSet rs) throws SQLException {

        return new TollRate(
                rs.getString("display_plaza_id"),
                rs.getString("category"),
                rs.getLong("amount_paise")
        );
    }

    // Convert display ID (P1) into database ID (1)
    private long toDatabaseId(
            Connection connection, String plazaId)
            throws SQLException {

        if (plazaId == null || plazaId.isBlank()) {
            throw new SQLException("Invalid plaza ID.");
        }

        String normalizedId = plazaId.trim().toUpperCase(Locale.ROOT);

        String query =
                "SELECT plaza_id FROM toll_lanes "
                        + "WHERE lane_id LIKE ? LIMIT 1";

        try (PreparedStatement ps = connection.prepareStatement(query)) {

            ps.setString(1, normalizedId + "-L%");

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return rs.getLong("plaza_id");
                }
            }
        }

        throw new SQLException("Plaza not found: " + plazaId);
    }

    // Validate vehicle category
    private String normalizeCategory(String category)
            throws SQLException {

        if (category == null || category.isBlank()) {
            throw new SQLException("Vehicle category cannot be empty.");
        }

        String value = category.trim().toUpperCase(Locale.ROOT);

        if (!value.equals("CAR")
                && !value.equals("BUS")
                && !value.equals("TRUCK")) {
            throw new SQLException("Invalid vehicle category.");
        }

        return value;
    }
}
