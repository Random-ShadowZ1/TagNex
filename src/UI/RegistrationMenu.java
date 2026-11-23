package UI;

import java.util.Scanner;

import model.Owner;
import model.Vehicle;
import service.OwnerService;
import service.VehicleService;

public class RegistrationMenu {

    private final Scanner scanner;
    private final OwnerService ownerService;
    private final VehicleService vehicleService;

    public RegistrationMenu(Scanner scanner, OwnerService ownerService, VehicleService vehicleService) {
        this.scanner = scanner;
        this.ownerService = ownerService;
        this.vehicleService = vehicleService;
    }

    public void run() {
        while (true) {
            System.out.println();
            System.out.println("--- Owners & Vehicles Menu ---");
            System.out.println("1. Add owner");
            System.out.println("2. List owners");
            System.out.println("3. Find owner by ID");
            System.out.println("4. Register vehicle");
            System.out.println("5. List vehicles");
            System.out.println("0. Back to Main Menu");
            System.out.print("Enter your choice: ");

            if (!scanner.hasNextLine()) {
                return;
            }

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1" -> {
                    System.out.print("Enter owner name: ");
                    if (!scanner.hasNextLine()) return;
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
                    if (!scanner.hasNextLine()) return;
                    String ownerId = scanner.nextLine().trim();

                    Owner owner = ownerService.findOwnerById(ownerId);
                    if (owner == null) {
                        System.out.println("Owner not found.");
                    } else {
                        System.out.println("Found: " + owner);
                    }
                }
                case "4" -> registerVehicle();
                case "5" -> vehicleService.displayVehicles();
                case "0" -> { return; }
                default -> System.out.println("Invalid choice. Try again.");
            }
        }
    }

    private void registerVehicle() {
        System.out.print("Enter owner ID: ");
        if (!scanner.hasNextLine()) return;
        String ownerId = scanner.nextLine().trim();

        System.out.print("Enter vehicle registration number (e.g. PB65AB1234): ");
        if (!scanner.hasNextLine()) return;
        String regNumber = scanner.nextLine().trim();

        System.out.print("Enter category (CAR, BUS, or TRUCK): ");
        if (!scanner.hasNextLine()) return;
        String category = scanner.nextLine().trim();

        try {
            Vehicle vehicle = vehicleService.registerVehicle(ownerId, regNumber, category);
            System.out.println("Vehicle registered: " + vehicle);
        } catch (Exception exception) {
            System.out.println("Error: " + exception.getMessage());
        }
    }
}
