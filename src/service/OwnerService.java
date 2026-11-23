package service;

import java.util.List;

import model.Owner;
import storage.InMemoryStore;
import util.IdGenerator;

public class OwnerService {

    private final InMemoryStore store;

    public OwnerService(InMemoryStore store) {
        this.store = store;
    }

    // Default constructor for backwards compatibility
    public OwnerService() {
        this(new InMemoryStore());
    }

    public Owner registerOwner(String ownerName) {
        String ownerId = IdGenerator.nextOwnerId();
        Owner newOwner = new Owner(ownerId, ownerName);

        store.addOwner(newOwner);
        return newOwner;
    }

    public Owner findOwnerById(String ownerId) {
        if (ownerId == null) {
            return null;
        }

        Owner owner = store.getOwner(ownerId.trim());
        if (owner != null) {
            return owner;
        }

        for (Owner o : store.getOwners()) {
            if (o.getOwnerId().equalsIgnoreCase(ownerId.trim())) {
                return o;
            }
        }

        return null;
    }

    public List<Owner> getOwners() {
        return store.getOwners();
    }

    public void displayOwners() {
        List<Owner> owners = store.getOwners();
        if (owners.isEmpty()) {
            System.out.println("No owners registered yet.");
            return;
        }

        System.out.println("Registered owners:");
        for (Owner owner : owners) {
            System.out.println(owner);
        }
    }
}
