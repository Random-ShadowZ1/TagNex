package UI;

import model.Tag;
import model.TollLane;
import model.TollPlaza;
import model.TollRate;
import model.TollReceipt;
import model.TollRequest;
import model.TollTransaction;
import model.Vehicle;
import service.PaymentProcessor;
import service.PlazaService;
import service.TagService;
import service.TollRateService;
import service.VehicleService;
import util.IdGenerator;
import util.InputReader;
import thread.TollSimulation;

public class TollMenu {

    private final InputReader input;
    private final PaymentProcessor payments;
    private final PlazaService plazas;
    private final TollRateService rates;
    private final TagService tags;
    private final VehicleService vehicles;
    private final TollSimulation simulation;

    public TollMenu(
            InputReader input,
            PaymentProcessor payments,
            PlazaService plazas,
            TollRateService rates,
            TagService tags,
            VehicleService vehicles) {

        this.input = input;
        this.payments = payments;
        this.plazas = plazas;
        this.rates = rates;
        this.tags = tags;
        this.vehicles = vehicles;
        this.simulation = new TollSimulation(payments);
    }

    public void run() throws InterruptedException {

        while (true) {

            System.out.println("\n========== TOLL PROCESSING ==========");
            System.out.println("1. Make Toll Payment");
            System.out.println("2. View all configuration");
            System.out.println("3. Plaza detail");
            System.out.println("4. Concurrent distinct passages");
            System.out.println("5. Concurrent duplicate passage");
            System.out.println("0. Back");

            int choice = input.readInt("Enter choice: ");

            try {
                switch (choice) {

                    case 1 -> makeTollPayment();

                    case 2 -> viewConfiguration();

                    case 3 -> plazaDetail();

                    case 4 -> runDistinctSimulation();

                    case 5 -> runDuplicateSimulation();

                    case 0 -> {
                        return;
                    }

                    default ->
                            System.out.println(
                                    "Invalid choice. Try again."
                            );
                }

            } catch (RuntimeException e) {

                System.out.println(
                        "Error: " + e.getMessage()
                );
            }
        }
    }

