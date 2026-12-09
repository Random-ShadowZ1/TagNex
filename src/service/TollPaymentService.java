package service;

import dao.TransactionDAO;
import dao.WalletDAO;
import database.DBConnection;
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

import java.sql.Connection;
import java.sql.SQLException;

public class TollPaymentService implements PaymentProcessor {

    private final InMemoryStore store;
    private final TagService tags;
    private final VehicleService vehicles;
    private final PlazaService plazas;
    private final TollRateService rates;
    private final WalletDAO walletRecords = new WalletDAO();
    private final TransactionDAO transactions = new TransactionDAO();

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
        this.plazas = plazas;
        this.rates = rates;
    }

    @Override
    public TollReceipt process(TollRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Toll request cannot be null");
        }

        // Existing in-memory replay behavior remains unchanged.
        TollTransaction previous = findPassage(request.getPassageId());
        if (previous != null) {
            boolean sameRequest = previous.getTagId().equals(request.getTagId())
                    && previous.getPlazaId().equals(request.getPlazaId())
                    && previous.getLaneId().equals(request.getLaneId());
            if (!sameRequest) {
                throw new IllegalArgumentException("Passage ID already used with different request details");
            }
            return new TollReceipt(previous, true);
        }

        Tag tag = tags.find(request.getTagId());
        if (tag.getStatus() != TagStatus.ACTIVE) {
            throw new TagInactiveException("FASTag is blocked or inactive");
        }

        Vehicle vehicle = vehicles.findVehicleByRegistration(tag.getRegistrationNumber());
        if (vehicle == null) {
            throw new IllegalArgumentException("Vehicle linked to FASTag not found");
        }
        if (plazas.find(request.getPlazaId()) == null) {
            throw new IllegalArgumentException("Toll plaza not found");
        }
        if (plazas.findLane(request.getLaneId(), request.getPlazaId()) == null) {
            throw new IllegalArgumentException("Lane does not belong to this toll plaza");
        }

        long plazaDatabaseId = plazas.databaseId(request.getPlazaId());
        long amountPaise = rates.calculate(request.getPlazaId(), vehicle);
        return processWalletPayment(request, tag, amountPaise, plazaDatabaseId);
    }

    private TollReceipt processWalletPayment(
            TollRequest request, Tag tag, long amountPaise, long plazaDatabaseId) {
        try (Connection connection = DBConnection.getConnection()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            try {
                connection.setAutoCommit(false);

                // The database lock serializes payments against the same wallet balance.
                Wallet wallet = walletRecords.findByIdForUpdate(connection, tag.getWalletId());
                if (wallet == null) {
                    throw new IllegalArgumentException("Wallet linked to FASTag not found");
                }

                if (wallet.getBalance() < amountPaise) {
                    TollTransaction failedTransaction = transactions.insertToll(
                            connection,
                            wallet.getWalletId(),
                            amountPaise,
                            wallet.getBalance(),
                            TransactionStatus.FAILED,
                            request.getPassageId(),
                            request.getTagId(),
                            plazaDatabaseId,
                            request.getPlazaId(),
                            request.getLaneId(),
                            "Insufficient wallet balance");
                    connection.commit();
                    store.addTransaction(failedTransaction);
                    return new TollReceipt(failedTransaction);
                }

                wallet.debit(amountPaise);
                walletRecords.updateBalance(connection, wallet.getWalletId(), wallet.getBalance());
                TollTransaction transaction = transactions.insertToll(
                        connection,
                        wallet.getWalletId(),
                        amountPaise,
                        wallet.getBalance(),
                        TransactionStatus.SUCCESS,
                        request.getPassageId(),
                        request.getTagId(),
                        plazaDatabaseId,
                        request.getPlazaId(),
                        request.getLaneId(),
                        "Toll payment successful");
                connection.commit();
                store.addTransaction(transaction);
                return new TollReceipt(transaction);
            } catch (SQLException | RuntimeException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                throw e;
            } finally {
                connection.setAutoCommit(originalAutoCommit);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not process toll payment. Check MySQL.", e);
        }
    }

    private TollTransaction findPassage(String passageId) {
        for (model.Transaction transaction : store.getTransactions()) {
            if (transaction instanceof TollTransaction tollTransaction
                    && tollTransaction.getPassageId().equals(passageId)) {
                return tollTransaction;
            }
        }
        return null;
    }
}
