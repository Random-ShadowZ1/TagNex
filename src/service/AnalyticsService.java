package service;

import dao.ReportDAO;
import database.DBConnection;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import model.TollTransaction;

public class AnalyticsService {

    private final ReportDAO reportDAO = new ReportDAO();

    public List<TollTransaction> fetchAllTolls() {
        try (Connection connection = DBConnection.getConnection()) {
            return reportDAO.findAllTolls(connection);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not load toll data for analytics.", e);
        }
    }

    public Map<String, String[]> fetchTagVehicleMap() {
        try (Connection connection = DBConnection.getConnection()) {
            return reportDAO.getTagVehicleMap(connection);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not load tag vehicle details.", e);
        }
    }

    // 5.6.1 Top 3 Highest Earning Plazas
    public List<Map.Entry<String, Long>> top3Plazas(List<TollTransaction> tolls) {
        return tolls.stream()
                .filter(t -> "SUCCESS".equalsIgnoreCase(t.getStatus()))
                .collect(Collectors.groupingBy(
                        TollTransaction::getPlazaId,
                        Collectors.summingLong(TollTransaction::getAmount)))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(3)
                .collect(Collectors.toList());
    }

    // 5.6.2 Most Frequent Vehicle
    public Map.Entry<String, Long> mostFrequentVehicle(
            List<TollTransaction> tolls, Map<String, String[]> tagVehicles) {
        return tolls.stream()
                .filter(t -> tagVehicles.containsKey(t.getTagId()))
                .collect(Collectors.groupingBy(
                        t -> tagVehicles.get(t.getTagId())[0],
                        Collectors.counting()))
                .entrySet().stream()
                .max(Comparator.comparingLong(Map.Entry::getValue))
                .orElse(null);
    }

    // 5.6.3 Average Toll Collection (in paise, successful tolls only)
    public double averageTollCollection(List<TollTransaction> tolls) {
        return tolls.stream()
                .filter(t -> "SUCCESS".equalsIgnoreCase(t.getStatus()))
                .mapToLong(TollTransaction::getAmount)
                .average()
                .orElse(0.0);
    }

    // 5.6.4 Highest Toll Transaction (successful tolls only)
    public TollTransaction highestTollTransaction(List<TollTransaction> tolls) {
        return tolls.stream()
                .filter(t -> "SUCCESS".equalsIgnoreCase(t.getStatus()))
                .max(Comparator.comparingLong(TollTransaction::getAmount))
                .orElse(null);
    }

    // 5.6.5 Success & Failure Percentage: [successPct, failurePct]
    public double[] successAndFailurePercentage(List<TollTransaction> tolls) {
        long total = tolls.size();
        if (total == 0) {
            return new double[]{0.0, 0.0};
        }
        long successCount = tolls.stream()
                .filter(t -> "SUCCESS".equalsIgnoreCase(t.getStatus()))
                .count();
        long failedCount = tolls.stream()
                .filter(t -> "FAILED".equalsIgnoreCase(t.getStatus()))
                .count();
        return new double[]{
                (successCount * 100.0) / total,
                (failedCount * 100.0) / total
        };
    }

    // 5.6.6 Most Used Vehicle Category
    public Map.Entry<String, Long> mostUsedVehicleCategory(
            List<TollTransaction> tolls, Map<String, String[]> tagVehicles) {
        return tolls.stream()
                .filter(t -> tagVehicles.containsKey(t.getTagId()))
                .collect(Collectors.groupingBy(
                        t -> tagVehicles.get(t.getTagId())[1],
                        Collectors.counting()))
                .entrySet().stream()
                .max(Comparator.comparingLong(Map.Entry::getValue))
                .orElse(null);
    }
}
