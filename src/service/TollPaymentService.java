
package service;

import model.InsufficientBalanceException;
import model.Tag;
import model.TagInactiveException;
import model.TagStatus;
import model.TollReceipt;
import model.TollRequest;
import model.TollTransaction;
import model.TransactionStatus;
import model.Vehicle;
import model.Wallet;
import storage.InMemoryStore;

import java.util.UUID;

public class TollPaymentService implements PaymentProcessor {

    private final InMemoryStore store;
    private final TagService tags;
    private final VehicleService vehicles;
    private final WalletService wallets;
    private final PlazaService plazas;
    private final TollRateService rates;

    public TollPaymentService(
            InMemoryStore store,
            TagService tags,
            VehicleService vehicles,
            WalletService wallets,
            PlazaService plazas,
            TollRateService rates) {

        this.store = store;
        this.tags = tags;
        this.vehicles = vehicles;
        this.wallets = wallets;
        this.plazas = plazas;
        this.rates = rates;
    }

    @Override
    public synchronized TollReceipt process(TollRequest request) {

        if (request == null) {
            throw new IllegalArgumentException("Toll request cannot be null");
        }

        // Step 1: Check whether this passage was already processed.
        TollTransaction previous = findPassage(request.getPassageId());

        if (previous != null) {

            boolean sameRequest =
                    previous.getTagId().equals(request.getTagId())
                            && previous.getPlazaId().equals(request.getPlazaId())
                            && previous.getLaneId().equals(request.getLaneId());

            if (!sameRequest) {
                throw new IllegalArgumentException(
                        "Passage ID already used with different request details"
                );
            }

            return new TollReceipt(previous, true);
        }

        // Step 2: Find and validate FASTag.
        Tag tag = tags.find(request.getTagId());

        synchronized (tag) {

            if (tag.getStatus() != TagStatus.ACTIVE) {
                throw new TagInactiveException(
                        "FASTag is blocked or inactive"
                );
            }

            // Step 3: Find the vehicle linked to this tag.
            Vehicle vehicle =
                    vehicles.findVehicleByRegistration(
                            tag.getRegistrationNumber()
                    );

            if (vehicle == null) {
                throw new IllegalArgumentException(
                        "Vehicle linked to FASTag not found"
                );
            }

            // Step 4: Validate plaza and lane.
            if (plazas.find(request.getPlazaId()) == null) {
                throw new IllegalArgumentException("Toll plaza not found");
            }

            if (plazas.findLane(
                    request.getLaneId(),
                    request.getPlazaId()
            ) == null) {
                throw new IllegalArgumentException(
                        "Lane does not belong to this toll plaza"
                );
            }

            // Step 5: Calculate toll using vehicle category.
            long amount = rates.calculate(
                    request.getPlazaId(),
                    vehicle
            );

            // Step 6: Find wallet linked to FASTag.
            Wallet wallet = wallets.find(tag.getWalletId());

            synchronized (wallet) {

                try {
                    // Step 7: Deduct toll amount.
                    wallet.debit(amount);

                    // Step 8: Create successful transaction.
                    TollTransaction transaction =
                            new TollTransaction(
                                    "TOLL-" + UUID.randomUUID(),
                                    wallet.getWalletId(),
                                    amount,
                                    wallet.getBalance(),
                                    TransactionStatus.SUCCESS,
                                    request.getPassageId(),
                                    request.getTagId(),
                                    request.getPlazaId(),
                                    request.getLaneId(),
                                    "Toll payment successful"
                            );

                    store.addTransaction(transaction);

                    // Step 9: Return receipt.
                    return new TollReceipt(transaction);

                } catch (InsufficientBalanceException e) {

                    // Record failed payment without changing balance.
                    TollTransaction transaction =
                            new TollTransaction(
                                    "TOLL-" + UUID.randomUUID(),
                                    wallet.getWalletId(),
                                    amount,
                                    wallet.getBalance(),
                                    TransactionStatus.FAILED,
                                    request.getPassageId(),
                                    request.getTagId(),
                                    request.getPlazaId(),
                                    request.getLaneId(),
                                    "Insufficient wallet balance"
                            );

                    store.addTransaction(transaction);

                    return new TollReceipt(transaction);
                }
            }
        }
    }

    private TollTransaction findPassage(String passageId) {

        for (model.Transaction transaction : store.getTransactions()) {

            if (transaction instanceof TollTransaction) {

                TollTransaction tollTransaction =
                        (TollTransaction) transaction;

                if (tollTransaction.getPassageId().equals(passageId)) {
                    return tollTransaction;
                }
            }
        }

        return null;
    }
}
