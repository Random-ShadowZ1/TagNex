package storage;

import model.TollLane;
import model.TollPlaza;
import model.Transaction;
import model.TollTransaction;
import model.TollRate;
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
    private final Map<String, TollRate> rates;
    private final Set<String> taggedVehicles;
    private final Map<String, TollTransaction> passageIndex;

    public InMemoryStore() {
        plazas = new LinkedHashMap<>();
        lanes = new LinkedHashMap<>();
        transactions = new ArrayList<>();
        wallets = new LinkedHashMap<>();
        tags = new LinkedHashMap<>();
        owners = new LinkedHashMap<>();
        vehicles = new LinkedHashMap<>();
        rates = new LinkedHashMap<>();
        taggedVehicles = new HashSet<>();
        passageIndex = new HashMap<>();
    }

    public synchronized void addOwner(Owner owner) {
        owners.put(owner.getOwnerId(), owner);
    }

    public synchronized Owner getOwner(String id) {
        return owners.get(id);
    }

    public synchronized List<Owner> getOwners() {
        return new ArrayList<>(owners.values());
    }

    public synchronized void addVehicle(Vehicle vehicle) {
        vehicles.put(vehicle.getRegistrationNumber(), vehicle);
    }

    public synchronized Vehicle getVehicle(String registration) {
        return vehicles.get(registration);
    }

    public synchronized List<Vehicle> getVehicles() {
        return new ArrayList<>(vehicles.values());
    }

    public synchronized void addWallet(Wallet wallet) {
        wallets.put(wallet.getWalletId(), wallet);
    }

    public synchronized Wallet getWallet(String id) {
        return wallets.get(id);
    }

    public synchronized List<Wallet> getWallets() {
        return new ArrayList<>(wallets.values());
    }

    public synchronized void addTag(Tag tag) {
        tags.put(tag.getTagId(), tag);
        taggedVehicles.add(tag.getRegistrationNumber());
    }

    public synchronized Tag getTag(String id) {
        return tags.get(id);
    }

    public synchronized List<Tag> getTags() {
        return new ArrayList<>(tags.values());
    }

    public synchronized void addPlaza(TollPlaza plaza) {
        plazas.put(plaza.getPlazaId(), plaza);
    }

    public synchronized TollPlaza getPlaza(String id) {
        return plazas.get(id);
    }

    public synchronized List<TollPlaza> getPlazas() {
        return new ArrayList<>(plazas.values());
    }

    public synchronized void addLane(TollLane lane) {
        lanes.put(lane.getLaneId(), lane);
    }

    public synchronized TollLane getLane(String id) {
        return lanes.get(id);
    }

    public synchronized List<TollLane> getLanes() {
        return new ArrayList<>(lanes.values());
    }

    public synchronized void setRate(TollRate rate) {
        String key =
                rate.getPlazaId() + "-" + rate.getCategory();

        rates.put(key, rate);
    }

    public synchronized TollRate getRate(
            String plazaId,
            String category) {

        String key =
                plazaId + "-" + category;

        return rates.get(key);
    }

    public synchronized List<TollRate> getRates() {
        return new ArrayList<>(rates.values());
    }

    public synchronized void addTransaction(
            Transaction transaction) {

        transactions.add(transaction);

        if (transaction instanceof TollTransaction) {

            TollTransaction tollTransaction =
                    (TollTransaction) transaction;

            passageIndex.put(
                    tollTransaction.getTransactionId(),
                    tollTransaction
            );
        }
    }

    public synchronized void recordRecharge(
            Transaction transaction) {

        transactions.add(transaction);
    }

    public synchronized void recordToll(
            TollTransaction transaction) {

        transactions.add(transaction);

        passageIndex.put(
                transaction.getTransactionId(),
                transaction
        );
    }

    public synchronized Transaction getTransaction(
            String id) {

        for (Transaction transaction : transactions) {

            if (transaction.getTransactionId()
                    .equals(id)) {

                return transaction;
            }
        }

        return null;
    }

    public synchronized TollTransaction passage(
            String id) {

        return passageIndex.get(id);
    }

    public synchronized List<Transaction> getTransactions() {
        return new ArrayList<>(transactions);
    }
}