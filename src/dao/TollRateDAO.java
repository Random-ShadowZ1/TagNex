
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
                "SELECT plaza_id, category, amount_paise FROM toll_rates "
                        + "ORDER BY plaza_id, category";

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
        long databaseId = toDatabaseId(plazaId);

        String query =
                "SELECT plaza_id, category, amount_paise FROM toll_rates "
                        + "WHERE plaza_id = ? ORDER BY category";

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

        long databaseId = toDatabaseId(plazaId);
        String normalizedCategory = normalizeCategory(category);

        String query =
                "SELECT plaza_id, category, amount_paise FROM toll_rates "
                        + "WHERE plaza_id = ? AND category = ?";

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

        long databaseId = toDatabaseId(rate.getPlazaId());
        String category = normalizeCategory(rate.getCategory());

        if (rate.getAmountPaise() <= 0) {
            throw new IllegalArgumentException("Rate must be positive.");
        }

        String query =
                "INSERT INTO toll_rates "
                        + "(plaza_id, category, amount_paise) "
                        + "VALUES (?, ?, ?) "
                        + "ON DUPLICATE KEY UPDATE "
                        + "amount_paise = ?, "
                        + "updated_at = CURRENT_TIMESTAMP";

        try (PreparedStatement ps = connection.prepareStatement(query)) {

            ps.setLong(1, databaseId);
            ps.setString(2, category);
            ps.setLong(3, rate.getAmountPaise());
            ps.setLong(4, rate.getAmountPaise());

            ps.executeUpdate();
        }
    }

    // Convert database row into TollRate object
    private TollRate readRate(ResultSet rs) throws SQLException {

        return new TollRate(
                PlazaDAO.displayId(rs.getLong("plaza_id")),
                rs.getString("category"),
                rs.getLong("amount_paise")
        );
    }

    // Convert display ID (P1) into database ID (1)
    private long toDatabaseId(String plazaId) {
        long id = PlazaDAO.databaseId(plazaId);
        if (id == 0) {
            throw new IllegalArgumentException("Invalid plaza ID.");
        }
        return id;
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
