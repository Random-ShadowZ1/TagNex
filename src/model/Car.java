package model;

public class Car extends Vehicle {

    public Car(String registrationNumber, String ownerId) {
        super(registrationNumber, ownerId);
    }

    @Override
    public String getCategory() {
        return "CAR";
    }
}
