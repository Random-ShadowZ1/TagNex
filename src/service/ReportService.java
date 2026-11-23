package service;

import model.Tag;
import model.TollTransaction;
import model.Transaction;
import model.Vehicle;
import storage.InMemoryStore;

import java.util.ArrayList;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.TreeMap;

public class ReportService {

    private final InMemoryStore store;

    public ReportService(InMemoryStore store) {
        this.store = store;
    }

    public Map<String, Long> collectionsByPlaza() {

        Map<String, Long> result = new TreeMap<>();

        for (Transaction transaction : store.getTransactions()) {

            if (transaction instanceof TollTransaction) {

                TollTransaction toll = (TollTransaction) transaction;

                if ("SUCCESS".equals(toll.getStatus())) {

                    String plazaId = toll.getPlazaId();

                    long current = result.getOrDefault(plazaId, 0L);

                    result.put(plazaId, current + toll.getAmount());
                }
            }
        }

        return result;
    }

    public List<Transaction> recentFirst(String walletId) {

        List<Transaction> transactions = store.getTransactions();

        List<Transaction> result = new ArrayList<>();

        ListIterator<Transaction> iterator = transactions.listIterator(transactions.size());

        while (iterator.hasPrevious()) {

            Transaction transaction = iterator.previous();

            if (transaction.getWalletId().equals(walletId)) {
                result.add(transaction);
            }
        }

        return result;
    }

    public List<TollTransaction> tollHistory(
            String plazaId,
            String tagId,
            String state) {

        List<TollTransaction> result = new ArrayList<>();

        for (Transaction transaction : store.getTransactions()) {

            if (!(transaction instanceof TollTransaction)) {
                continue;
            }

            TollTransaction toll = (TollTransaction) transaction;

            boolean plazaMatches = plazaId == null || plazaId.isEmpty()
                    || toll.getPlazaId().equals(plazaId);

            boolean tagMatches = tagId == null || tagId.isEmpty()
                    || toll.getTagId().equals(tagId);

            boolean stateMatches = state == null || state.isEmpty()
                    || toll.getStatus().equals(state);

            if (plazaMatches && tagMatches && stateMatches) {
                result.add(toll);
            }
        }

        return result;
    }

    public Map<String, Long> collectionsByCategory() {

        Map<String, Long> result = new TreeMap<>();

        for (Transaction transaction : store.getTransactions()) {

            if (!(transaction instanceof TollTransaction)) {
                continue;
            }

            TollTransaction toll = (TollTransaction) transaction;

            if (!"SUCCESS".equals(toll.getStatus())) {
                continue;
            }

            Tag tag = store.getTag(toll.getTagId());

            if (tag == null) {
                continue;
            }

            Vehicle vehicle = store.getVehicle(tag.getRegistrationNumber());

            if (vehicle == null) {
                continue;
            }

            String category = vehicle.getCategory();

            long current = result.getOrDefault(category, 0L);

            result.put(category, current + toll.getAmount());
        }

        return result;
    }

    public Map<String, Long> summary() {

        Map<String, Long> result = new TreeMap<>();

        long totalTransactions = 0;
        long successfulTolls = 0;
        long failedTolls = 0;
        long tollCollection = 0;

        for (Transaction transaction : store.getTransactions()) {

            totalTransactions++;

            if (transaction instanceof TollTransaction) {

                TollTransaction toll = (TollTransaction) transaction;

                if ("SUCCESS".equals(toll.getStatus())) {
                    successfulTolls++;
                    tollCollection += toll.getAmount();
                } else if ("FAILED".equals(toll.getStatus())) {
                    failedTolls++;
                }
            }
        }

        result.put("Total_Transactions", totalTransactions);
        result.put("Successful_Tolls", successfulTolls);
        result.put("Failed_Tolls", failedTolls);
        result.put("Toll_Collection", tollCollection);

        return result;
    }
}