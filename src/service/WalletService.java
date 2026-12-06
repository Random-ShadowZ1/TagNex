package service;

import dao.OwnerDAO;
import dao.TransactionDAO;
import dao.WalletDAO;
import database.DBConnection;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import model.InvalidInputException;
import model.RecordNotFoundException;
import model.Transaction;
import model.Wallet;
import storage.InMemoryStore;

public class WalletService {
    private final OwnerDAO owners = new OwnerDAO();
    private final WalletDAO wallets = new WalletDAO();
    private final TransactionDAO transactions = new TransactionDAO();

    public WalletService() {
    }

    // Kept for compatibility with the current application constructor.
    public WalletService(InMemoryStore store) {
        this();
    }

    public Wallet create(String ownerId) {
        try (Connection connection = DBConnection.getConnection()) {
            if (owners.findById(connection, ownerId) == null) {
                throw new RecordNotFoundException("Owner not found");
            }
            return wallets.save(connection, ownerId);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not create wallet. Check MySQL and db.properties.", e);
        }
    }

    public Wallet find(String walletId) {
        validateWalletId(walletId);
        try (Connection connection = DBConnection.getConnection()) {
            Wallet wallet = wallets.findById(connection, walletId);
            if (wallet == null) {
                throw new RecordNotFoundException("Wallet not found");
            }
            return wallet;
        } catch (SQLException e) {
            throw new IllegalStateException("Could not look up the wallet. Check MySQL.", e);
        }
    }

    public List<Wallet> list() {
        try (Connection connection = DBConnection.getConnection()) {
            return wallets.findAll(connection);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not list wallets. Check MySQL.", e);
        }
    }

    public List<Wallet> byOwner(String ownerId) {
        try (Connection connection = DBConnection.getConnection()) {
            if (owners.findById(connection, ownerId) == null) {
                throw new RecordNotFoundException("Owner not found");
            }
            return wallets.findAllByOwnerId(connection, ownerId);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not list the owner's wallets. Check MySQL.", e);
        }
    }

    public Wallet recharge(String walletId, long amountPaise) {
        validateWalletId(walletId);
        if (amountPaise <= 0) {
            throw new InvalidInputException("Amount must be positive");
        }

        try (Connection connection = DBConnection.getConnection()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            try {
                connection.setAutoCommit(false);
                Wallet wallet = wallets.findByIdForUpdate(connection, walletId);
                if (wallet == null) {
                    throw new RecordNotFoundException("Wallet not found");
                }

                wallet.credit(amountPaise);
                wallets.updateBalance(connection, wallet.getWalletId(), wallet.getBalance());
                transactions.insertRecharge(
                        connection, wallet.getWalletId(), amountPaise, wallet.getBalance());
                connection.commit();
                return wallet;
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
            throw new IllegalStateException("Could not recharge wallet. Check MySQL.", e);
        }
    }

    public List<Transaction> history(String walletId) {
        validateWalletId(walletId);
        try (Connection connection = DBConnection.getConnection()) {
            if (wallets.findById(connection, walletId) == null) {
                throw new RecordNotFoundException("Wallet not found");
            }
            return transactions.findByWalletId(connection, walletId);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not retrieve wallet history. Check MySQL.", e);
        }
    }

    public List<Wallet> lowBalance(long thresholdPaise) {
        if (thresholdPaise < 0) {
            throw new InvalidInputException("Balance threshold cannot be negative");
        }
        try (Connection connection = DBConnection.getConnection()) {
            return wallets.findAll(connection).stream()
                    .filter(wallet -> wallet.getBalance() < thresholdPaise)
                    .toList();
        } catch (SQLException e) {
            throw new IllegalStateException("Could not list low-balance wallets. Check MySQL.", e);
        }
    }

    private void validateWalletId(String walletId) {
        if (walletId == null
                || !walletId.trim().toUpperCase(Locale.ROOT).matches("WAL-[1-9][0-9]{0,18}")) {
            throw new InvalidInputException("Enter a valid wallet ID.");
        }
    }
}
