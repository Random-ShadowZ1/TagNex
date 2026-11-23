package service;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import model.Bus;
import model.Car;
import model.Owner;
import model.Truck;
import model.Vehicle;

import java.util.Optional;

public class VehicleService {

    private final OwnerService ownerService;
    private final Map<String, Vehicle> registeredVehicles = new LinkedHashMap<>();

    public VehicleService(OwnerService ownerService) {
        this.ownerService = ownerService;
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
        if (registeredVehicles.containsKey(normalizedRegistration)) {
            throw new IllegalArgumentException("Vehicle registration already exists.");
        }

        Vehicle vehicle = switch (category.trim().toUpperCase(Locale.ROOT)) {
            case "CAR" -> new Car(normalizedRegistration, owner.getOwnerId());
            case "BUS" -> new Bus(normalizedRegistration, owner.getOwnerId());
            case "TRUCK" -> new Truck(normalizedRegistration, owner.getOwnerId());
            default -> throw new IllegalArgumentException("Category must be CAR, BUS, or TRUCK.");
        };

        registeredVehicles.put(normalizedRegistration, vehicle);
        return vehicle;
    }

    public Vehicle findVehicleByRegistration(String registrationNumber) {

        String normalizedRegistration =
                registrationNumber.trim().toUpperCase(Locale.ROOT);

        return registeredVehicles.get(normalizedRegistration);
    }

    public void displayVehicles() {
        if (registeredVehicles.isEmpty()) {
            System.out.println("No vehicles registered yet.");
            return;
        }

        System.out.println("Registered vehicles:");
        for (Vehicle vehicle : registeredVehicles.values()) {
            System.out.println(vehicle);
        }
    }
}
