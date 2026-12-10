package UI;

import java.util.List;
import java.util.Map;
import model.Money;
import model.TollTransaction;
import service.AnalyticsService;
import util.InputReader;

public class AnalyticsMenu {

    private final InputReader input;
    private final AnalyticsService analytics;

    public AnalyticsMenu(InputReader input, AnalyticsService analytics) {
        this.input = input;
        this.analytics = analytics;
    }

    public void run() {
        // Fetch tolls once per menu session/refresh and reuse the list.
        List<TollTransaction> tolls = analytics.fetchAllTolls();
        Map<String, String[]> tagVehicles = analytics.fetchTagVehicleMap();

        while (true) {
            System.out.println("\n===== Advanced Analytics =====");
            System.out.println("1. Top 3 Highest Earning Plazas");
            System.out.println("2. Most Frequent Vehicle");
            System.out.println("3. Average Toll Collection");
            System.out.println("4. Highest Toll Transaction");
            System.out.println("5. Success & Failure Percentage");
            System.out.println("6. Most Used Vehicle Category");
            System.out.println("7. Refresh Data");
            System.out.println("0. Back");

            int choice = input.readInt("Enter your choice: ");

            switch (choice) {
                case 1 -> showTop3Plazas(tolls);
                case 2 -> showMostFrequentVehicle(tolls, tagVehicles);
                case 3 -> showAverageToll(tolls);
                case 4 -> showHighestToll(tolls);
                case 5 -> showSuccessFailurePct(tolls);
                case 6 -> showMostUsedCategory(tolls, tagVehicles);
                case 7 -> {
                    tolls = analytics.fetchAllTolls();
                    tagVehicles = analytics.fetchTagVehicleMap();
                    System.out.println("Analytics data refreshed.");
                }
                case 0 -> { return; }
                default -> System.out.println("Invalid choice. Try again.");
            }
        }
    }

    private void showTop3Plazas(List<TollTransaction> tolls) {
        System.out.println("\n===== TOP 3 HIGHEST EARNING PLAZAS =====");
        List<Map.Entry<String, Long>> top3 = analytics.top3Plazas(tolls);
        if (top3.isEmpty()) {
            System.out.println("No successful toll transactions yet.");
            return;
        }
        int rank = 1;
        for (Map.Entry<String, Long> entry : top3) {
            System.out.println(rank++ + ". " + entry.getKey() + " -> " + Money.format(entry.getValue()));
        }
    }

    private void showMostFrequentVehicle(List<TollTransaction> tolls, Map<String, String[]> tagVehicles) {
        System.out.println("\n===== MOST FREQUENT VEHICLE =====");
        Map.Entry<String, Long> top = analytics.mostFrequentVehicle(tolls, tagVehicles);
        if (top == null) {
            System.out.println("No toll transactions yet.");
            return;
        }
        System.out.println(top.getKey() + " (" + top.getValue() + " passages)");
    }

    private void showAverageToll(List<TollTransaction> tolls) {
        System.out.println("\n===== AVERAGE TOLL COLLECTION =====");
        double avgPaise = analytics.averageTollCollection(tolls);
        System.out.println("Average collection: " + Money.format(Math.round(avgPaise)));
    }

    private void showHighestToll(List<TollTransaction> tolls) {
        System.out.println("\n===== HIGHEST TOLL TRANSACTION =====");
        TollTransaction highest = analytics.highestTollTransaction(tolls);
        if (highest == null) {
            System.out.println("No successful toll transactions yet.");
            return;
        }
        System.out.println("Transaction ID: " + highest.getTransactionId());
        System.out.println("Plaza ID: " + highest.getPlazaId());
        System.out.println("Tag ID: " + highest.getTagId());
        System.out.println("Amount: " + Money.format(highest.getAmount()));
        System.out.println("Date/Time: " + highest.getTimestamp());
    }

    private void showSuccessFailurePct(List<TollTransaction> tolls) {
        System.out.println("\n===== SUCCESS & FAILURE PERCENTAGE =====");
        if (tolls.isEmpty()) {
            System.out.println("No toll transactions yet.");
            return;
        }
        double[] pct = analytics.successAndFailurePercentage(tolls);
        System.out.printf("Success: %.2f%%%n", pct[0]);
        System.out.printf("Failure: %.2f%%%n", pct[1]);
    }

    private void showMostUsedCategory(List<TollTransaction> tolls, Map<String, String[]> tagVehicles) {
        System.out.println("\n===== MOST USED VEHICLE CATEGORY =====");
        Map.Entry<String, Long> top = analytics.mostUsedVehicleCategory(tolls, tagVehicles);
        if (top == null) {
            System.out.println("No toll transactions yet.");
            return;
        }
        System.out.println(top.getKey() + " (" + top.getValue() + " passages)");
    }
}
