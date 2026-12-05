package model;

import java.util.Locale;

public class TollLane {

    private final String laneId;
    private final String plazaId;
    private final String category;

    public TollLane(String laneId, String plazaId, String category) {
        if (laneId == null || laneId.isBlank()) {
            throw new IllegalArgumentException("Lane ID cannot be empty.");
        }
        if (plazaId == null || plazaId.isBlank()) {
            throw new IllegalArgumentException("Plaza ID cannot be empty.");
        }
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("Vehicle category cannot be empty.");
        }
        this.laneId = laneId.trim().toUpperCase(Locale.ROOT);
        this.plazaId = plazaId.trim().toUpperCase(Locale.ROOT);
        this.category = category.trim().toUpperCase(Locale.ROOT);
    }

    public String getLaneId() {
        return laneId;
    }

    public String getPlazaId() {
        return plazaId;
    }

    public String getCategory() {
        return category;
    }

    @Override
    public String toString() {
        return laneId + " - Plaza " + plazaId + " - " + category;
    }
}
