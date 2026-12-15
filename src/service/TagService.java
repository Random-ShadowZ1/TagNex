package service;

import dao.TagDAO;
import dao.VehicleDAO;
import dao.WalletDAO;
import database.DBConnection;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import model.Tag;
import model.TagStatus;
import model.Vehicle;
import model.Wallet;

public class TagService {
    private final TagDAO tags = new TagDAO();
    private final VehicleDAO vehicles = new VehicleDAO();
    private final WalletDAO wallets = new WalletDAO();

    public TagService() {
    }

    public Tag issue(String vehicleRegistration, String walletId) {
        String registration = normalize(vehicleRegistration);
        if (registration.isEmpty()) {
            throw new IllegalArgumentException("Vehicle registration is required.");
        }
        if (walletId == null || !walletId.trim().toUpperCase(Locale.ROOT)
                .matches("WAL-[1-9][0-9]{0,18}")) {
            throw new IllegalArgumentException("Enter a valid wallet ID.");
        }

        try (Connection connection = DBConnection.getConnection()) {
            Vehicle vehicle = vehicles.findByRegistration(connection, registration);
            if (vehicle == null) {
                throw new IllegalArgumentException("Vehicle not found");
            }

            Wallet wallet = wallets.findById(connection, walletId);
            if (wallet == null) {
                throw new IllegalArgumentException("Wallet not found");
            }
            if (!vehicle.getOwnerId().equals(wallet.getOwnerId())) {
                throw new IllegalArgumentException("Wallet does not belong to vehicle owner");
            }
            if (tags.findByVehicle(connection, registration) != null) {
                throw new IllegalArgumentException("Tag already exists for this vehicle");
            }

            Tag tag = new Tag(null, vehicle.getRegistrationNumber(), wallet.getWalletId());
            return tags.save(connection, tag);
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                throw new IllegalArgumentException("Tag already exists for this vehicle");
            }
            throw new IllegalStateException("Could not issue tag. Check MySQL.", e);
        }
    }

    public Tag find(String tagId) {
        validateTagId(tagId);
        try (Connection connection = DBConnection.getConnection()) {
            Tag tag = tags.findById(connection, tagId);
            if (tag == null) {
                throw new IllegalArgumentException("Tag not found");
            }
            return tag;
        } catch (SQLException e) {
            throw new IllegalStateException("Could not look up the tag. Check MySQL.", e);
        }
    }

    public Tag byVehicle(String registration) {
        String normalizedRegistration = normalize(registration);
        try (Connection connection = DBConnection.getConnection()) {
            Tag tag = tags.findByVehicle(connection, normalizedRegistration);
            if (tag == null) {
                throw new IllegalArgumentException("Tag not found for this vehicle");
            }
            return tag;
        } catch (SQLException e) {
            throw new IllegalStateException("Could not look up the vehicle tag. Check MySQL.", e);
        }
    }

    public List<Tag> list() {
        try (Connection connection = DBConnection.getConnection()) {
            return tags.findAll(connection);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not list tags. Check MySQL.", e);
        }
    }

    public Tag setStatus(String tagId, TagStatus status) {
        validateTagId(tagId);
        if (status == null) {
            throw new IllegalArgumentException("Tag status is required.");
        }
        try (Connection connection = DBConnection.getConnection()) {
            Tag tag = tags.findById(connection, tagId);
            if (tag == null) {
                throw new IllegalArgumentException("Tag not found");
            }
            tags.updateStatus(connection, tagId, status);
            tag.setStatus(status);
            return tag;
        } catch (SQLException e) {
            throw new IllegalStateException("Could not update tag status. Check MySQL.", e);
        }
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }

    private void validateTagId(String tagId) {
        if (tagId == null || !tagId.trim().toUpperCase(Locale.ROOT)
                .matches("TAG-[1-9][0-9]{0,18}")) {
            throw new IllegalArgumentException("Enter a valid tag ID.");
        }
    }
}
