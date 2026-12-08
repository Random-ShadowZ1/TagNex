
package service;

import dao.TransactionDAO;
import database.DBConnection;
import model.RecordNotFoundException;
import model.Tag;
import model.TollPlaza;
import model.TollTransaction;
import model.Transaction;
import model.TransactionStatus;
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
    private final PlazaService plazas;

    public ReportService(InMemoryStore store, VehicleService vehicles,
                         TagService tagService, PlazaService plazas) {
        this.vehicles = vehicles;
        this.tagService = tagService;
        this.plazas = plazas;
    }

    public Map<String, Long> collectionsByPlaza() {
        Map<String, Long> result = new TreeMap<>();

        for (TollTransaction toll : findAllTolls()) {
            if ("SUCCESS".equals(toll.getStatus())) {
                String plazaId = displayPlazaId(toll.getPlazaId());
                result.put(plazaId,
                        result.getOrDefault(plazaId, 0L) + toll.getAmount());
            }
        }

        return result;
    }

    public List<Transaction> recentFirst(String walletId) {
        try (Connection connection = DBConnection.getConnection()) {
            List<Transaction> result = new ArrayList<>();

            for (Transaction transaction :
                    transactions.findByWalletId(connection, walletId)) {

                result.add(transaction instanceof TollTransaction
                        ? withDisplayPlazaId((TollTransaction) transaction)
                        : transaction);
            }

            return result;

        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Could not retrieve wallet history. Check MySQL.", e);
        }
    }

    public List<TollTransaction> tollHistory(
            String plazaId, String category, String status) {

        List<TollTransaction> result = new ArrayList<>();

        String normalizedPlaza = normalize(plazaId);
        String normalizedCategory = normalize(category);
        String normalizedStatus = normalize(status);

        List<TollTransaction> tolls = normalizedPlaza.isEmpty()
                ? findAllTolls()
                : findTollsByPlazaId(resolvePlazaDatabaseId(normalizedPlaza));

        for (TollTransaction toll : tolls) {

            boolean statusMatches = normalizedStatus.isEmpty()
                    || toll.getStatus().equalsIgnoreCase(normalizedStatus);

            boolean categoryMatches = normalizedCategory.isEmpty()
                    || getVehicleCategory(toll).equalsIgnoreCase(normalizedCategory);

            if (categoryMatches && statusMatches) {
                result.add(withDisplayPlazaId(toll));
            }
        }

        return result;
    }

    // Search toll transaction by Transaction ID
    public TollTransaction findTollByTransactionId(String transactionId) {
        try (Connection connection = DBConnection.getConnection()) {

            TollTransaction toll = transactions.findTollByTransactionId(
                    connection, transactionId);

            return toll == null ? null : withDisplayPlazaId(toll);

        } catch (SQLException e) {
            throw new IllegalStateException("Could not search transaction.", e);
        }
    }

    // Search toll transaction by Passage ID
    public TollTransaction findTollByPassageId(String passageId) {
        try (Connection connection = DBConnection.getConnection()) {

            TollTransaction toll = transactions.findTollByPassageId(
                    connection, passageId);

            return toll == null ? null : withDisplayPlazaId(toll);

        } catch (SQLException e) {
            throw new IllegalStateException("Could not search passage.", e);
        }
    }

    public Map<String, Long> collectionsByCategory() {
        Map<String, Long> result = new TreeMap<>();

        for (TollTransaction toll : findAllTolls()) {
            if (!"SUCCESS".equals(toll.getStatus())) {
                continue;
            }

            String category = getVehicleCategory(toll);

            if (!category.isEmpty()) {
                result.put(category,
                        result.getOrDefault(category, 0L) + toll.getAmount());
            }
        }

        return result;
    }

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
            throw new IllegalStateException(
                    "Could not retrieve toll reports. Check MySQL.", e);
        }
    }

    private List<TollTransaction> findTollsByPlazaId(long plazaDatabaseId) {
        if (plazaDatabaseId <= 0) {
            return new ArrayList<>();
        }

        try (Connection connection = DBConnection.getConnection()) {
            return transactions.findTollsByPlazaId(
                    connection, plazaDatabaseId);

        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Could not retrieve toll reports. Check MySQL.", e);
        }
    }

    private long resolvePlazaDatabaseId(String plazaId) {
        for (TollPlaza plaza : plazas.list()) {
            if (plaza.getPlazaId().equalsIgnoreCase(plazaId)) {
                return plazas.databaseId(plaza.getPlazaId());
            }
        }

        try {
            return Long.parseLong(plazaId);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private String displayPlazaId(String plazaDatabaseId) {
        if (plazaDatabaseId == null) {
            return null;
        }

        try {
            long databaseId = Long.parseLong(plazaDatabaseId);

            for (TollPlaza plaza : plazas.list()) {
                if (plazas.databaseId(plaza.getPlazaId()) == databaseId) {
                    return plaza.getPlazaId();
                }
            }

        } catch (NumberFormatException ignored) {
            // Keep original ID.
        }

        return plazaDatabaseId;
    }

    private TollTransaction withDisplayPlazaId(TollTransaction toll) {
        String displayId = displayPlazaId(toll.getPlazaId());

        if (displayId == null || displayId.equals(toll.getPlazaId())) {
            return toll;
        }

        return new TollTransaction(
                toll.getTransactionId(),
                toll.getWalletId(),
                toll.getAmount(),
                toll.getBalanceAfter(),
                TransactionStatus.valueOf(toll.getStatus()),
                toll.getPassageId(),
                toll.getTagId(),
                displayId,
                toll.getLaneId(),
                toll.getMessage(),
                toll.getTimestamp());
    }

    private String getVehicleCategory(TollTransaction toll) {
        try {
            Tag tag = tagService.find(toll.getTagId());

            Vehicle vehicle = vehicles.findVehicleByRegistration(
                    tag.getRegistrationNumber());

            return vehicle == null ? "" : vehicle.getCategory();

        } catch (RecordNotFoundException e) {
            return "";
        }
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
