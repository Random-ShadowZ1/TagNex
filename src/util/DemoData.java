package util;

import model.Owner;
import model.TollPlaza;
import model.TollRequest;
import model.Vehicle;
import model.Wallet;

import service.OwnerService;
import service.PaymentProcessor;
import service.PlazaService;
import service.TagService;
import service.VehicleService;
import service.WalletService;

import storage.InMemoryStore;

/**
 * Demo data has intentionally been disabled.
 *
 * TagNex now starts with a clean in-memory store.
 *
 * This prevents:
 *
 *      demo wallet transactions
 *      demo toll transactions
 *      demo collections
 *      demo reports
 *
 * from mixing with the user's real test transactions.
 */
public final class DemoData {

    private DemoData() {
        // Utility class.
    }

    public static void seed(
            InMemoryStore store,
            OwnerService owners,
            VehicleService vehicles,
            WalletService wallets,
            TagService tags,
            PlazaService plazas,
            PaymentProcessor payments) {

        /*
         * NO DEMO DATA.
         *
         * The application starts empty.
         *
         * The user must create:
         *
         * Owner
         * Vehicle
         * Wallet
         * FASTag
         * Toll Plaza
         *
         * manually through the application.
         *
         * Once a toll payment is made, that payment is
         * stored as a real TollTransaction and appears
         * in Reports.
         */
    }
}