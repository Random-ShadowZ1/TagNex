package service;

import dao.OwnerDAO;
import dao.VehicleDAO;
import database.DBConnection;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import model.Bus;
import model.Car;
import model.Owner;
import model.Truck;
import model.Vehicle;

public class VehicleService {
    private final VehicleDAO vehicles = new VehicleDAO();
    private final OwnerDAO owners = new OwnerDAO();

    public Vehicle registerVehicle(String ownerId, String registrationNumber, String category) {
        String registration = normalize(registrationNumber);
        if (!registration.matches("[A-Z0-9-]{5,15}")) {
            throw new IllegalArgumentException("Registration must have 5 to 15 letters, digits or hyphens.");
        }

        try (Connection connection = DBConnection.getConnection()) {
            Owner owner = owners.findById(connection, ownerId);
            if (owner == null) {
                throw new IllegalArgumentException("Owner not found. Register the owner first.");
            }

            Vehicle vehicle = switch (normalize(category)) {
                case "CAR" -> new Car(registration, owner.getOwnerId());
                case "BUS" -> new Bus(registration, owner.getOwnerId());
                case "TRUCK" -> new Truck(registration, owner.getOwnerId());
                default -> throw new IllegalArgumentException("Category must be CAR, BUS or TRUCK.");
            };
            vehicles.save(connection, vehicle);
            return vehicle;
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                throw new IllegalArgumentException("Vehicle registration already exists.", e);
            }
            throw new IllegalStateException("Could not register vehicle. Check MySQL.", e);
        }
    }

    public Vehicle findVehicleByRegistration(String registrationNumber) {
        try (Connection connection = DBConnection.getConnection()) {
            return vehicles.findByRegistration(connection, normalize(registrationNumber));
        } catch (SQLException e) {
            throw new IllegalStateException("Could not look up the vehicle. Check MySQL.", e);
        }
    }

    public List<Vehicle> getVehicles() {
        try (Connection connection = DBConnection.getConnection()) {
            return vehicles.findAll(connection);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not list vehicles. Check MySQL.", e);
        }
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }
}
