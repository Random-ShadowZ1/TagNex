package service;

import dao.TransactionDAO;
import database.DBConnection;
import model.RecordNotFoundException;
import model.Tag;
import model.TollTransaction;
import model.Transaction;
import model.Vehicle;
import storage.InMemoryStore;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class ReportService {

    private final TransactionDAO transactions = new TransactionDAO();
    private final VehicleService vehicles;
    private final TagService tagService;

    public ReportService(InMemoryStore store, VehicleService vehicles, TagService tagService) {
        this.vehicles = vehicles;
        this.tagService = tagService;
    }

    public Map<String, Long> collectionsByPlaza() {
        Map<String, Long> result = new TreeMap<>();
        for (TollTransaction toll : findAllTolls()) {
            if ("SUCCESS".equals(toll.getStatus())) {
                String plazaId = toll.getPlazaId();
                result.put(plazaId, result.getOrDefault(plazaId, 0L) + toll.getAmount());
            }
        }
        return result;
    }

    public List<Transaction> recentFirst(String walletId) {
        try (Connection connection = DBConnection.getConnection()) {
            return transactions.findByWalletId(connection, walletId);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not retrieve wallet history. Check MySQL.", e);
        }
    }

    /** Filter toll history by plaza, category, and status. Blank values mean all. */
    public List<TollTransaction> tollHistory(String plazaId, String category, String status) {
        List<TollTransaction> result = new ArrayList<>();
        String normalizedPlaza = normalize(plazaId);
        String normalizedCategory = normalize(category);
        String normalizedStatus = normalize(status);

        for (TollTransaction toll : findAllTolls()) {
            boolean plazaMatches = normalizedPlaza.isEmpty()
                    || toll.getPlazaId().equalsIgnoreCase(normalizedPlaza);
            boolean statusMatches = normalizedStatus.isEmpty()
                    || toll.getStatus().equalsIgnoreCase(normalizedStatus);
            boolean categoryMatches = normalizedCategory.isEmpty()
                    || getVehicleCategory(toll).equalsIgnoreCase(normalizedCategory);
            if (plazaMatches && categoryMatches && statusMatches) {
                result.add(toll);
            }
        }
        return result;
    }

    public Map<String, Long> collectionsByCategory() {
        Map<String, Long> result = new TreeMap<>();
        for (TollTransaction toll : findAllTolls()) {
            if (!"SUCCESS".equals(toll.getStatus())) {
                continue;
            }
            String category = getVehicleCategory(toll);
            if (!category.isEmpty()) {
                result.put(category, result.getOrDefault(category, 0L) + toll.getAmount());
            }
        }
        return result;
    }

    /** System summary counts only toll transactions. */
    public Map<String, Long> summary() {
        Map<String, Long> result = new TreeMap<>();
        long totalTollTransactions = 0;
        long successfulTolls = 0;
        long failedTolls = 0;
        long tollCollection = 0;

        for (TollTransaction toll : findAllTolls()) {
            totalTollTransactions++;
            if ("SUCCESS".equals(toll.getStatus())) {
                successfulTolls++;
                tollCollection += toll.getAmount();
            } else if ("FAILED".equals(toll.getStatus())) {
                failedTolls++;
            }
        }
        result.put("Total_Transactions", totalTollTransactions);
        result.put("Successful_Tolls", successfulTolls);
        result.put("Failed_Tolls", failedTolls);
        result.put("Toll_Collection", tollCollection);
        return result;
    }

    private List<TollTransaction> findAllTolls() {
        try (Connection connection = DBConnection.getConnection()) {
            return transactions.findAllTolls(connection);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not retrieve toll reports. Check MySQL.", e);
        }
    }

    private String getVehicleCategory(TollTransaction toll) {
        try {
            Tag tag = tagService.find(toll.getTagId());
            Vehicle vehicle = vehicles.findVehicleByRegistration(tag.getRegistrationNumber());
            return vehicle == null ? "" : vehicle.getCategory();
        } catch (RecordNotFoundException e) {
            return "";
        }
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
