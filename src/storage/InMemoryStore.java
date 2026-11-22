package storage;

import model.TollLane;
import model.TollPlaza;
import model.Transaction;

import java.util.*;

public class InMemoryStore {

    private final Map<String, TollPlaza> plazas;
    private final Map<String, TollLane> lanes;
    private final List<Transaction> transactions;

    public InMemoryStore() {
        plazas = new LinkedHashMap<>();
        lanes = new LinkedHashMap<>();
        transactions = new ArrayList<>();
    }

    public void addPlaza(TollPlaza plaza) {
        plazas.put(plaza.getPlazaId(), plaza);
    }

    public TollPlaza getPlaza(String id) {
        return plazas.get(id);
    }

    public List<TollPlaza> getPlazas() {
        return new ArrayList<>(plazas.values());
    }

    public void addLane(TollLane lane) {
        lanes.put(lane.getLaneId(), lane);
    }

    public TollLane getLane(String id) {
        return lanes.get(id);
    }

    public List<TollLane> getLanes() {
        return new ArrayList<>(lanes.values());
    }

    public void addTransaction(Transaction transaction) {
        transactions.add(transaction);
    }

    public List<Transaction> getTransactions() {
        return new ArrayList<>(transactions);
    }
}