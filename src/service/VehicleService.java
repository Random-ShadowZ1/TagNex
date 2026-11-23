package service;

import java.util.List;
import java.util.Locale;

import model.Bus;
import model.Car;
import model.Owner;
import model.Truck;
import model.Vehicle;
import storage.InMemoryStore;

public class VehicleService {

    private final InMemoryStore store;
    private final OwnerService ownerService;

    public VehicleService(InMemoryStore store, OwnerService ownerService) {
        this.store = store;
        this.ownerService = ownerService;
    }

    // Default constructor for backwards compatibility
    public VehicleService(OwnerService ownerService) {
        this(new InMemoryStore(), ownerService);
    }

    public Vehicle registerVehicle(String ownerId, String registrationNumber, String category) {
        Owner owner = ownerService.findOwnerById(ownerId);
        if (owner == null) {
            throw new IllegalArgumentException("Owner not found. Register the owner first.");
        }

        String normalizedRegistration = registrationNumber.trim().toUpperCase(Locale.ROOT);
        if (!normalizedRegistration.matches("[A-Z0-9-]{5,15}")) {
            throw new IllegalArgumentException("Registration must have 5 to 15 letters, digits, or hyphens.");
        }
        if (store.getVehicle(normalizedRegistration) != null) {
            throw new IllegalArgumentException("Vehicle registration already exists.");
        }

        Vehicle vehicle = switch (category.trim().toUpperCase(Locale.ROOT)) {
            case "CAR" -> new Car(normalizedRegistration, owner.getOwnerId());
            case "BUS" -> new Bus(normalizedRegistration, owner.getOwnerId());
            case "TRUCK" -> new Truck(normalizedRegistration, owner.getOwnerId());
            default -> throw new IllegalArgumentException("Category must be CAR, BUS, or TRUCK.");
        };

        store.addVehicle(vehicle);
        return vehicle;
    }

    public Vehicle findVehicleByRegistration(String registrationNumber) {
        if (registrationNumber == null) {
            return null;
        }

        String normalizedRegistration =
                registrationNumber.trim().toUpperCase(Locale.ROOT);

        return store.getVehicle(normalizedRegistration);
    }

    public List<Vehicle> getVehicles() {
        return store.getVehicles();
    }

    public void displayVehicles() {
        List<Vehicle> vehicles = store.getVehicles();
        if (vehicles.isEmpty()) {
            System.out.println("No vehicles registered yet.");
            return;
        }

        System.out.println("Registered vehicles:");
        for (Vehicle vehicle : vehicles) {
            System.out.println(vehicle);
        }
    }
}
