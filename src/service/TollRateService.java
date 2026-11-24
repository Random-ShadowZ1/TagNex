package service;

import model.TollRate;
import model.Vehicle;
import storage.InMemoryStore;

import java.util.List;

public class TollRateService {

    private final InMemoryStore store;
    private final PlazaService plazas;

    public TollRateService(
            InMemoryStore store,
            PlazaService plazas) {

        this.store = store;
        this.plazas = plazas;
    }

    /*
     * Kept for compatibility with
     * existing code.
     *
     * The UI no longer exposes
     * "Set rate".
     *
     * Rates are now created automatically
     * by PlazaService when a plaza
     * is created.
     */
    public void set(
            String plazaId,
            String category,
            long amount) {

        if (plazas.find(plazaId)
                == null) {

            throw new IllegalArgumentException(
                    "Plaza not found"
            );
        }

        TollRate rate =
                new TollRate(
                        plazaId,
                        category,
                        amount
                );

        store.setRate(rate);
    }

    /**
     * Calculates the toll amount
     * for a vehicle at a plaza.
     *
     * The returned value is internally
     * stored in paise.
     *
     * The UI converts it to rupees
     * using Money.format().
     */
    public long calculate(
            String plazaId,
            Vehicle vehicle) {

        if (plazas.find(plazaId)
                == null) {

            throw new IllegalArgumentException(
                    "Plaza not found"
            );
        }

        if (vehicle == null) {

            throw new IllegalArgumentException(
                    "Vehicle cannot be null"
            );
        }

        TollRate rate =
                store.getRate(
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

    public long getRateAmount(
            String plazaId,
            String category) {

        TollRate rate =
                store.getRate(
                        plazaId.trim()
                                .toUpperCase(),
                        category.trim()
                                .toUpperCase()
                );

        if (rate == null) {

            throw new IllegalArgumentException(
                    "Toll rate not configured for this category"
            );
        }

        return rate.getAmountPaise();
    }

    public List<TollRate> list() {

        return store.getRates();
    }
}