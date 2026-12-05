package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import model.TollLane;

public class LaneDAO {

    public TollLane save(Connection connection, long plazaDatabaseId, String laneId, String category)
            throws SQLException {
        if (plazaDatabaseId <= 0) {
            throw new IllegalArgumentException("Invalid plaza database ID.");
        }

        String displayPlazaId = PlazaDAO.displayId(plazaDatabaseId);
        TollLane lane = new TollLane(laneId, displayPlazaId, category);

        String query = "INSERT INTO toll_lanes (plaza_id, lane_id, category) VALUES (?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setLong(1, plazaDatabaseId);
            statement.setString(2, lane.getLaneId());
            statement.setString(3, lane.getCategory());
            int rowsAffected = statement.executeUpdate();
            if (rowsAffected != 1) {
                throw new SQLException("Could not save the toll lane.");
            }
        }
        return lane;
    }

    public List<TollLane> findAll(Connection connection) throws SQLException {
        List<TollLane> lanes = new ArrayList<>();
        String query = "SELECT plaza_id, lane_id, category FROM toll_lanes ORDER BY plaza_id, lane_id";

        try (PreparedStatement statement = connection.prepareStatement(query);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                lanes.add(readLane(resultSet));
            }
        }
        return lanes;
    }

    public List<TollLane> findByPlazaId(Connection connection, String plazaId) throws SQLException {
        long databaseId = PlazaDAO.databaseId(plazaId);
        if (databaseId == 0) {
            return new ArrayList<>();
        }

        List<TollLane> lanes = new ArrayList<>();
        String query = "SELECT plaza_id, lane_id, category FROM toll_lanes WHERE plaza_id = ? ORDER BY lane_id";

        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setLong(1, databaseId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    lanes.add(readLane(resultSet));
                }
            }
        }
        return lanes;
    }

    public TollLane findByLaneId(Connection connection, String laneId, String plazaId) throws SQLException {
        long databaseId = PlazaDAO.databaseId(plazaId);
        if (databaseId == 0 || laneId == null || laneId.isBlank()) {
            return null;
        }

        String query = "SELECT plaza_id, lane_id, category FROM toll_lanes WHERE plaza_id = ? AND lane_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setLong(1, databaseId);
            statement.setString(2, laneId.trim().toUpperCase(Locale.ROOT));
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return readLane(resultSet);
                }
                return null;
            }
        }
    }

    public TollLane findByPlazaAndCategory(Connection connection, String plazaId, String category)
            throws SQLException {
        long databaseId = PlazaDAO.databaseId(plazaId);
        if (databaseId == 0 || category == null || category.isBlank()) {
            return null;
        }

        String query = "SELECT plaza_id, lane_id, category FROM toll_lanes WHERE plaza_id = ? AND category = ?";
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setLong(1, databaseId);
            statement.setString(2, category.trim().toUpperCase(Locale.ROOT));
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return readLane(resultSet);
                }
                return null;
            }
        }
    }

    private TollLane readLane(ResultSet resultSet) throws SQLException {
        String displayPlazaId = PlazaDAO.displayId(resultSet.getLong("plaza_id"));
        String laneId = resultSet.getString("lane_id");
        String category = resultSet.getString("category");
        return new TollLane(laneId, displayPlazaId, category);
    }
}
