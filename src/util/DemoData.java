package util;

import model.Money;
import model.Owner;
import model.TollPlaza;
import model.Vehicle;
import model.Wallet;

import service.OwnerService;
import service.PlazaService;
import service.TagService;
import service.TollRateService;
import service.VehicleService;
import service.WalletService;

import storage.InMemoryStore;

public final class DemoData {

    private DemoData() {
        // Utility class; no objects need to be created.
    }

    public static void seed(
            InMemoryStore store,
            OwnerService owners,
            VehicleService vehicles,
            WalletService wallets,
            TagService tags,
            PlazaService plazas,
            TollRateService rates) {

        // Prevent duplicate seed data if seed() is called twice.
        if (!store.getOwners().isEmpty()) {
            return;
        }

        // ==========================================
        // OWNER 1 -> CAR
        // ==========================================

        Owner aarav = owners.registerOwner("Aarav Sharma");

        Vehicle aaravCar = vehicles.registerVehicle(
                aarav.getOwnerId(),
                "PB03AB1234",
                "CAR"
        );

        /*
         * OwnerService and VehicleService currently
         * maintain their own data.
         *
         * ReportService uses InMemoryStore to find
         * owners/vehicles, so we also put them in store.
         */
        store.addOwner(aarav);
        store.addVehicle(aaravCar);

        Wallet aaravWallet =
                wallets.create(aarav.getOwnerId());

        wallets.recharge(
                aaravWallet.getWalletId(),
                Money.parse("500")
        );

        tags.issue(
                aaravCar.getRegistrationNumber(),
                aaravWallet.getWalletId()
        );


        // ==========================================
        // OWNER 2 -> BUS
        // ==========================================

        Owner riya = owners.registerOwner("Riya Mehta");

        Vehicle riyaBus = vehicles.registerVehicle(
                riya.getOwnerId(),
                "PB10XY5678",
                "BUS"
        );

        store.addOwner(riya);
        store.addVehicle(riyaBus);

        Wallet riyaWallet =
                wallets.create(riya.getOwnerId());

        wallets.recharge(
                riyaWallet.getWalletId(),
                Money.parse("800")
        );

        tags.issue(
                riyaBus.getRegistrationNumber(),
                riyaWallet.getWalletId()
        );


        // ==========================================
        // OWNER 3 -> TRUCK
        // ==========================================

        Owner kabir = owners.registerOwner("Kabir Singh");

        Vehicle kabirTruck = vehicles.registerVehicle(
                kabir.getOwnerId(),
                "HR26TR9012",
                "TRUCK"
        );

        store.addOwner(kabir);
        store.addVehicle(kabirTruck);

        Wallet kabirWallet =
                wallets.create(kabir.getOwnerId());

        wallets.recharge(
                kabirWallet.getWalletId(),
                Money.parse("1000")
        );

        tags.issue(
                kabirTruck.getRegistrationNumber(),
                kabirWallet.getWalletId()
        );


        // ==========================================
        // TOLL PLAZAS
        // ==========================================

        TollPlaza plaza1 =
                plazas.add("P1", "Delhi Expressway");

        TollPlaza plaza2 =
                plazas.add("P2", "Chandigarh Highway");


        // ==========================================
        // LANES
        // ==========================================

        plazas.addLane(
                "L1",
                plaza1.getPlazaId()
        );

        plazas.addLane(
                "L2",
                plaza2.getPlazaId()
        );


        // ==========================================
        // TOLL RATES
        // Amounts are stored in paise.
        // ==========================================

        rates.set(
                plaza1.getPlazaId(),
                "CAR",
                Money.parse("80")
        );

        rates.set(
                plaza1.getPlazaId(),
                "BUS",
                Money.parse("160")
        );

        rates.set(
                plaza1.getPlazaId(),
                "TRUCK",
                Money.parse("240")
        );


        rates.set(
                plaza2.getPlazaId(),
                "CAR",
                Money.parse("100")
        );

        rates.set(
                plaza2.getPlazaId(),
                "BUS",
                Money.parse("200")
        );

        rates.set(
                plaza2.getPlazaId(),
                "TRUCK",
                Money.parse("300")
        );
    }
}