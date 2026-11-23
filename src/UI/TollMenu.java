
package UI;

import model.TollLane;
import model.TollPlaza;
import model.TollRate;
import model.TollReceipt;
import model.TollRequest;
import model.TollTransaction;
import service.PaymentProcessor;
import service.PlazaService;
import service.TollRateService;
import util.InputReader;
import thread.TollSimulation;

public class TollMenu {

    private final InputReader input;
    private final PaymentProcessor payments;
    private final PlazaService plazas;
    private final TollRateService rates;
    private final TollSimulation simulation;

    public TollMenu(InputReader input, PaymentProcessor payments,
                    PlazaService plazas, TollRateService rates) {
        this.input = input;
        this.payments = payments;
        this.plazas = plazas;
        this.rates = rates;
        this.simulation = new TollSimulation(payments);
    }

    public void run() throws InterruptedException {

        while (true) {

            System.out.println("\n========== TOLL MENU ==========");
            System.out.println("1. Process passage");
            System.out.println("2. View all configuration");
            System.out.println("3. Add plaza");
            System.out.println("4. Add lane");
            System.out.println("5. Set rate");
            System.out.println("6. Plaza detail");
            System.out.println("7. Concurrent distinct passages");
            System.out.println("8. Concurrent duplicate passage");
            System.out.println("0. Back");

            int choice = input.readInt("Enter choice: ");

            try {
                switch (choice) {

                    case 1 -> processPassage();

                    case 2 -> viewConfiguration();

                    case 3 -> addPlaza();

                    case 4 -> addLane();

                    case 5 -> setRate();

                    case 6 -> plazaDetail();

                    case 7 -> runDistinctSimulation();

                    case 8 -> runDuplicateSimulation();

                    case 0 -> {
                        return;
                    }

                    default -> System.out.println("Invalid choice. Try again.");
                }

            } catch (RuntimeException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private void processPassage() {

        String passageId = input.readRequiredLine("Enter passage ID: ");
        String tagId = input.readRequiredLine("Enter tag ID: ");
        String plazaId = input.readRequiredLine("Enter plaza ID: ");
        String laneId = input.readRequiredLine("Enter lane ID: ");

        TollRequest request = new TollRequest(
                passageId, tagId, plazaId, laneId
        );

        TollReceipt receipt = payments.process(request);

        System.out.println("\n========== TOLL RECEIPT ==========");
        System.out.println(receipt);

        TollTransaction transaction = receipt.getTransaction();

        if (receipt.isReplay()) {
            System.out.println("Previous passage result retrieved. No new debit or gate action.");
        } else if ("SUCCESS".equals(transaction.getStatus())) {
            System.out.println("Payment successful. Simulated gate opened.");
        } else {
            System.out.println("Payment failed. Gate remains closed.");
        }
    }

    private void runDistinctSimulation() throws InterruptedException {

        int count = input.readInt("Enter number of vehicles: ");

        if (count <= 0) {
            System.out.println("Number of vehicles must be positive.");
            return;
        }

        TollRequest[] requests = new TollRequest[count];

        for (int i = 0; i < count; i++) {

            System.out.println("\nEnter details for vehicle " + (i + 1));

            String passageId = input.readRequiredLine("Enter passage ID: ");
            String tagId = input.readRequiredLine("Enter tag ID: ");
            String plazaId = input.readRequiredLine("Enter plaza ID: ");
            String laneId = input.readRequiredLine("Enter lane ID: ");

            requests[i] = new TollRequest(
                    passageId, tagId, plazaId, laneId
            );
        }

        simulation.runDistinctPassages(requests);
    }

    private void runDuplicateSimulation() throws InterruptedException {

        String passageId = input.readRequiredLine("Enter passage ID: ");
        String tagId = input.readRequiredLine("Enter tag ID: ");
        String plazaId = input.readRequiredLine("Enter plaza ID: ");
        String laneId = input.readRequiredLine("Enter lane ID: ");

        int threadCount = input.readInt("Enter number of threads: ");

        if (threadCount <= 1) {
            System.out.println("Enter at least 2 threads.");
            return;
        }

        TollRequest request = new TollRequest(
                passageId, tagId, plazaId, laneId
        );

        simulation.runDuplicatePassage(request, threadCount);
    }

    private void viewConfiguration() {

        System.out.println("\n========== PLAZAS ==========");

        for (TollPlaza plaza : plazas.list()) {
            System.out.println(plaza);
        }

        System.out.println("\n========== LANES ==========");

        for (TollLane lane : plazas.lanes()) {
            System.out.println(lane);
        }

        System.out.println("\n========== TOLL RATES ==========");

        for (TollRate rate : rates.list()) {
            System.out.println(rate);
        }
    }

    private void addPlaza() {

        String plazaId = input.readRequiredLine("Enter plaza ID: ");
        String name = input.readRequiredLine("Enter plaza name: ");

        TollPlaza plaza = plazas.add(plazaId, name);

        System.out.println("Plaza added successfully: " + plaza);
    }

    private void addLane() {

        String laneId = input.readRequiredLine("Enter lane ID: ");
        String plazaId = input.readRequiredLine("Enter plaza ID: ");

        TollLane lane = plazas.addLane(laneId, plazaId);

        System.out.println("Lane added successfully: " + lane);
    }

    private void setRate() {

        String plazaId = input.readRequiredLine("Enter plaza ID: ");
        String category = input.readRequiredLine(
                "Enter vehicle category (CAR/BUS/TRUCK): "
        );

        long amount = input.readLong(
                "Enter toll amount in paise: "
        );

        rates.set(plazaId, category, amount);

        System.out.println("Toll rate configured successfully.");
    }

    private void plazaDetail() {

        String plazaId = input.readRequiredLine("Enter plaza ID: ");

        TollPlaza plaza = plazas.find(plazaId);

        if (plaza == null) {
            System.out.println("Plaza not found.");
            return;
        }

        System.out.println("\n========== PLAZA DETAILS ==========");
        System.out.println(plaza);

        System.out.println("\nLanes:");

        for (TollLane lane : plazas.lanesAt(plazaId)) {
            System.out.println(lane);
        }

        System.out.println("\nConfigured rates:");

        boolean found = false;

        for (TollRate rate : rates.list()) {
            if (rate.getPlazaId().equalsIgnoreCase(plazaId)) {
                System.out.println(rate);
                found = true;
            }
        }

        if (!found) {
            System.out.println("No rates configured for this plaza.");
        }
    }
}

