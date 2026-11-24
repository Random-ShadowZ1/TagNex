package model;

public class TollPlaza {

    private final String plazaId;
    private final String name;

    public TollPlaza(String plazaId, String name) {
        this.plazaId = plazaId;
        this.name = name;
    }

    public String getPlazaId() {
        return plazaId;
    }

    public String getName() {
        return name;
    }

    @Override 
    public String toString() {  
        return plazaId + " - " + name;
    }
}