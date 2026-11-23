package model;

public abstract class Vehicle {

    private final String registrationNumber;
    private final String ownerId;

    protected Vehicle(String registrationNumber, String ownerId) {
        this.registrationNumber = registrationNumber;
        this.ownerId = ownerId;
    }

    public abstract String getCategory();

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public String getOwnerId() {
        return ownerId;
    }

    @Override
    public String toString() {
        return registrationNumber + " - " + getCategory() + " - Owner " + ownerId;
    }
}
