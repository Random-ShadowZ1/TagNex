
package service;

import dao.TollRateDAO;
import database.DBConnection;
import model.TollRate;
import model.Vehicle;
import storage.InMemoryStore;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class TollRateService {

    private final InMemoryStore store;
    private final PlazaService plazas;
    private final TollRateDAO tollRateDAO;

    public TollRateService(InMemoryStore store, PlazaService plazas) {
        this.store = store;
        this.plazas = plazas;
        this.tollRateDAO = new TollRateDAO();
    }

    // Add or update a toll rate
    public void set(String plazaId, String category, long amount) {

        if (plazas.find(plazaId) == null) {
            throw new IllegalArgumentException("Plaza not found");
        }

        TollRate rate = new TollRate(plazaId, category, amount);

        try (Connection connection = DBConnection.getConnection()) {

            tollRateDAO.saveOrUpdate(connection, rate);

            // Keep in-memory data synchronized
            store.setRate(rate);

        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Could not save toll rate.", e);
        }
    }

    // Validate that a plaza exists in configuration
    public void requirePlazaExists(String plazaId) {
        if (plazas.find(plazaId) == null) {
            throw new IllegalArgumentException("Plaza not found");
        }
    }

    // Atomically add or update multiple toll rates in a single transaction
    public void setAll(List<TollRate> rates) {
        if (rates == null || rates.isEmpty()) {
            return;
        }

        for (TollRate rate : rates) {
            if (rate == null) {
                throw new IllegalArgumentException("Toll rate cannot be null.");
            }
            requirePlazaExists(rate.getPlazaId());
        }

        try (Connection connection = DBConnection.getConnection()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            try {
                connection.setAutoCommit(false);

                for (TollRate rate : rates) {
                    tollRateDAO.saveOrUpdate(connection, rate);
                }

                connection.commit();

                // Synchronize in-memory store only after database commit succeeds
                for (TollRate rate : rates) {
                    store.setRate(rate);
                }
            } catch (SQLException | RuntimeException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                if (e instanceof RuntimeException runtimeException) {
                    throw runtimeException;
                }
                throw new IllegalStateException(
                        "Could not import toll rates.", e);
            } finally {
                connection.setAutoCommit(originalAutoCommit);
            }
        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Could not import toll rates.", e);
        }
    }

    // Calculate toll amount for a vehicle
    public long calculate(String plazaId, Vehicle vehicle) {

        if (plazas.find(plazaId) == null) {
            throw new IllegalArgumentException("Plaza not found");
        }

        if (vehicle == null) {
            throw new IllegalArgumentException("Vehicle cannot be null");
        }

        return getRateAmount(plazaId, vehicle.getCategory());
    }

    // Get rate for a particular plaza and category
    public long getRateAmount(String plazaId, String category) {

        try (Connection connection = DBConnection.getConnection()) {

            TollRate rate = tollRateDAO.findByPlazaAndCategory(
                    connection, plazaId, category);

            if (rate == null) {
                throw new IllegalArgumentException(
                        "Toll rate not configured for this category");
            }

            return rate.getAmountPaise();

        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Could not retrieve toll rate.", e);
        }
    }

    // Get all toll rates
    public List<TollRate> list() {

        try (Connection connection = DBConnection.getConnection()) {

            return tollRateDAO.findAll(connection);

        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Could not retrieve toll rates.", e);
        }
    }
}
