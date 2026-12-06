package service;

import dao.LaneDAO;
import dao.PlazaDAO;
import database.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import model.TollLane;
import model.TollPlaza;
import model.TollRate;
import storage.InMemoryStore;

public class PlazaService {

    private final InMemoryStore store;
    private final PlazaDAO plazaDAO;
    private final LaneDAO laneDAO;

    public PlazaService() {
        this(null);
    }

    public PlazaService(InMemoryStore store) {
        this.store = store;
        this.plazaDAO = new PlazaDAO();
        this.laneDAO = new LaneDAO();
        syncStoreFromDatabase();
    }

    private void syncStoreFromDatabase() {
        if (store == null) {
            return;
        }
        try (Connection connection = DBConnection.getConnection()) {
            for (TollPlaza plaza : plazaDAO.findAll(connection)) {
                store.addPlaza(plaza);
            }
            for (TollLane lane : laneDAO.findAll(connection)) {
                store.addLane(lane);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not load plaza configuration. Check MySQL.", e);
        }
    }

    /**
     * Adding a plaza automatically creates three standard lanes and rates:
     *   L1 -> CAR   -> Rs. 80.00
     *   L2 -> TRUCK -> Rs. 100.00
     *   L3 -> BUS   -> Rs. 100.00
     */
    public synchronized TollPlaza add(String name) {
        return add(null, name);
    }

    public synchronized TollPlaza add(String id, String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Plaza name cannot be empty");
        }

        String trimmedName = name.trim();
        String[] categories = {"CAR", "TRUCK", "BUS"};
        String[] laneNumbers = {"L1", "L2", "L3"};
        long[] amountsPaise = {8000L, 10000L, 10000L};

        try (Connection connection = DBConnection.getConnection()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            try {
                connection.setAutoCommit(false);

                TollPlaza plaza = plazaDAO.save(connection, trimmedName);
                long dbId = plaza.getDatabaseId();
                String plazaId = plaza.getPlazaId();

                String rateQuery = "INSERT INTO toll_rates (plaza_id, category, amount_paise) VALUES (?, ?, ?)";
                try (PreparedStatement rateStatement = connection.prepareStatement(rateQuery)) {
                    for (int i = 0; i < categories.length; i++) {
                        String laneId = plazaId + "-" + laneNumbers[i];
                        TollLane lane = laneDAO.save(connection, dbId, laneId, categories[i]);

                        rateStatement.setLong(1, dbId);
                        rateStatement.setString(2, categories[i]);
                        rateStatement.setLong(3, amountsPaise[i]);
                        rateStatement.executeUpdate();

                        if (store != null) {
                            store.addLane(lane);
                            store.setRate(new TollRate(plazaId, categories[i], amountsPaise[i]));
                        }
                    }
                }

                connection.commit();
                if (store != null) {
                    store.addPlaza(plaza);
                }
                return plaza;
            } catch (SQLException | RuntimeException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                throw e;
            } finally {
                connection.setAutoCommit(originalAutoCommit);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not save plaza configuration. Check MySQL.", e);
        }
    }

    public long databaseId(String plazaId) {
        long id = PlazaDAO.databaseId(plazaId);
        if (id == 0) {
            throw new IllegalArgumentException("Invalid plaza ID: " + plazaId);
        }
        return id;
    }

    public TollPlaza find(String id) {
        try (Connection connection = DBConnection.getConnection()) {
            return plazaDAO.findById(connection, id);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not find plaza. Check MySQL.", e);
        }
    }

    /**
     * Manual lane creation is intentionally disabled.
     * Lanes are created automatically when a plaza is created.
     */
    public TollLane addLane(String id, String plazaId) {
        throw new IllegalArgumentException(
                "Manual lane creation is disabled. Lanes are created automatically with the plaza.");
    }

    public TollLane findLane(String id, String plazaId) {
        try (Connection connection = DBConnection.getConnection()) {
            return laneDAO.findByLaneId(connection, id, plazaId);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not find lane. Check MySQL.", e);
        }
    }

    public TollLane findLaneForCategory(String plazaId, String category) {
        try (Connection connection = DBConnection.getConnection()) {
            return laneDAO.findByPlazaAndCategory(connection, plazaId, category);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not find lane for category. Check MySQL.", e);
        }
    }

    public List<TollPlaza> list() {
        try (Connection connection = DBConnection.getConnection()) {
            return plazaDAO.findAll(connection);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not list plazas. Check MySQL.", e);
        }
    }

    public List<TollLane> lanes() {
        try (Connection connection = DBConnection.getConnection()) {
            return laneDAO.findAll(connection);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not list lanes. Check MySQL.", e);
        }
    }

    public List<TollLane> lanesAt(String plazaId) {
        try (Connection connection = DBConnection.getConnection()) {
            return laneDAO.findByPlazaId(connection, plazaId);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not list lanes for plaza. Check MySQL.", e);
        }
    }
}
