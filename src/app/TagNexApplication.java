package app;

import java.util.Scanner;

import model.Owner;
import model.Vehicle;
import service.OwnerService;
import service.VehicleService;

public class TagNexApplication {

    public static void main(String[] args) {
        OwnerService ownerService = new OwnerService();
        VehicleService vehicleService = new VehicleService(ownerService);

        try (Scanner scanner = new Scanner(System.in)) {
            while (true) {
                System.out.println();
                System.out.println("TagNex Registration Menu");
                System.out.println("1. Add owner");
                System.out.println("2. List owners");
                System.out.println("3. Find owner by ID");
                System.out.println("4. Register vehicle");
                System.out.println("5. List vehicles");
                System.out.println("0. Exit");
                System.out.print("Enter your choice: ");

                if (!scanner.hasNextLine()) {
                    return;
                }

                String choice = scanner.nextLine().trim();

                switch (choice) {
                    case "1" -> {
                        System.out.print("Enter owner name: ");

                        if (!scanner.hasNextLine()) {
                            return;
                        }

                        String ownerName = scanner.nextLine().trim();

                        if (ownerName.isBlank()) {
                            System.out.println("Owner name cannot be blank.");
                        } else {
                            Owner owner = ownerService.registerOwner(ownerName);
                            System.out.println("Owner registered. Your ID is " + owner.getOwnerId() + ".");
                        }
                    }
                    case "2" -> ownerService.displayOwners();
                    case "3" -> {
                        System.out.print("Enter owner ID: ");

                        if (!scanner.hasNextLine()) {
                            return;
                        }

                        String ownerId = scanner.nextLine().trim();
                        Owner owner = ownerService.findOwnerById(ownerId);

                        if (owner == null) {
                            System.out.println("Owner not found.");
                        } else {
                            System.out.println("Found: " + owner);
                        }
                    }
                    case "4" -> registerVehicle(scanner, vehicleService);
                    case "5" -> vehicleService.displayVehicles();
                    case "0" -> {
                        System.out.println("Exiting TagNex.");
                        return;
                    }
                    default -> System.out.println("Invalid choice. Try again.");
                }
            }
        }
    }

    private static void registerVehicle(Scanner scanner, VehicleService vehicleService) {
        System.out.print("Enter owner ID: ");
        if (!scanner.hasNextLine()) {
            return;
        }
        String ownerId = scanner.nextLine().trim();

        System.out.print("Enter vehicle registration number: ");
        if (!scanner.hasNextLine()) {
            return;
        }
        String registrationNumber = scanner.nextLine();

        System.out.print("Enter category (CAR, BUS, or TRUCK): ");
        if (!scanner.hasNextLine()) {
            return;
        }
        String category = scanner.nextLine();

        try {
            Vehicle vehicle = vehicleService.registerVehicle(ownerId, registrationNumber, category);
            System.out.println("Vehicle registered: " + vehicle);
        } catch (IllegalArgumentException exception) {
            System.out.println(exception.getMessage());
        }
    }
}
