package model;

public class TollLane {

    private final String laneId;
    private final String plazaId;
    private final String category;

    public TollLane(
            String laneId,
            String plazaId,
            String category) {

        this.laneId = laneId;
        this.plazaId = plazaId;
        this.category =
                category.trim().toUpperCase();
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

        return laneId
                + " - Plaza "
                + plazaId
                + " - "
                + category;
    }
}