package service;

import java.util.ArrayList;
import java.util.List;

import model.Owner;

public class OwnerService {

    private final List<Owner> registeredOwners = new ArrayList<>();

    public void registerOwner(String ownerName) {
        Owner newOwner = new Owner(ownerName);
        registeredOwners.add(newOwner);
    }

    public void displayOwners() {
        if (registeredOwners.isEmpty()) {
            System.out.println("No owners registered yet.");
            return;
        }

        System.out.println("Registered owners:");
        for (Owner owner : registeredOwners) {
            System.out.println("- " + owner.getName());
        }
    }
}