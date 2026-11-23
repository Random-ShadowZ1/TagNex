
package service;

import model.TollRate;
import model.Vehicle;
import storage.InMemoryStore;

import java.util.List;

public class TollRateService {

    private final InMemoryStore store;
    private final PlazaService plazas;

    public TollRateService(InMemoryStore store, PlazaService plazas) {
        this.store = store;
        this.plazas = plazas;
    }

    public void set(String plazaId, String category, long amount) {

        if (plazas.find(plazaId) == null) {
            throw new IllegalArgumentException("Plaza not found");
        }

        TollRate rate = new TollRate(plazaId, category, amount);

        store.setRate(rate);
    }

    public long calculate(String plazaId, Vehicle vehicle) {

        if (plazas.find(plazaId) == null) {
            throw new IllegalArgumentException("Plaza not found");
        }

        if (vehicle == null) {
            throw new IllegalArgumentException("Vehicle cannot be null");
        }

        TollRate rate = store.getRate(
                plazaId,
                vehicle.getCategory()
        );

        if (rate == null) {
            throw new IllegalArgumentException(
                    "Toll rate not configured for this vehicle category"
            );
        }

        return rate.getAmountPaise();
    }

    public List<TollRate> list() {
        return store.getRates();
    }
}

