package UI;

import model.Money;
import model.Tag;
import model.TollTransaction;
import model.Transaction;
import model.Vehicle;
import service.ReportService;
import service.TagService;
import service.VehicleService;
import service.WalletService;
import util.InputReader;

import java.util.List;
import java.util.Map;

public class ReportMenu {

    private final InputReader input;
    private final ReportService reports;
    private final WalletService wallets;
    private final TagService tags;
    private final VehicleService vehicles;

    public ReportMenu(
            InputReader input,
            ReportService reports,
            WalletService wallets,
            TagService tags,
            VehicleService vehicles) {

        this.input = input;
        this.reports = reports;
        this.wallets = wallets;
        this.tags = tags;
        this.vehicles = vehicles;
    }

    public void run() {

        while (true) {

            System.out.println();
            System.out.println("===== Reports =====");
            System.out.println("1. System summary");
            System.out.println("2. Plaza collections");
            System.out.println("3. Category collections");
            System.out.println("4. Wallet history");
            System.out.println("5. Toll history");
            System.out.println("6. Low-balance wallets");
            System.out.println("0. Back");

            int choice =
                    input.readInt(
                            "Enter your choice: "
                    );

            switch (choice) {

                case 1 ->
                        showSummary();

                case 2 ->
                        showPlazaCollections();

                case 3 ->
                        showCategoryCollections();

                case 4 ->
                        showWalletHistory();

                case 5 ->
                        showTollHistory();

                case 6 ->
                        showLowBalanceWallets();

                case 0 -> {
                    return;
                }

                default ->
                        System.out.println(
                                "Invalid choice. Try again."
                        );
            }
        }
    }

    private void showSummary() {

        Map<String, Long> summary =
                reports.summary();

        System.out.println(
                "\n===== SYSTEM SUMMARY ====="
        );

        System.out.println(
                "Total toll transactions: "
                        + summary.getOrDefault(
                                "Total_Transactions",
                                0L
                        )
        );

        System.out.println(
                "Successful tolls: "
                        + summary.getOrDefault(
                                "Successful_Tolls",
                                0L
                        )
        );

        System.out.println(
                "Failed tolls: "
                        + summary.getOrDefault(
                                "Failed_Tolls",
                                0L
                        )
        );

        System.out.println(
                "Toll collection: "
                        + Money.format(
                                summary.getOrDefault(
                                        "Toll_Collection",
                                        0L
                                )
                        )
        );
    }

    private void showPlazaCollections() {

        Map<String, Long> collections =
                reports.collectionsByPlaza();

        System.out.println(
                "\n===== COLLECTIONS BY PLAZA ====="
        );

        if (collections.isEmpty()) {

            System.out.println(
                    "No successful toll collections yet."
            );

            return;
        }

        for (Map.Entry<String, Long> entry :
                collections.entrySet()) {

            System.out.println(
                    entry.getKey()
                            + " -> "
                            + Money.format(
                                    entry.getValue()
                            )
            );
        }
    }

    private void showCategoryCollections() {

        Map<String, Long> collections =
                reports.collectionsByCategory();

        System.out.println(
                "\n===== COLLECTIONS BY CATEGORY ====="
        );

        if (collections.isEmpty()) {

            System.out.println(
                    "No successful toll collections yet."
            );

            return;
        }

        for (Map.Entry<String, Long> entry :
                collections.entrySet()) {

            System.out.println(
                    entry.getKey()
                            + " -> "
                            + Money.format(
                                    entry.getValue()
                            )
            );
        }
    }

    private void showWalletHistory() {

        String walletId =
                input.readRequiredLine(
                        "Enter Wallet ID: "
                )
                .trim();

        try {

            wallets.find(walletId);

            List<Transaction> history =
                    reports.recentFirst(
                            walletId
                    );

            System.out.println(
                    "\n===== WALLET HISTORY ====="
            );

            if (history.isEmpty()) {

                System.out.println(
                        "No transactions found for this wallet."
                );

                return;
            }

            for (Transaction transaction :
                    history) {

                printTransaction(
                        transaction
                );
            }

        } catch (Exception ex) {

            System.out.println(
                    "Error: "
                            + ex.getMessage()
            );
        }
    }

    /**
     * Working toll-history filter.
     *
     * Leave any field blank to include all values.
     */
    private void showTollHistory() {

        System.out.println(
                "\n===== TOLL HISTORY FILTER ====="
        );

        System.out.println(
                "Leave a field blank for all."
        );

        System.out.print(
                "Plaza ID: "
        );

        String plazaId =
                input.readLine()
                        .trim()
                        .toUpperCase();

        System.out.print(
                "Vehicle category (CAR/TRUCK/BUS): "
        );

        String category =
                input.readLine()
                        .trim()
                        .toUpperCase();

        System.out.print(
                "Status (SUCCESS/FAILED): "
        );

        String status =
                input.readLine()
                        .trim()
                        .toUpperCase();

        if (!category.isEmpty()
                && !category.equals("CAR")
                && !category.equals("TRUCK")
                && !category.equals("BUS")) {

            System.out.println(
                    "Invalid category. "
                            + "Use CAR, TRUCK, BUS or blank."
            );

            return;
        }

        if (!status.isEmpty()
                && !status.equals("SUCCESS")
                && !status.equals("FAILED")) {

            System.out.println(
                    "Invalid status. "
                            + "Use SUCCESS, FAILED or blank."
            );

            return;
        }

        List<TollTransaction> history =
                reports.tollHistory(
                        plazaId,
                        category,
                        status
                );

        System.out.println(
                "\n===== TOLL HISTORY ====="
        );

        if (history.isEmpty()) {

            System.out.println(
                    "No toll transactions matched the filters."
            );

            return;
        }

        for (TollTransaction toll :
                history) {

            printTollTransaction(
                    toll
            );
        }
    }

