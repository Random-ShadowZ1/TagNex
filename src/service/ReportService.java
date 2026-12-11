package service;

import dao.PlazaDAO;
import dao.ReportDAO;
import dao.TransactionDAO;
import database.DBConnection;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import model.TollTransaction;
import model.Transaction;
import model.TransactionStatus;
import storage.InMemoryStore;

public class ReportService {

    private final ReportDAO reportDAO = new ReportDAO();
    private final TransactionDAO transactions = new TransactionDAO();

    public ReportService() {
    }

    public ReportService(InMemoryStore store, VehicleService vehicles,
                         TagService tagService, PlazaService plazas) {
    }

    // 5.1 System Summary (excludes RECHARGE rows and failed toll amounts)
    public Map<String, Long> summary() {
        try (Connection connection = DBConnection.getConnection()) {
            return reportDAO.getSystemSummary(connection);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not load system summary. Check MySQL.", e);
        }
    }

    // 5.2 Plaza-wise Collection
    public Map<String, Long> collectionsByPlaza() {
        try (Connection connection = DBConnection.getConnection()) {
            return reportDAO.getCollectionsByPlaza(connection);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not load plaza collections. Check MySQL.", e);
        }
    }

    // 5.3 Category-wise Collection
    public Map<String, Long> collectionsByCategory() {
        try (Connection connection = DBConnection.getConnection()) {
            return reportDAO.getCollectionsByCategory(connection);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not load category collections. Check MySQL.", e);
        }
    }

    // 5.4 Wallet Transaction History (newest first)
    public List<Transaction> recentFirst(String walletId) {
        try (Connection connection = DBConnection.getConnection()) {
            return reportDAO.findWalletHistory(connection, walletId);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not retrieve wallet history. Check MySQL.", e);
        }
    }

    // 5.5 Toll Transaction History
    public List<TollTransaction> tollHistory(String plazaId, String category, String status) {
        try (Connection connection = DBConnection.getConnection()) {
            return reportDAO.findTollHistory(connection, plazaId, category, status);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not retrieve toll history. Check MySQL.", e);
        }
    }

    // 5.7 Date-wise Reports (inclusive start, exclusive next-day boundary)
    public List<TollTransaction> tollsByDateRange(LocalDate startDate, LocalDate endDate) {
        try (Connection connection = DBConnection.getConnection()) {
            return reportDAO.findTollsByDateRange(connection, startDate, endDate);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not retrieve date-wise report. Check MySQL.", e);
        }
    }

    public long collectionForRange(List<TollTransaction> tolls) {
        return tolls.stream()
                .filter(t -> "SUCCESS".equalsIgnoreCase(t.getStatus()))
                .mapToLong(TollTransaction::getAmount)
                .sum();
    }

    public TollTransaction findTollByTransactionId(String transactionId) {
        try (Connection connection = DBConnection.getConnection()) {
            TollTransaction toll = transactions.findTollByTransactionId(connection, transactionId);
            return toll == null ? null : withDisplayPlazaId(toll);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not search transaction.", e);
        }
    }

    public TollTransaction findTollByPassageId(String passageId) {
        try (Connection connection = DBConnection.getConnection()) {
            TollTransaction toll = transactions.findTollByPassageId(connection, passageId);
            return toll == null ? null : withDisplayPlazaId(toll);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not search passage.", e);
        }
    }

    private TollTransaction withDisplayPlazaId(TollTransaction toll) {
        String plazaId = toll.getPlazaId();
        if (plazaId != null && plazaId.matches("[1-9][0-9]*")) {
            plazaId = PlazaDAO.displayId(Long.parseLong(plazaId));
        }
        if (plazaId == null || plazaId.equals(toll.getPlazaId())) {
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
                plazaId,
                toll.getLaneId(),
                toll.getMessage(),
                toll.getTimestamp());
    }
}
