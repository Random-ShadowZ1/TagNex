package service;

import dao.TransactionDAO;
import dao.WalletDAO;
import database.DBConnection;
import model.Tag;
import model.TagInactiveException;
import model.TagStatus;
import model.TollLane;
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
        TollLane lane = plazas.findLane(request.getLaneId(), request.getPlazaId());
        if (lane == null) {
            throw new IllegalArgumentException("Lane does not belong to this toll plaza");
        }
        if (!lane.getCategory().equalsIgnoreCase(vehicle.getCategory())) {
            throw new IllegalArgumentException(
                    "Lane " + lane.getLaneId() + " is configured for " + lane.getCategory()
                            + ", not " + vehicle.getCategory());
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

                TollReceipt existingReceipt = replayIfPresent(connection, request);
                if (existingReceipt != null) {
                    connection.rollback();
                    return existingReceipt;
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
                    addTransactionOnce(failedTransaction);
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
                addTransactionOnce(transaction);
                return new TollReceipt(transaction);
            } catch (SQLException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                if (e.getErrorCode() == 1062) {
                    TollReceipt replay = replayIfPresent(connection, request);
                    if (replay != null) {
                        return replay;
                    }
                }
                throw e;
            } catch (RuntimeException e) {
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

    private TollReceipt replayIfPresent(Connection connection, TollRequest request) throws SQLException {
        TollTransaction previous = transactions.findTollByPassageId(connection, request.getPassageId());
        if (previous == null) {
            return null;
        }
        long storedPlazaId;
        try {
            storedPlazaId = Long.parseLong(previous.getPlazaId());
        } catch (NumberFormatException e) {
            storedPlazaId = 0;
        }
        boolean sameRequest = previous.getTagId().equals(request.getTagId())
                && storedPlazaId == plazas.databaseId(request.getPlazaId())
                && previous.getLaneId().equals(request.getLaneId());
        if (!sameRequest) {
            throw new IllegalArgumentException("Passage ID already used with different request details");
        }
        TollTransaction replay = new TollTransaction(
                previous.getTransactionId(),
                previous.getWalletId(),
                previous.getAmount(),
                previous.getBalanceAfter(),
                TransactionStatus.valueOf(previous.getStatus()),
                previous.getPassageId(),
                previous.getTagId(),
                request.getPlazaId(),
                previous.getLaneId(),
                previous.getMessage(),
                previous.getTimestamp());
        addTransactionOnce(replay);
        return new TollReceipt(replay, true);
    }

    private void addTransactionOnce(TollTransaction transaction) {
        synchronized (store) {
            for (model.Transaction existing : store.getTransactions()) {
                if (existing instanceof TollTransaction toll
                        && toll.getPassageId().equals(transaction.getPassageId())) {
                    return;
                }
            }
            store.addTransaction(transaction);
        }
    }

}
