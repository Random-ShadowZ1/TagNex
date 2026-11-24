package service;

import model.Money;
import model.TollLane;
import model.TollPlaza;
import model.TollRate;
import storage.InMemoryStore;

import java.util.ArrayList;
import java.util.List;

public class PlazaService {

    private final InMemoryStore store;

    public PlazaService(
            InMemoryStore store) {

        this.store = store;
    }

    /**
     * Adding a plaza automatically creates
     * the three standard lanes and rates.
     *
     * L1 -> CAR   -> Rs. 80.00
     * L2 -> TRUCK -> Rs. 100.00
     * L3 -> BUS   -> Rs. 100.00
     */
    public TollPlaza add(
            String id,
            String name) {

        if (id == null
                || id.trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Plaza ID cannot be empty"
            );
        }

        if (name == null
                || name.trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Plaza name cannot be empty"
            );
        }

        String normalizedId =
                id.trim().toUpperCase();

        if (store.getPlaza(
                normalizedId
        ) != null) {

            throw new IllegalArgumentException(
                    "Plaza ID already exists"
            );
        }

        TollPlaza plaza =
                new TollPlaza(
                        normalizedId,
                        name.trim()
                );

        store.addPlaza(plaza);

        addStandardLane(
                plaza,
                "L1",
                "CAR",
                "80"
        );

        addStandardLane(
                plaza,
                "L2",
                "TRUCK",
                "100"
        );

        addStandardLane(
                plaza,
                "L3",
                "BUS",
                "100"
        );

        return plaza;
    }

    private void addStandardLane(
            TollPlaza plaza,
            String laneNumber,
            String category,
            String amountRs) {

        String laneId =
                plaza.getPlazaId()
                        + "-"
                        + laneNumber;

        store.addLane(
                new TollLane(
                        laneId,
                        plaza.getPlazaId(),
                        category
                )
        );

        /*
         * Money.parse converts Rs. 80.00
         * into internally stored paise.
         */
        store.setRate(
                new TollRate(
                        plaza.getPlazaId(),
                        category,
                        Money.parse(
                                amountRs
                        )
                )
        );
    }

    public TollPlaza find(
            String id) {

        if (id == null) {
            return null;
        }

        return store.getPlaza(
                id.trim()
                        .toUpperCase()
        );
    }

    /**
     * Manual lane creation is intentionally disabled.
     *
     * Lanes are automatically created
     * whenever a plaza is created.
     */
    public TollLane addLane(
            String id,
            String plazaId) {

        throw new IllegalArgumentException(
                "Manual lane creation is disabled. "
                        + "Lanes are created automatically with the plaza."
        );
    }

    public TollLane findLane(
            String id,
            String plazaId) {

        if (id == null
                || plazaId == null) {

            return null;
        }

        TollLane lane =
                store.getLane(
                        id.trim()
                                .toUpperCase()
                );

        if (lane == null) {
            return null;
        }

        if (!lane.getPlazaId()
                .equalsIgnoreCase(
                        plazaId.trim()
                )) {

            return null;
        }

        return lane;
    }

    public TollLane findLaneForCategory(
            String plazaId,
            String category) {

        if (plazaId == null
                || category == null) {

            return null;
        }

        String normalizedCategory =
                category.trim()
                        .toUpperCase();

        for (TollLane lane :
                lanesAt(plazaId)) {

            if (lane.getCategory()
                    .equals(
                            normalizedCategory
                    )) {

                return lane;
            }
        }

        return null;
    }

    public List<TollPlaza> list() {
        return store.getPlazas();
    }

    public List<TollLane> lanes() {
        return store.getLanes();
    }

    public List<TollLane> lanesAt(
            String plazaId) {

        List<TollLane> result =
                new ArrayList<>();

        if (plazaId == null) {
            return result;
        }

        for (TollLane lane :
                store.getLanes()) {

            if (lane.getPlazaId()
                    .equalsIgnoreCase(
                            plazaId.trim()
                    )) {

                result.add(lane);
            }
        }

        return result;
    }
}