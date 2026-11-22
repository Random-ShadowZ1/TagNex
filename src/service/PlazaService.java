package service;

import model.TollLane;
import model.TollPlaza;
import storage.InMemoryStore;

import java.util.List;

public class PlazaService {

    private final InMemoryStore store;

    public PlazaService(InMemoryStore store) {
        this.store = store;
    }

    public TollPlaza add(String id, String name) {

        TollPlaza plaza = new TollPlaza(id, name);

        store.addPlaza(plaza);

        return plaza;
    }

    public TollPlaza find(String id) {
        return store.getPlaza(id);
    }

    public TollLane addLane(String id, String plazaId) {

        if (store.getPlaza(plazaId) == null) {
            throw new IllegalArgumentException("Plaza does not exist");
        }

        TollLane lane = new TollLane(id, plazaId);

        store.addLane(lane);

        return lane;
    }

    public TollLane findLane(String id, String plazaId) {

        TollLane lane = store.getLane(id);

        if (lane == null) {
            return null;
        }

        if (!lane.getPlazaId().equals(plazaId)) {
            return null;
        }

        return lane;
    }

    public List<TollPlaza> list() {
        return store.getPlazas();
    }

    public List<TollLane> lanes() {
        return store.getLanes();
    }

    public List<TollLane> lanesAt(String plazaId) {

        List<TollLane> result = new java.util.ArrayList<>();

        for (TollLane lane : store.getLanes()) {

            if (lane.getPlazaId().equals(plazaId)) {
                result.add(lane);
            }
        }

        return result;
    }
}