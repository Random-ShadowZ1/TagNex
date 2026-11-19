package app;

import java.util.Scanner;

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
                            ownerService.registerOwner(ownerName);
                            System.out.println("Owner registered.");
                        }
                    }
                    case "2" -> ownerService.displayOwners();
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