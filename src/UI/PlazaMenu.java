
package UI;

import java.util.List;
import java.util.Scanner;

import model.TollLane;
import model.TollPlaza;
import service.PlazaService;

import util.IdGenerator;

public class PlazaMenu {

    private final Scanner scanner;
    private final PlazaService plazaService;
    private final TollRateMenu tollRateMenu;

    public PlazaMenu(Scanner scanner, PlazaService plazaService,
                     TollRateMenu tollRateMenu) {
        this.scanner = scanner;
        this.plazaService = plazaService;
        this.tollRateMenu = tollRateMenu;
    }

    public void run() {
        while (true) {
            System.out.println();
            System.out.println("--- Toll Infrastructure Menu ---");
            System.out.println("1. Add Toll Plaza");
            System.out.println("2. List Plazas & Lanes");
            System.out.println("3. View Toll Rates");
            System.out.println("4. Update Toll Rates");
            System.out.println("5. Import Toll Rates from CSV");
            System.out.println("0. Back");
            System.out.print("Enter your choice: ");

            if (!scanner.hasNextLine()) {
                return;
            }

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1" -> {
                    String id = IdGenerator.nextPlazaId();
                    System.out.println("Generated Plaza ID: " + id);
                    System.out.print("Enter Plaza Name: ");

                    if (!scanner.hasNextLine()) return;

                    String name = scanner.nextLine().trim();

                    try {
                        TollPlaza plaza = plazaService.add(id, name);
                        System.out.println("Plaza added: "
                                + plaza.getPlazaId() + " - " + plaza.getName());
                        System.out.println("Automatically created lanes:");
                        System.out.println(plaza.getPlazaId() + "-L1 -> CAR -> Rs. 80.00");
                        System.out.println(plaza.getPlazaId() + "-L2 -> TRUCK -> Rs. 100.00");
                        System.out.println(plaza.getPlazaId() + "-L3 -> BUS -> Rs. 100.00");

                    } catch (Exception ex) {
                        System.out.println("Error: " + ex.getMessage());
                    }
                }

                case "2" -> {
                    List<TollPlaza> plazas = plazaService.list();

                    if (plazas.isEmpty()) {
                        System.out.println("No Toll Plazas added yet.");
                    } else {
                        System.out.println("\n===== TOLL PLAZAS & LANES =====");

                        for (TollPlaza p : plazas) {
                            System.out.println("\nPlaza: "
                                    + p.getPlazaId() + " - " + p.getName());

                            for (TollLane lane : plazaService.lanesAt(p.getPlazaId())) {
                                System.out.println("  " + lane.getLaneId() + " - "
                                        + lane.getCategory() + " - " + lane.getPlazaId());
                            }
                        }
                    }
                }

                case "3" -> tollRateMenu.viewTollRates();

                case "4" -> tollRateMenu.updateTollRate();

                case "5" -> tollRateMenu.importFromCSV();

                case "0" -> {
                    return;
                }

                default -> System.out.println("Invalid choice.");
            }
        }
    }
}
