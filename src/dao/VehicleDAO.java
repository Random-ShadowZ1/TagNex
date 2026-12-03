package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import model.Bus;
import model.Car;
import model.Truck;
import model.Vehicle;

public class VehicleDAO {

    public void save(Connection connection, Vehicle vehicle) throws SQLException {
        String query = "INSERT INTO vehicles (registration_number, owner_id, category) VALUES (?, ?, ?)";
        try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {
            preparedStatement.setString(1, vehicle.getRegistrationNumber());
            preparedStatement.setLong(2, OwnerDAO.databaseId(vehicle.getOwnerId()));
            preparedStatement.setString(3, vehicle.getCategory());
            int rowsAffected = preparedStatement.executeUpdate();
            if (rowsAffected != 1) {
                throw new SQLException("Could not save the vehicle.");
            }
        }
    }

    public Vehicle findByRegistration(Connection connection, String registration) throws SQLException {
        String query = "SELECT registration_number, owner_id, category FROM vehicles "
                + "WHERE registration_number = ?";
        try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {
            preparedStatement.setString(1, registration);
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                if (resultSet.next()) {
                    return readVehicle(resultSet);
                }
                return null;
            }
        }
    }

    public List<Vehicle> findAll(Connection connection) throws SQLException {
        String query = "SELECT registration_number, owner_id, category FROM vehicles ORDER BY registration_number";
        List<Vehicle> vehicles = new ArrayList<>();
        try (PreparedStatement preparedStatement = connection.prepareStatement(query);
             ResultSet resultSet = preparedStatement.executeQuery()) {
            while (resultSet.next()) {
                vehicles.add(readVehicle(resultSet));
            }
        }
        return vehicles;
    }

    private Vehicle readVehicle(ResultSet resultSet) throws SQLException {
        String registration = resultSet.getString("registration_number");
        String ownerId = "OWN-" + resultSet.getLong("owner_id");
        String category = resultSet.getString("category");
        return switch (category) {
            case "CAR" -> new Car(registration, ownerId);
            case "BUS" -> new Bus(registration, ownerId);
            case "TRUCK" -> new Truck(registration, ownerId);
            default -> throw new SQLException("Unknown vehicle category.");
        };
    }
}
