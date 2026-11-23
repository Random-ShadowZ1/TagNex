package storage;

import model.TollLane;
import model.TollPlaza;
import model.Transaction;
import model.Wallet;
import model.Tag;
import model.Owner;
import model.Vehicle;

import java.util.*;

public class InMemoryStore {

    private final Map<String, TollPlaza> plazas;
    private final Map<String, TollLane> lanes;
    private final List<Transaction> transactions;
    private final Map<String, Wallet> wallets;
    private final Map<String, Tag> tags;
    private final Map<String, Owner> owners;
    private final Map<String, Vehicle> vehicles;

    public InMemoryStore() {
        plazas = new LinkedHashMap<>();
        lanes = new LinkedHashMap<>();
        transactions = new ArrayList<>();
        wallets = new LinkedHashMap<>();
        tags = new LinkedHashMap<>();
        owners = new LinkedHashMap<>();
        vehicles = new LinkedHashMap<>();
    }

    public void addOwner(Owner owner) {
        owners.put(owner.getOwnerId(), owner);
    }

    public Owner getOwner(String id) {
        return owners.get(id);
    }

    public List<Owner> getOwners() {
        return new ArrayList<>(owners.values());
    }

    public void addVehicle(Vehicle vehicle) {
        vehicles.put(vehicle.getRegistrationNumber(), vehicle);
    }

    public Vehicle getVehicle(String registration) {
        return vehicles.get(registration);
    }

    public List<Vehicle> getVehicles() {
        return new ArrayList<>(vehicles.values());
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

    public void addWallet(Wallet wallet) {
        wallets.put(wallet.getWalletId(), wallet);
    }

    public Wallet getWallet(String id) {
        return wallets.get(id);
    }

    public List<Wallet> getWallets() {
        return new ArrayList<>(wallets.values());
    }

    public void addTag(Tag tag) {
        tags.put(tag.getTagId(), tag);
    }

    public Tag getTag(String id) {
        return tags.get(id);
    }

    public List<Tag> getTags() {
        return new ArrayList<>(tags.values());
    }
}