package service;

import java.util.ArrayList;
import java.util.List;

import model.Owner;

public class OwnerService {

    private final List<Owner> registeredOwners = new ArrayList<>();
    private int nextOwnerNumber = 1;

    public Owner registerOwner(String ownerName) {
        String ownerId = "OWN-" + nextOwnerNumber;
        Owner newOwner = new Owner(ownerId, ownerName);

        registeredOwners.add(newOwner);
        nextOwnerNumber++;
        return newOwner;
    }

    public Owner findOwnerById(String ownerId) {
        for (Owner owner : registeredOwners) {
            if (owner.getOwnerId().equalsIgnoreCase(ownerId)) {
                return owner;
            }
        }

        return null;
    }

    public void displayOwners() {
        if (registeredOwners.isEmpty()) {
            System.out.println("No owners registered yet.");
            return;
        }

        System.out.println("Registered owners:");
        for (Owner owner : registeredOwners) {
            System.out.println(owner);
        }
    }
}