    private void showLowBalanceWallets() {

        String threshold =
                input.readRequiredLine(
                        "Enter balance threshold in Rs: "
                );

        try {

            long thresholdPaise =
                    Money.parse(
                            threshold
                    );

            List<model.Wallet> lowBalance =
                    wallets.lowBalance(
                            thresholdPaise
                    );

            System.out.println(
                    "\n===== LOW-BALANCE WALLETS ====="
            );

            if (lowBalance.isEmpty()) {

                System.out.println(
                        "No wallets below this threshold."
                );

                return;
            }

            for (model.Wallet wallet :
                    lowBalance) {

                System.out.println(
                        "----------------------------------"
                );

                System.out.println(
                        "Wallet ID: "
                                + wallet.getWalletId()
                );

                System.out.println(
                        "Owner ID: "
                                + wallet.getOwnerId()
                );

                System.out.println(
                        "Balance: "
                                + Money.format(
                                        wallet.getBalance()
                                )
                );
            }

        } catch (Exception ex) {

            System.out.println(
                    "Error: "
                            + ex.getMessage()
            );
        }
    }

    private void printTransaction(
            Transaction transaction) {

        System.out.println(
                "----------------------------------"
        );

        System.out.println(
                "Transaction ID: "
                        + transaction.getTransactionId()
        );

        System.out.println(
                "Amount: "
                        + Money.format(
                                transaction.getAmount()
                        )
        );

        System.out.println(
                "Balance After: "
                        + Money.format(
                                transaction.getBalanceAfter()
                        )
        );

        System.out.println(
                "Status: "
                        + transaction.getStatus()
        );

        if (transaction instanceof TollTransaction) {

            TollTransaction toll =
                    (TollTransaction)
                            transaction;

            Tag tag =
                    tags.find(
                            toll.getTagId()
                    );

            if (tag != null) {

                Vehicle vehicle =
                        vehicles.findVehicleByRegistration(
                                tag.getRegistrationNumber()
                        );

                if (vehicle != null) {

                    System.out.println(
                            "Vehicle Registration: "
                                    + vehicle
                                            .getRegistrationNumber()
                    );

                    System.out.println(
                            "Vehicle Category: "
                                    + vehicle
                                            .getCategory()
                    );
                }
            }

            System.out.println(
                    "Passage ID: "
                            + toll.getPassageId()
            );

            System.out.println(
                    "Plaza ID: "
                            + toll.getPlazaId()
            );

            System.out.println(
                    "Lane ID: "
                            + toll.getLaneId()
            );

            System.out.println(
                    "Amount Deducted: "
                            + Money.format(
                                    toll.getAmount()
                            )
            );

            System.out.println(
                    "Balance Left: "
                            + Money.format(
                                    toll.getBalanceAfter()
                            )
            );

            System.out.println(
                    "Message: "
                            + toll.getMessage()
            );

        } else {

            System.out.println(
                    "Transaction Type: WALLET RECHARGE"
            );
        }

        System.out.println(
                "Date/Time: "
                        + transaction.getTimestamp()
        );
    }

    private void printTollTransaction(
            TollTransaction toll) {

        Tag tag =
                tags.find(
                        toll.getTagId()
                );

        Vehicle vehicle = null;

        if (tag != null) {

            vehicle =
                    vehicles.findVehicleByRegistration(
                            tag.getRegistrationNumber()
                    );
        }

        System.out.println(
                "----------------------------------"
        );

        System.out.println(
                "Transaction ID: "
                        + toll.getTransactionId()
        );

        System.out.println(
                "Passage ID: "
                        + toll.getPassageId()
        );

        if (vehicle != null) {

            System.out.println(
                    "Vehicle Registration: "
                            + vehicle
                                    .getRegistrationNumber()
            );

            System.out.println(
                    "Vehicle Category: "
                            + vehicle
                                    .getCategory()
            );
        }

        System.out.println(
                "Tag ID: "
                        + toll.getTagId()
        );

        System.out.println(
                "Plaza ID: "
                        + toll.getPlazaId()
        );

        System.out.println(
                "Lane ID: "
                        + toll.getLaneId()
        );

        System.out.println(
                "Amount Deducted: "
                        + Money.format(
                                toll.getAmount()
                        )
        );

        System.out.println(
                "Balance After: "
                        + Money.format(
                                toll.getBalanceAfter()
                        )
        );

        System.out.println(
                "Status: "
                        + toll.getStatus()
        );

        System.out.println(
                "Message: "
                        + toll.getMessage()
        );

        System.out.println(
                "Date/Time: "
                        + toll.getTimestamp()
        );
    }
}