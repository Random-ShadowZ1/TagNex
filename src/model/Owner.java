package model;

public class Owner {

    private final String ownerId;
    private final String name;

    public Owner(String ownerId, String name) {
        this.ownerId = ownerId;
        this.name = name;
    }

    public String getOwnerId() { //lets other classes read the ID.
        return ownerId;  
    }

    public String getName() {
        return name;
    }

    @Override
    public String toString() {
        return ownerId + " - " + name;
    }
}