    /**
     * User-facing toll payment flow.
     *
     * The user enters:
     *      vehicle category
     *      vehicle registration number
     *      plaza
     *
     * The system generates:
     *      passage ID
     *      correct lane
     *
     * The system then calculates and deducts the toll.
     */
    private void makeTollPayment() {

        String category =
                input.readRequiredLine(
                        "Enter vehicle category (CAR/TRUCK/BUS): "
                )
                .trim()
                .toUpperCase();

        if (!category.equals("CAR")
                && !category.equals("TRUCK")
                && !category.equals("BUS")) {

            throw new IllegalArgumentException(
                    "Category must be CAR, TRUCK, or BUS"
            );
        }

        String registration =
                input.readRequiredLine(
                        "Enter vehicle registered number: "
                )
                .trim()
                .toUpperCase();

        Vehicle vehicle =
                vehicles.findVehicleByRegistration(
                        registration
                );

        if (vehicle == null) {

            throw new IllegalArgumentException(
                    "Vehicle not registered. Register the vehicle first."
            );
        }

        if (!vehicle.getCategory().equals(category)) {

            throw new IllegalArgumentException(
                    "Vehicle category does not match its registered category ("
                            + vehicle.getCategory()
                            + ")"
            );
        }

        Tag tag =
                tags.byVehicle(
                        vehicle.getRegistrationNumber()
                );

        if (tag == null) {

            throw new IllegalArgumentException(
                    "No FASTag is registered for this vehicle."
            );
        }

        String plazaId =
                choosePlaza();

        TollLane lane =
                plazas.findLaneForCategory(
                        plazaId,
                        category
                );

        if (lane == null) {

            throw new IllegalArgumentException(
                    "No lane configured for category "
                            + category
            );
        }

        /*
         * Passage ID is generated only when the vehicle
         * actually starts the toll-payment flow.
         */
        String passageId =
                IdGenerator.nextPassageId();

        long tollAmount =
                rates.calculate(
                        plazaId,
                        vehicle
                );

        System.out.println(
                "\n========== PASSAGE CREATED =========="
        );

        System.out.println(
                "Passage ID: " + passageId
        );

        System.out.println(
                "Vehicle: "
                        + vehicle.getRegistrationNumber()
        );

        System.out.println(
                "Category: "
                        + vehicle.getCategory()
        );

        System.out.println(
                "FASTag: "
                        + tag.getTagId()
        );

        System.out.println(
                "Plaza: "
                        + plazaId
        );

        System.out.println(
                "Lane: "
                        + lane.getLaneId()
                        + " ("
                        + lane.getCategory()
                        + ")"
        );

        System.out.println(
                "Toll: "
                        + model.Money.format(
                                tollAmount
                        )
        );

        TollRequest request =
                new TollRequest(
                        passageId,
                        tag.getTagId(),
                        plazaId,
                        lane.getLaneId()
                );

        /*
         * TollPaymentService performs the actual debit.
         */
        TollReceipt receipt =
                payments.process(request);

        TollTransaction transaction =
                receipt.getTransaction();

        System.out.println(
                "\n========== TOLL PAYMENT RESULT =========="
        );

        System.out.println(
                "Passage ID: "
                        + transaction.getPassageId()
        );

        System.out.println(
                "Vehicle: "
                        + vehicle.getRegistrationNumber()
        );

        System.out.println(
                "Category: "
                        + vehicle.getCategory()
        );

        System.out.println(
                "Amount deducted: "
                        + model.Money.format(
                                transaction.getAmount()
                        )
        );

        System.out.println(
                "Balance after: "
                        + model.Money.format(
                                transaction.getBalanceAfter()
                        )
        );

        /*
         * A replay is NOT a second successful payment.
         */
        if (receipt.isReplay()) {

            System.out.println(
                    "Status: NOT PROCESSED (DUPLICATE)"
            );

            System.out.println(
                    "Message: Duplicate passage detected - no new debit."
            );

        } else {

            System.out.println(
                    "Status: "
                            + transaction.getStatus()
            );

            System.out.println(
                    "Message: "
                            + transaction.getMessage()
            );
        }

        System.out.println(
                "Date/Time: "
                        + transaction.getTimestamp()
        );

        if (receipt.isReplay()) {

            System.out.println(
                    "Payment was not processed again. "
                            + "Existing passage was returned."
            );

        } else if (
                "SUCCESS".equals(
                        transaction.getStatus()
                )) {

            System.out.println(
                    "Payment successful. Simulated gate opened."
            );

        } else {

            System.out.println(
                    "Payment failed. Gate remains closed."
            );
        }
    }

    private String choosePlaza() {

        if (plazas.list().isEmpty()) {

            throw new IllegalArgumentException(
                    "No toll plaza is configured."
            );
        }

        System.out.println(
                "\nAvailable toll plazas:"
        );

        for (TollPlaza plaza :
                plazas.list()) {

            System.out.println(
                    plaza.getPlazaId()
                            + " - "
                            + plaza.getName()
            );
        }

        return input
                .readRequiredLine(
                        "Enter plaza ID: "
                )
                .trim()
                .toUpperCase();
    }

    private void runDistinctSimulation()
            throws InterruptedException {

        int count =
                input.readInt(
                        "Enter number of vehicles: "
                );

        if (count <= 0) {

            System.out.println(
                    "Number of vehicles must be positive."
            );

            return;
        }

        TollRequest[] requests =
                new TollRequest[count];

        for (int i = 0;
             i < count;
             i++) {

            System.out.println(
                    "\nEnter details for vehicle "
                            + (i + 1)
            );

            requests[i] =
                    buildGeneratedRequest();
        }

        simulation.runDistinctPassages(
                requests
        );
    }

