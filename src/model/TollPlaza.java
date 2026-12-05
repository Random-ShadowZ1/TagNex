package model;

public class TollPlaza {

    private final long databaseId;
    private final String plazaId;
    private final String name;

    public TollPlaza(String plazaId, String name) {
        this(0L, plazaId, name);
    }

    public TollPlaza(long databaseId, String plazaId, String name) {
        this.databaseId = databaseId;
        this.plazaId = plazaId;
        this.name = name;
    }

    public long getDatabaseId() {
        return databaseId;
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
