package model;

public class TollLane {

    private final String laneId;
    private final String plazaId;

    public TollLane(String laneId, String plazaId) {
        this.laneId = laneId;
        this.plazaId = plazaId;
    }

    public String getLaneId() {
        return laneId;
    }

    public String getPlazaId() {
        return plazaId;
    }

    @Override
    public String toString() {
        return laneId + " - Plaza " + plazaId;
    }
}