    private void runDuplicateSimulation()
            throws InterruptedException {

        System.out.println(
                "\nEnter details for one vehicle."
        );

        TollRequest request =
                buildGeneratedRequest();

        int threadCount =
                input.readInt(
                        "Enter number of threads: "
                );

        if (threadCount <= 1) {

            System.out.println(
                    "Enter at least 2 threads."
            );

            return;
        }

        simulation.runDuplicatePassage(
                request,
                threadCount
        );
    }

    private TollRequest buildGeneratedRequest() {

        String category =
                input.readRequiredLine(
                        "Enter vehicle category (CAR/TRUCK/BUS): "
                )
                .trim()
                .toUpperCase();

        if (!category.equals("CAR")
                && !category.equals("TRUCK")
                && !category.equals("BUS")) {

            throw new IllegalArgumentException(
                    "Category must be CAR, TRUCK, or BUS"
            );
        }

        String registration =
                input.readRequiredLine(
                        "Enter vehicle registered number: "
                )
                .trim()
                .toUpperCase();

        Vehicle vehicle =
                vehicles.findVehicleByRegistration(
                        registration
                );

        if (vehicle == null) {

            throw new IllegalArgumentException(
                    "Vehicle not registered."
            );
        }

        if (!vehicle.getCategory().equals(category)) {

            throw new IllegalArgumentException(
                    "Vehicle category does not match "
                            + "its registered category."
            );
        }

        Tag tag =
                tags.byVehicle(
                        registration
                );

        if (tag == null) {

            throw new IllegalArgumentException(
                    "No FASTag is registered for this vehicle."
            );
        }

        String plazaId =
                choosePlaza();

        TollLane lane =
                plazas.findLaneForCategory(
                        plazaId,
                        category
                );

        if (lane == null) {

            throw new IllegalArgumentException(
                    "No lane configured for category "
                            + category
            );
        }

        return new TollRequest(
                IdGenerator.nextPassageId(),
                tag.getTagId(),
                plazaId,
                lane.getLaneId()
        );
    }

    private void viewConfiguration() {

        System.out.println(
                "\n========== PLAZAS =========="
        );

        for (TollPlaza plaza :
                plazas.list()) {

            System.out.println(plaza);
        }

        System.out.println(
                "\n========== LANES =========="
        );

        for (TollLane lane :
                plazas.lanes()) {

            System.out.println(
                    lane.getLaneId()
                            + " - Plaza "
                            + lane.getPlazaId()
                            + " - Category "
                            + lane.getCategory()
            );
        }

        System.out.println(
                "\n========== TOLL RATES =========="
        );

        for (TollRate rate :
                rates.list()) {

            System.out.println(rate);
        }
    }

    private void plazaDetail() {

        String plazaId =
                input.readRequiredLine(
                        "Enter plaza ID: "
                )
                .trim()
                .toUpperCase();

        TollPlaza plaza =
                plazas.find(plazaId);

        if (plaza == null) {

            System.out.println(
                    "Plaza not found."
            );

            return;
        }

        System.out.println(
                "\n========== PLAZA DETAILS =========="
        );

        System.out.println(plaza);

        System.out.println("\nLanes:");

        for (TollLane lane :
                plazas.lanesAt(plazaId)) {

            long amount =
                    rates.getRateAmount(
                            plazaId,
                            lane.getCategory()
                    );

            System.out.println(
                    lane.getLaneId()
                            + " - "
                            + lane.getCategory()
                            + " - Toll "
                            + model.Money.format(
                                    amount
                            )
            );
        }

        System.out.println(
                "\nConfigured rates:"
        );

        for (TollRate rate :
                rates.list()) {

            if (rate.getPlazaId()
                    .equalsIgnoreCase(
                            plazaId
                    )) {

                System.out.println(rate);
            }
        }
    }
}