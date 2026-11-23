
package service;

import model.Tag;
import model.Vehicle;
import model.Wallet;
import model.TagStatus;
import model.RecordNotFoundException;
import model.InvalidInputException;
import storage.InMemoryStore;

import java.util.List;

public class TagService {

    private final InMemoryStore store;
    private final VehicleService vehicles;
    private final WalletService wallets;

    public TagService(InMemoryStore store, VehicleService vehicles, WalletService wallets) {
        this.store = store;
        this.vehicles = vehicles;
        this.wallets = wallets;
    }

    public Tag issue(String registrationNumber, String walletId) {

        Vehicle vehicle = vehicles.findVehicleByRegistration(registrationNumber);

        if (vehicle == null) {
            throw new RecordNotFoundException("Vehicle not found");
        }

        Wallet wallet = wallets.find(walletId);

        if (!vehicle.getOwnerId().equals(wallet.getOwnerId())) {
            throw new InvalidInputException("Wallet does not belong to vehicle owner");
        }

        for (Tag tag : store.getTags()) {
            if (tag.getRegistrationNumber().equalsIgnoreCase(vehicle.getRegistrationNumber())) {
                throw new InvalidInputException("Tag already exists for this vehicle");
            }
        }

        String tagId = "TAG-" + (store.getTags().size() + 101);

        Tag tag = new Tag(tagId, vehicle.getRegistrationNumber(), walletId);

        store.addTag(tag);

        return tag;
    }

    public Tag find(String tagId) {

        Tag tag = store.getTag(tagId);

        if (tag == null) {
            throw new RecordNotFoundException("Tag not found");
        }

        return tag;
    }

    public Tag byVehicle(String registrationNumber) {

        for (Tag tag : store.getTags()) {
            if (tag.getRegistrationNumber().equalsIgnoreCase(registrationNumber)) {
                return tag;
            }
        }

        throw new RecordNotFoundException("Tag not found for this vehicle");
    }

    public List<Tag> list() {
        return store.getTags();
    }

    public Tag setStatus(String tagId, TagStatus status) {

        Tag tag = find(tagId);

        tag.setStatus(status);

        return tag;
    }
}
