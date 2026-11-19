package model;

public class Bus extends Vehicle {

    public Bus(String registrationNumber, String ownerId) {
        super(registrationNumber, ownerId);
    }

    @Override
    public String getCategory() {
        return "BUS";
    }
}
