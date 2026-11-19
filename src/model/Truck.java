package model;

public class Truck extends Vehicle {

    public Truck(String registrationNumber, String ownerId) {
        super(registrationNumber, ownerId);
    }

    @Override
    public String getCategory() {
        return "TRUCK";
    }
}
