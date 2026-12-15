package service;

import dao.LaneDAO;
import dao.PlazaDAO;
import dao.TagDAO;
import dao.TollRateDAO;
import dao.TransactionDAO;
import dao.VehicleDAO;
import dao.WalletDAO;
import database.DBConnection;
import java.sql.Connection;
import java.sql.SQLException;
import model.Tag;
import model.TagStatus;
import model.TollLane;
import model.TollPlaza;
import model.TollRate;
import model.TollReceipt;
import model.TollRequest;
import model.TollTransaction;
import model.TransactionStatus;
import model.Vehicle;
import model.Wallet;

public class TollPaymentService implements PaymentProcessor {

    private final TagDAO tags = new TagDAO();
    private final VehicleDAO vehicles = new VehicleDAO();
    private final PlazaDAO plazas = new PlazaDAO();
    private final LaneDAO lanes = new LaneDAO();
    private final TollRateDAO rates = new TollRateDAO();
    private final WalletDAO wallets = new WalletDAO();
    private final TransactionDAO transactions = new TransactionDAO();

    @Override
    public TollReceipt process(TollRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Toll request cannot be null");
        }

        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                TollReceipt receipt = processPassage(connection, request);
                connection.commit();
                return receipt;
            } catch (SQLException | RuntimeException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                    throw e;
                }
                // A different wallet may have claimed this passage concurrently.
                if (e instanceof SQLException sql && sql.getErrorCode() == 1062) {
                    connection.setAutoCommit(true);
                    TollReceipt replay = replayIfPresent(connection, request);
                    if (replay != null) {
                        return replay;
                    }
                }
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not process toll payment. Check MySQL.", e);
        }
    }

    private TollReceipt processPassage(Connection connection, TollRequest request) throws SQLException {
        // Lock before the first snapshot read so waiting workers see the winning transaction.
        Tag tag = tags.findForPayment(connection, request.getTagId());
        if (tag == null) {
            throw new IllegalArgumentException("Tag not found");
        }
        Wallet wallet = wallets.findByIdForUpdate(connection, tag.getWalletId());
        if (wallet == null) {
            throw new IllegalArgumentException("Wallet linked to FASTag not found");
        }

        TollReceipt replay = replayIfPresent(connection, request);
        if (replay != null) {
            return replay;
        }
        if (tag.getStatus() != TagStatus.ACTIVE) {
            throw new IllegalStateException("FASTag is blocked or inactive");
        }

        Vehicle vehicle = vehicles.findByRegistration(connection, tag.getRegistrationNumber());
        if (vehicle == null) {
            throw new IllegalArgumentException("Vehicle linked to FASTag not found");
        }
        if (!vehicle.getOwnerId().equals(wallet.getOwnerId())) {
            throw new IllegalArgumentException("Wallet does not belong to vehicle owner");
        }
        TollPlaza plaza = plazas.findById(connection, request.getPlazaId());
        if (plaza == null) {
            throw new IllegalArgumentException("Toll plaza not found");
        }
        TollLane lane = lanes.findByLaneId(connection, request.getLaneId(), plaza.getPlazaId());
        if (lane == null) {
            throw new IllegalArgumentException("Lane does not belong to this toll plaza");
        }
        if (!lane.getCategory().equalsIgnoreCase(vehicle.getCategory())) {
            throw new IllegalArgumentException(
                    "Lane " + lane.getLaneId() + " is configured for " + lane.getCategory()
                            + ", not " + vehicle.getCategory());
        }

        TollRate rate = rates.findByPlazaAndCategory(connection, plaza.getPlazaId(), vehicle.getCategory());
        if (rate == null) {
            throw new IllegalArgumentException("Toll rate not configured for this category");
        }
        long fee = rate.getAmountPaise();
        boolean paid = wallet.getBalance() >= fee;
        if (paid) {
            wallet.debit(fee);
            wallets.updateBalance(connection, wallet.getWalletId(), wallet.getBalance());
        }
        TollTransaction transaction = transactions.insertToll(
                connection, wallet.getWalletId(), fee, wallet.getBalance(),
                paid ? TransactionStatus.SUCCESS : TransactionStatus.FAILED,
                request.getPassageId(), tag.getTagId(), plaza.getDatabaseId(), lane.getLaneId(),
                paid ? "Toll payment successful" : "Insufficient wallet balance");
        return new TollReceipt(transaction);
    }

    private TollReceipt replayIfPresent(Connection connection, TollRequest request) throws SQLException {
        TollTransaction previous = transactions.findTollByPassageId(connection, request.getPassageId());
        if (previous == null) {
            return null;
        }
        boolean sameRequest = previous.getTagId().equals(request.getTagId())
                && PlazaDAO.databaseId(previous.getPlazaId()) == PlazaDAO.databaseId(request.getPlazaId())
                && previous.getLaneId().equals(request.getLaneId());
        if (!sameRequest) {
            throw new IllegalArgumentException("Passage ID already used with different request details");
        }
        return new TollReceipt(previous, true);
    }
}
