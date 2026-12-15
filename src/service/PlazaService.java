package service;

import model.Money;
import model.TollLane;
import model.TollPlaza;
import model.TollRate;
import storage.InMemoryStore;

import database.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class PlazaService {

    private final InMemoryStore store;
    private final Map<String, Long> databasePlazaIds = new LinkedHashMap<>();

    public PlazaService(InMemoryStore store) {
        this.store = store;
        loadFromDatabase();
    }

    private void loadFromDatabase() {
        Map<Long, String> displayIds = new LinkedHashMap<>();
        Map<Long, String> names = new LinkedHashMap<>();

        try (Connection connection = DBConnection.getConnection()) {
            String plazaQuery = "SELECT plaza_id, name FROM toll_plazas ORDER BY plaza_id";
            try (PreparedStatement statement = connection.prepareStatement(plazaQuery);
                 ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    long databaseId = resultSet.getLong("plaza_id");
                    names.put(databaseId, resultSet.getString("name"));
                }
            }

            String laneQuery = "SELECT plaza_id, lane_id, category FROM toll_lanes ORDER BY plaza_id, lane_id";
            try (PreparedStatement statement = connection.prepareStatement(laneQuery);
                 ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    long databaseId = resultSet.getLong("plaza_id");
                    String laneId = resultSet.getString("lane_id");
                    displayIds.putIfAbsent(databaseId, displayIdFromLane(laneId, databaseId));
                }
            }

            for (Map.Entry<Long, String> plaza : names.entrySet()) {
                long databaseId = plaza.getKey();
                String displayId = displayIds.computeIfAbsent(databaseId,
                        id -> "P" + id);
                TollPlaza tollPlaza = new TollPlaza(displayId, plaza.getValue());
                store.addPlaza(tollPlaza);
                databasePlazaIds.put(displayId, databaseId);
            }

            try (PreparedStatement statement = connection.prepareStatement(laneQuery);
                 ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    long databaseId = resultSet.getLong("plaza_id");
                    String displayId = displayIds.get(databaseId);
                    if (displayId != null) {
                        store.addLane(new TollLane(
                                resultSet.getString("lane_id"),
                                displayId,
                                resultSet.getString("category")));
                    }
                }
            }

            String rateQuery = "SELECT plaza_id, category, amount_paise FROM toll_rates ORDER BY plaza_id, category";
            try (PreparedStatement statement = connection.prepareStatement(rateQuery);
                 ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    String displayId = displayIds.get(resultSet.getLong("plaza_id"));
                    if (displayId != null) {
                        store.setRate(new TollRate(
                                displayId,
                                resultSet.getString("category"),
                                resultSet.getLong("amount_paise")));
                    }
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not load plaza configuration. Check MySQL.", e);
        }
    }

    private String displayIdFromLane(String laneId, long databaseId) {
        if (laneId != null) {
            String normalizedLaneId = laneId.trim().toUpperCase(Locale.ROOT);
            int suffixStart = normalizedLaneId.lastIndexOf("-L");
            if (suffixStart > 0 && normalizedLaneId.substring(suffixStart + 2).matches("[1-3]")) {
                return normalizedLaneId.substring(0, suffixStart);
            }
        }
        return "P" + databaseId;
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

        String requestedId = (id == null || id.trim().isEmpty())
                ? null
                : id.trim().toUpperCase(Locale.ROOT);

        if (requestedId != null && store.getPlaza(requestedId) != null) {
            throw new IllegalArgumentException("Plaza ID already exists");
        }

        long databaseId = saveToDatabase(name.trim(), requestedId);
        String displayId = requestedId != null ? requestedId : "P" + databaseId;
        TollPlaza plaza = new TollPlaza(displayId, name.trim());
        databasePlazaIds.put(displayId, databaseId);
        store.addPlaza(plaza);

        addStandardLane(plaza, "L1", "CAR", "80");
        addStandardLane(plaza, "L2", "TRUCK", "100");
        addStandardLane(plaza, "L3", "BUS", "100");

        return plaza;
    }

    public synchronized long databaseId(String plazaId) {
        if (plazaId == null) {
            throw new IllegalArgumentException("Plaza ID is required.");
        }
        Long id = databasePlazaIds.get(plazaId.trim().toUpperCase(Locale.ROOT));
        if (id == null) {
            throw new IllegalArgumentException("Plaza is not connected to a database record.");
        }
        return id;
    }

    private long saveToDatabase(String name, String requestedPlazaId) {
        try (Connection connection = DBConnection.getConnection()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            try {
                connection.setAutoCommit(false);
                long databaseId;
                String plazaQuery = "INSERT INTO toll_plazas (name) VALUES (?)";
                try (PreparedStatement statement = connection.prepareStatement(
                        plazaQuery, Statement.RETURN_GENERATED_KEYS)) {
                    statement.setString(1, name);
                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("Could not save the toll plaza.");
                    }
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("No plaza ID returned.");
                        }
                        databaseId = keys.getLong(1);
                    }
                }

                String plazaId = requestedPlazaId != null
                        ? requestedPlazaId
                        : "P" + databaseId;
                if (store.getPlaza(plazaId) != null) {
                    throw new IllegalArgumentException("Plaza ID already exists: " + plazaId);
                }

                String[] categories = {"CAR", "TRUCK", "BUS"};
                String[] laneNumbers = {"L1", "L2", "L3"};
                long[] amountsPaise = {8000, 10000, 10000};
                String laneQuery = "INSERT INTO toll_lanes (plaza_id, lane_id, category) VALUES (?, ?, ?)";
                String rateQuery = "INSERT INTO toll_rates (plaza_id, category, amount_paise) VALUES (?, ?, ?)";
                try (PreparedStatement laneStatement = connection.prepareStatement(laneQuery);
                     PreparedStatement rateStatement = connection.prepareStatement(rateQuery)) {
                    for (int i = 0; i < categories.length; i++) {
                        laneStatement.setLong(1, databaseId);
                        laneStatement.setString(2, plazaId + "-" + laneNumbers[i]);
                        laneStatement.setString(3, categories[i]);
                        laneStatement.executeUpdate();

                        rateStatement.setLong(1, databaseId);
                        rateStatement.setString(2, categories[i]);
                        rateStatement.setLong(3, amountsPaise[i]);
                        rateStatement.executeUpdate();
                    }
                }
                connection.commit();
                return databaseId;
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

    private void addStandardLane(TollPlaza plaza, String laneNumber, String category, String amountRs) {
        String laneId = plaza.getPlazaId() + "-" + laneNumber;
        store.addLane(new TollLane(laneId, plaza.getPlazaId(), category));
        // Money.parse converts Rs. 80.00 into internally stored paise.
        store.setRate(new TollRate(plaza.getPlazaId(), category, Money.parse(amountRs)));
    }

    public TollPlaza find(String id) {
        if (id == null) {
            return null;
        }
        return store.getPlaza(id.trim().toUpperCase());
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
        if (id == null || plazaId == null) {
            return null;
        }

        TollLane lane = store.getLane(id.trim().toUpperCase());
        if (lane == null) {
            return null;
        }
        if (!lane.getPlazaId().equalsIgnoreCase(plazaId.trim())) {
            return null;
        }

        return lane;
    }

    public TollLane findLaneForCategory(String plazaId, String category) {
        if (plazaId == null || category == null) {
            return null;
        }

        String normalizedCategory = category.trim().toUpperCase();

        for (TollLane lane : lanesAt(plazaId)) {
            if (lane.getCategory().equals(normalizedCategory)) {
                return lane;
            }
        }

        return null;
    }

    public List<TollPlaza> list() {
        return store.getPlazas();
    }

    public List<TollLane> lanes() {
        return store.getLanes();
    }

    public List<TollLane> lanesAt(String plazaId) {
        List<TollLane> result = new ArrayList<>();
        if (plazaId == null) {
            return result;
        }

        for (TollLane lane : store.getLanes()) {
            if (lane.getPlazaId().equalsIgnoreCase(plazaId.trim())) {
                result.add(lane);
            }
        }

        return result;
    }
}
