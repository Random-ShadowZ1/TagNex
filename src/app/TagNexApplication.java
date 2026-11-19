package app;

import java.util.Scanner;

import model.Owner;
import service.OwnerService;

public class TagNexApplication {

    public static void main(String[] args) {
        OwnerService ownerService = new OwnerService();

        try (Scanner scanner = new Scanner(System.in)) {
            while (true) {
                System.out.println();
                System.out.println("TagNex Owner Menu");
                System.out.println("1. Add owner");
                System.out.println("2. List owners");
                System.out.println("3. Find owner by ID");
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
                    case "0" -> {
                        System.out.println("Exiting TagNex.");
                        return;
                    }
                    default -> System.out.println("Invalid choice. Try again.");
                }
            }
        }
    }
}
