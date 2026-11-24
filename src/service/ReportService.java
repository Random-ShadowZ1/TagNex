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

    public ReportService(
            InMemoryStore store) {

        this.store = store;
    }

    public Map<String, Long>
    collectionsByPlaza() {

        Map<String, Long> result =
                new TreeMap<>();

        for (Transaction transaction :
                store.getTransactions()) {

            if (!(transaction
                    instanceof TollTransaction)) {

                continue;
            }

            TollTransaction toll =
                    (TollTransaction)
                            transaction;

            /*
             * Only actual successful
             * toll payments contribute
             * to collection.
             */
            if ("SUCCESS".equals(
                    toll.getStatus()
            )) {

                String plazaId =
                        toll.getPlazaId();

                result.put(
                        plazaId,
                        result.getOrDefault(
                                plazaId,
                                0L
                        )
                                + toll.getAmount()
                );
            }
        }

        return result;
    }

    public List<Transaction>
    recentFirst(
            String walletId) {

        List<Transaction>
                transactions =
                        store.getTransactions();

        List<Transaction> result =
                new ArrayList<>();

        ListIterator<Transaction>
                iterator =
                transactions.listIterator(
                        transactions.size()
                );

        while (iterator.hasPrevious()) {

            Transaction transaction =
                    iterator.previous();

            if (transaction
                    .getWalletId()
                    .equalsIgnoreCase(
                            walletId
                    )) {

                result.add(
                        transaction
                );
            }
        }

        return result;
    }

    /**
     * Filter toll history.
     *
     * Blank values mean all.
     *
     * Filters:
     *  - Plaza ID
     *  - Vehicle category
     *  - Status
     */
    public List<TollTransaction>
    tollHistory(
            String plazaId,
            String category,
            String status) {

        List<TollTransaction>
                result =
                new ArrayList<>();

        String normalizedPlaza =
                normalize(plazaId);

        String normalizedCategory =
                normalize(category);

        String normalizedStatus =
                normalize(status);

        for (Transaction transaction :
                store.getTransactions()) {

            if (!(transaction
                    instanceof TollTransaction)) {

                continue;
            }

            TollTransaction toll =
                    (TollTransaction)
                            transaction;

            boolean plazaMatches =
                    normalizedPlaza.isEmpty()
                            || toll.getPlazaId()
                            .equalsIgnoreCase(
                                    normalizedPlaza
                            );

            boolean statusMatches =
                    normalizedStatus.isEmpty()
                            || toll.getStatus()
                            .equalsIgnoreCase(
                                    normalizedStatus
                            );

            boolean categoryMatches =
                    normalizedCategory.isEmpty()
                            || getVehicleCategory(
                                    toll
                            )
                            .equalsIgnoreCase(
                                    normalizedCategory
                            );

            if (plazaMatches
                    && categoryMatches
                    && statusMatches) {

                result.add(toll);
            }
        }

        return result;
    }

    public Map<String, Long>
    collectionsByCategory() {

        Map<String, Long> result =
                new TreeMap<>();

        for (Transaction transaction :
                store.getTransactions()) {

            if (!(transaction
                    instanceof TollTransaction)) {

                continue;
            }

            TollTransaction toll =
                    (TollTransaction)
                            transaction;

            if (!"SUCCESS".equals(
                    toll.getStatus()
            )) {

                continue;
            }

            String category =
                    getVehicleCategory(
                            toll
                    );

            if (category.isEmpty()) {
                continue;
            }

            result.put(
                    category,
                    result.getOrDefault(
                            category,
                            0L
                    )
                            + toll.getAmount()
            );
        }

        return result;
    }

    /**
     * System summary counts only
     * TollTransaction objects.
     *
     * Recharge transactions are
     * wallet operations and are not
     * toll transactions.
     */
    public Map<String, Long>
    summary() {

        Map<String, Long> result =
                new TreeMap<>();

        long totalTollTransactions = 0;
        long successfulTolls = 0;
        long failedTolls = 0;
        long tollCollection = 0;

        for (Transaction transaction :
                store.getTransactions()) {

            if (!(transaction
                    instanceof TollTransaction)) {

                continue;
            }

            TollTransaction toll =
                    (TollTransaction)
                            transaction;

            totalTollTransactions++;

            if ("SUCCESS".equals(
                    toll.getStatus()
            )) {

                successfulTolls++;

                tollCollection +=
                        toll.getAmount();

            } else if (
                    "FAILED".equals(
                            toll.getStatus()
                    )) {

                failedTolls++;
            }
        }

        result.put(
                "Total_Transactions",
                totalTollTransactions
        );

        result.put(
                "Successful_Tolls",
                successfulTolls
        );

        result.put(
                "Failed_Tolls",
                failedTolls
        );

        result.put(
                "Toll_Collection",
                tollCollection
        );

        return result;
    }

    private String getVehicleCategory(
            TollTransaction toll) {

        Tag tag =
                store.getTag(
                        toll.getTagId()
                );

        if (tag == null) {
            return "";
        }

        Vehicle vehicle =
                store.getVehicle(
                        tag.getRegistrationNumber()
                );

        return vehicle == null
                ? ""
                : vehicle.getCategory();
    }

    private String normalize(
            String value) {

        return value == null
                ? ""
                : value.trim();
    }
}