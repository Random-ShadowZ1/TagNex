
package UI;

import model.RecordNotFoundException;
import model.Role;
import model.Tag;
import model.TollLane;
import model.TollPlaza;
import model.TollRate;
import model.TollReceipt;
import model.TollRequest;
import model.TollTransaction;
import model.TagStatus;
import model.Vehicle;
import service.PaymentProcessor;
import service.PlazaService;
import service.ReceiptExportService;
import service.ReportService;
import service.TagService;
import service.TollRateService;
import service.VehicleService;
import util.IdGenerator;
import util.InputReader;
import thread.TollSimulation;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class TollMenu {

    private final InputReader input;
    private final PaymentProcessor payments;
    private final PlazaService plazas;
    private final TollRateService rates;
    private final TagService tags;
    private final VehicleService vehicles;
    private final TollSimulation simulation;
    private final ReportService reports;
    private final ReceiptExportService receiptExporter =
            new ReceiptExportService();

    public TollMenu(InputReader input, PaymentProcessor payments,
                    PlazaService plazas, TollRateService rates,
                    TagService tags, VehicleService vehicles,
                    ReportService reports) {

        this.input = input;
        this.payments = payments;
        this.plazas = plazas;
        this.rates = rates;
        this.tags = tags;
        this.vehicles = vehicles;
        this.reports = reports;
        this.simulation = new TollSimulation(payments);
    }

    public void run(Role role) {
        while (true) {
            System.out.println("\n========== TOLL PROCESSING ==========");
            System.out.println("1. Make Toll Payment");
            System.out.println("2. Search Toll Transaction");

            if (role == Role.OPERATOR) {
                System.out.println("3. Receipt Shortcut");
            }

            if (role == Role.ADMIN) {
                System.out.println("4. View all configuration");
                System.out.println("5. Plaza detail");
            }

            System.out.println("0. Back");

            int choice = input.readInt("Enter choice: ");

            if (choice == 0) return;

            if (!role.canUseToll(choice)) {
                System.out.println("Access denied or invalid choice.");
                continue;
            }

            try {
                switch (choice) {
                    case 1 -> makeTollPayment();
                    case 2 -> searchTollTransaction();
                    case 3 -> receiptShortcut();
                    case 4 -> viewConfiguration();
                    case 5 -> plazaDetail();
                }
            } catch (java.util.NoSuchElementException e) {
                throw e;
            } catch (RuntimeException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    public void runSimulation(Role role) throws InterruptedException {

        if (role != Role.ADMIN) {
            System.out.println("Access denied.");
            return;
        }

        while (true) {
            System.out.println("\n========== TRAFFIC SIMULATION ==========");
            System.out.println("1. Concurrent distinct passages");
            System.out.println("2. Concurrent duplicate passage (5 workers)");
            System.out.println("3. Bulk traffic simulation");
            System.out.println("0. Back");

            int choice = input.readInt("Enter choice: ");

            try {
                switch (choice) {
                    case 1 -> runDistinctSimulation();
                    case 2 -> runDuplicateSimulation();
                    case 3 -> runBulkSimulation();
                    case 0 -> { return; }
                    default -> System.out.println("Invalid choice. Try again.");
                }
            } catch (java.util.NoSuchElementException e) {
                throw e;
            } catch (RuntimeException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private void makeTollPayment() {

        String category = input.readRequiredLine(
                        "Enter vehicle category (CAR/TRUCK/BUS): ")
                .trim().toUpperCase();

        if (!category.equals("CAR")
                && !category.equals("TRUCK")
                && !category.equals("BUS")) {
            throw new IllegalArgumentException(
                    "Category must be CAR, TRUCK, or BUS");
        }

        String registration = input.readRequiredLine(
                        "Enter vehicle registered number: ")
                .trim().toUpperCase();

        Vehicle vehicle =
                vehicles.findVehicleByRegistration(registration);

        if (vehicle == null) {
            throw new IllegalArgumentException(
                    "Vehicle not registered. Register the vehicle first.");
        }

        if (!vehicle.getCategory().equals(category)) {
            throw new IllegalArgumentException(
                    "Vehicle category does not match its registered category ("
                            + vehicle.getCategory() + ")");
        }

        Tag tag = tags.byVehicle(vehicle.getRegistrationNumber());

        if (tag == null) {
            throw new IllegalArgumentException(
                    "No FASTag is registered for this vehicle.");
        }

        String plazaId = choosePlaza();

        TollLane lane =
                plazas.findLaneForCategory(plazaId, category);

        if (lane == null) {
            throw new IllegalArgumentException(
                    "No lane configured for category " + category);
        }

        String passageId = IdGenerator.nextPassageId();

        long tollAmount = rates.calculate(plazaId, vehicle);

        System.out.println("\n========== PASSAGE CREATED ==========");
        System.out.println("Passage ID: " + passageId);
        System.out.println("Vehicle: " + vehicle.getRegistrationNumber());
        System.out.println("Category: " + vehicle.getCategory());
        System.out.println("FASTag: " + tag.getTagId());
        System.out.println("Plaza: " + plazaId);
        System.out.println("Lane: " + lane.getLaneId()
                + " (" + lane.getCategory() + ")");
        System.out.println("Toll: " + model.Money.format(tollAmount));

        TollRequest request = new TollRequest(
                passageId,
                tag.getTagId(),
                plazaId,
                lane.getLaneId()
        );

        TollReceipt receipt = payments.process(request);
        TollTransaction transaction = receipt.getTransaction();

        System.out.println("\n========== TOLL PAYMENT RESULT ==========");
        System.out.println("Passage ID: " + transaction.getPassageId());
        System.out.println("Vehicle: " + vehicle.getRegistrationNumber());
        System.out.println("Category: " + vehicle.getCategory());

        long deducted = 0;

        if (!receipt.isReplay()
                && "SUCCESS".equals(transaction.getStatus())) {
            deducted = transaction.getAmount();
        }

        System.out.println("Amount deducted: "
                + model.Money.format(deducted));

        System.out.println("Balance after: "
                + model.Money.format(transaction.getBalanceAfter()));

        if (receipt.isReplay()) {
            System.out.println("Status: NOT PROCESSED (DUPLICATE)");
            System.out.println(
                    "Message: Duplicate passage detected - no new debit.");
        } else {
            System.out.println("Status: " + transaction.getStatus());
            System.out.println("Message: " + transaction.getMessage());
        }

        System.out.println("Date/Time: " + transaction.getTimestamp());

        if (receipt.isReplay()) {
            System.out.println(
                    "Payment was not processed again. Existing passage was returned.");
        } else if ("SUCCESS".equals(transaction.getStatus())) {
            System.out.println(
                    "Payment successful. Simulated gate opened.");
        } else {
            System.out.println(
                    "Payment failed. Gate remains closed.");
        }

        // Export receipt only for successful transactions.
        // Replay does not process payment again.
        if ("SUCCESS".equalsIgnoreCase(transaction.getStatus())) {

            System.out.println("\nDo you want to export the toll receipt?");
            System.out.println("1. Yes");
            System.out.println("0. No");

            int choice = input.readInt("Enter choice: ");

            if (choice == 1) {
                try {
                    Path receiptPath = receiptExporter.export(
                            transaction,
                            vehicle.getRegistrationNumber(),
                            vehicle.getCategory()
                    );

                    System.out.println(
                            "Receipt exported successfully!");

                    System.out.println(
                            "Saved at: " + receiptPath.toAbsolutePath());

                } catch (RuntimeException e) {
                    System.out.println(
                            "Receipt export failed: " + e.getMessage());
                }
            }
        }
    }

    private String choosePlaza() {

        if (plazas.list().isEmpty()) {
            throw new IllegalArgumentException(
                    "No toll plaza is configured.");
        }

        System.out.println("\nAvailable toll plazas:");

        for (TollPlaza plaza : plazas.list()) {
            System.out.println(
                    plaza.getPlazaId() + " - " + plaza.getName());
        }

        return input.readRequiredLine("Enter plaza ID: ")
                .trim().toUpperCase();
    }

    private void runDistinctSimulation() throws InterruptedException {

        int count = input.readInt("Enter number of vehicles: ");

        if (count <= 0) {
            System.out.println(
                    "Number of vehicles must be positive.");
            return;
        }

        TollRequest[] requests = new TollRequest[count];

        for (int i = 0; i < count; i++) {
            System.out.println("\nEnter details for vehicle " + (i + 1));
            requests[i] = buildGeneratedRequest();
        }

        simulation.runDistinctPassages(requests);
    }

    private void runDuplicateSimulation() throws InterruptedException {

        System.out.println(
                "Duplicate passage simulation uses exactly 5 workers.");

        System.out.println("\nEnter details for one vehicle.");

        TollRequest request = buildGeneratedRequest();

        simulation.runDuplicatePassage(request, 5);
    }

    private void runBulkSimulation() throws InterruptedException {

        int requestCount =
                readPositiveInteger("Enter total number of toll requests: ");

        int workerCount = readPositiveInteger("Worker threads (1-" + TollSimulation.MAX_WORKERS + "): ");
        while (workerCount > TollSimulation.MAX_WORKERS) {
            workerCount = readPositiveInteger("Enter at most " + TollSimulation.MAX_WORKERS + " workers: ");
        }

        List<Tag> activeTags = new ArrayList<>();

        for (Tag tag : tags.list()) {
            if (tag.getStatus() == TagStatus.ACTIVE) {
                activeTags.add(tag);
            }
        }

        List<TollPlaza> configuredPlazas = plazas.list();

        if (activeTags.isEmpty()) {
            throw new IllegalStateException(
                    "No active FASTags are available for simulation.");
        }

        if (configuredPlazas.isEmpty()) {
            throw new IllegalStateException(
                    "No toll plazas are configured.");
        }

        TollRequest[] requests = new TollRequest[requestCount];

        Set<String> passageIds = new HashSet<>();

        for (int i = 0; i < requestCount; i++) {

            Tag tag = activeTags.get(i % activeTags.size());

            Vehicle vehicle =
                    vehicles.findVehicleByRegistration(
                            tag.getRegistrationNumber());

            if (vehicle == null) {
                throw new IllegalStateException(
                        "Vehicle linked to FASTag was not found.");
            }

            TollPlaza plaza =
                    configuredPlazas.get(i % configuredPlazas.size());

            TollLane lane =
                    plazas.findLaneForCategory(
                            plaza.getPlazaId(),
                            vehicle.getCategory());

            if (lane == null) {
                throw new IllegalStateException(
                        "No lane is configured for "
                                + vehicle.getCategory() + ".");
            }

            String passageId;

            do {
                passageId = IdGenerator.nextPassageId();
            } while (!passageIds.add(passageId));

            requests[i] = new TollRequest(
                    passageId,
                    tag.getTagId(),
                    plaza.getPlazaId(),
                    lane.getLaneId()
            );
        }

        simulation.runBulkSimulation(requests, workerCount);
    }

    private int readPositiveInteger(String prompt) {

        while (true) {

            int value = input.readInt(prompt);

            if (value > 0) {
                return value;
            }

            System.out.println("Enter a positive integer.");
        }
    }

    private TollRequest buildGeneratedRequest() {

        String category = input.readRequiredLine(
                        "Enter vehicle category (CAR/TRUCK/BUS): ")
                .trim().toUpperCase();

        if (!category.equals("CAR")
                && !category.equals("TRUCK")
                && !category.equals("BUS")) {
            throw new IllegalArgumentException(
                    "Category must be CAR, TRUCK, or BUS");
        }

        String registration = input.readRequiredLine(
                        "Enter vehicle registered number: ")
                .trim().toUpperCase();

        Vehicle vehicle =
                vehicles.findVehicleByRegistration(registration);

        if (vehicle == null) {
            throw new IllegalArgumentException(
                    "Vehicle not registered.");
        }

        if (!vehicle.getCategory().equals(category)) {
            throw new IllegalArgumentException(
                    "Vehicle category does not match its registered category.");
        }

        Tag tag = tags.byVehicle(registration);

        if (tag == null) {
            throw new IllegalArgumentException(
                    "No FASTag is registered for this vehicle.");
        }

        String plazaId = choosePlaza();

        TollLane lane =
                plazas.findLaneForCategory(plazaId, category);

        if (lane == null) {
            throw new IllegalArgumentException(
                    "No lane configured for category " + category);
        }

        return new TollRequest(
                IdGenerator.nextPassageId(),
                tag.getTagId(),
                plazaId,
                lane.getLaneId()
        );
    }

    private void viewConfiguration() {

        System.out.println("\n========== PLAZAS ==========");

        for (TollPlaza plaza : plazas.list()) {
            System.out.println(plaza);
        }

        System.out.println("\n========== LANES ==========");

        for (TollLane lane : plazas.lanes()) {
            System.out.println(
                    lane.getLaneId()
                            + " - Plaza " + lane.getPlazaId()
                            + " - Category " + lane.getCategory());
        }

        System.out.println("\n========== TOLL RATES ==========");

        for (TollRate rate : rates.list()) {
            System.out.println(rate);
        }
    }

    private void plazaDetail() {

        String plazaId = input.readRequiredLine("Enter plaza ID: ")
                .trim().toUpperCase();

        TollPlaza plaza = plazas.find(plazaId);

        if (plaza == null) {
            System.out.println("Plaza not found.");
            return;
        }

        System.out.println("\n========== PLAZA DETAILS ==========");
        System.out.println(plaza);

        System.out.println("\nLanes:");

        for (TollLane lane : plazas.lanesAt(plazaId)) {

            long amount =
                    rates.getRateAmount(plazaId, lane.getCategory());

            System.out.println(
                    lane.getLaneId()
                            + " - " + lane.getCategory()
                            + " - Toll " + model.Money.format(amount));
        }

        System.out.println("\nConfigured rates:");

        for (TollRate rate : rates.list()) {
            if (rate.getPlazaId().equalsIgnoreCase(plazaId)) {
                System.out.println(rate);
            }
        }
    }

    private void searchTollTransaction() {
        TollTransaction toll = findExistingTollTransaction();
        if (toll == null) {
            return;
        }
        System.out.println("\n===== TRANSACTION DETAILS =====");
        printTollSummary(toll);
    }

    private void receiptShortcut() {
        TollTransaction toll = findExistingTollTransaction();
        if (toll == null) {
            return;
        }

        if (!"SUCCESS".equalsIgnoreCase(toll.getStatus())) {
            System.out.println("Receipt export is available only for successful payments.");
            return;
        }

        Vehicle vehicle = findVehicleForTag(toll.getTagId());

        String registration = vehicle == null ? "N/A" : vehicle.getRegistrationNumber();
        String category = vehicle == null ? "N/A" : vehicle.getCategory();

        // Reuses ReceiptExportService without calling PaymentProcessor.process().
        Path receiptPath = receiptExporter.export(toll, registration, category);
        System.out.println("\nReceipt exported successfully!");
        System.out.println("Saved at: " + receiptPath.toAbsolutePath());
        System.out.println("This was an existing transaction. No new payment was processed.");
    }

    private TollTransaction findExistingTollTransaction() {
        System.out.println("\nSearch by:");
        System.out.println("1. Transaction ID");
        System.out.println("2. Passage ID");
        System.out.println("0. Back");

        int option = input.readInt("Enter choice: ");
        if (option == 0) {
            return null;
        }

        TollTransaction toll;
        if (option == 1) {
            String txId = input.readRequiredLine("Enter Transaction ID: ").trim();
            toll = reports.findTollByTransactionId(txId);
        } else if (option == 2) {
            String passageId = input.readRequiredLine("Enter Passage ID: ").trim();
            toll = reports.findTollByPassageId(passageId);
        } else {
            System.out.println("Invalid search option.");
            return null;
        }

        if (toll == null) {
            System.out.println("No matching toll transaction found.");
            return null;
        }
        return toll;
    }

    private Vehicle findVehicleForTag(String tagId) {
        try {
            Tag tag = tags.find(tagId);
            return tag == null
                    ? null
                    : vehicles.findVehicleByRegistration(tag.getRegistrationNumber());
        } catch (RecordNotFoundException e) {
            return null;
        }
    }

    private void printTollSummary(TollTransaction toll) {
        System.out.println("Transaction ID: " + toll.getTransactionId());
        System.out.println("Passage ID: " + toll.getPassageId());
        System.out.println("Tag ID: " + toll.getTagId());
        System.out.println("Plaza ID: " + toll.getPlazaId());
        System.out.println("Lane ID: " + toll.getLaneId());

        boolean isSuccess = "SUCCESS".equalsIgnoreCase(toll.getStatus());
        System.out.println("Amount Deducted: " + (isSuccess
                ? model.Money.format(toll.getAmount())
                : model.Money.format(0) + " (Attempted: " + model.Money.format(toll.getAmount()) + ")"));
        System.out.println("Balance After: " + model.Money.format(toll.getBalanceAfter()));
        System.out.println("Status: " + toll.getStatus());
        System.out.println("Message: " + toll.getMessage());
        System.out.println("Date/Time: " + toll.getTimestamp());
    }
}
