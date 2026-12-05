package UI;

import java.util.List;
import java.util.Scanner;
import model.Owner;
import model.Role;
import model.Vehicle;
import service.OwnerService;
import service.VehicleService;

public class RegistrationMenu {
    private final Scanner scanner;
    private final OwnerService owners;
    private final VehicleService vehicles;

    public RegistrationMenu(Scanner scanner, OwnerService owners, VehicleService vehicles) {
        this.scanner = scanner;
        this.owners = owners;
        this.vehicles = vehicles;
    }

    public void run(Role role) {
        while (true) {
            System.out.println("\n--- Owners & Vehicles ---");
            System.out.println("1. Register owner");
            System.out.println("2. Register vehicle");
            if (role == Role.ADMIN) {
                System.out.println("3. View all owners");
                System.out.println("4. View all vehicles");
            }
            System.out.println("5. Find owner by ID");
            System.out.println("0. Back");
            String choice = read("Enter your choice: ");
            if (choice == null || choice.equals("0")) {
                return;
            }

            if (!role.canUseRegistration(choice)) {
                System.out.println("Access denied or invalid choice.");
                continue;
            }
            try {
                switch (choice) {
                    case "1" -> {
                        String name = read("Enter owner name: ");
                        if (name == null) return;
                        Owner owner = owners.registerOwner(name);
                        System.out.println("Owner registered. Your ID is " + owner.getOwnerId() + ".");
                    }
                    case "2" -> registerVehicle();
                    case "3" -> {
                        List<Owner> result = owners.getOwners();
                        if (result.isEmpty()) System.out.println("No owners registered yet.");
                        for (Owner owner : result) System.out.println(owner);
                    }
                    case "4" -> {
                        List<Vehicle> result = vehicles.getVehicles();
                        if (result.isEmpty()) System.out.println("No vehicles registered yet.");
                        for (Vehicle vehicle : result) System.out.println(vehicle);
                    }
                    case "5" -> {
                        String ownerId = read("Enter owner ID: ");
                        if (ownerId == null) return;
                        Owner owner = owners.findOwnerById(ownerId);
                        System.out.println(owner == null ? "Owner not found." : "Found: " + owner);
                    }
                    default -> System.out.println("Invalid choice.");
                }
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.out.println(e.getMessage());
            }
        }
    }

    private void registerVehicle() {
        String ownerId = read("Enter owner ID: ");
        if (ownerId == null) return;
        String registration = read("Enter registration (e.g. PB65AB1234): ");
        if (registration == null) return;
        String category = read("Enter category (CAR, BUS or TRUCK): ");
        if (category == null) return;
        Vehicle vehicle = vehicles.registerVehicle(ownerId, registration, category);
        System.out.println("Vehicle registered: " + vehicle);
    }

    private String read(String prompt) {
        System.out.print(prompt);
        return scanner.hasNextLine() ? scanner.nextLine().trim() : null;
    }
}
