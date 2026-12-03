package service;

import dao.OwnerDAO;
import database.DBConnection;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import model.Owner;

public class OwnerService {
    private final OwnerDAO owners = new OwnerDAO();

    public Owner registerOwner(String name) {
        if (name == null || name.isBlank() || name.trim().length() > 100) {
            throw new IllegalArgumentException("Enter a name with 1 to 100 characters.");
        }
        try (Connection connection = DBConnection.getConnection()) {
            return owners.save(connection, name.trim());
        } catch (SQLException e) {
            throw new IllegalStateException("Could not register owner. Check MySQL and db.properties.", e);
        }
    }

    public Owner findOwnerById(String ownerId) {
        try (Connection connection = DBConnection.getConnection()) {
            return owners.findById(connection, ownerId);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not look up the owner. Check MySQL.", e);
        }
    }

    public List<Owner> getOwners() {
        try (Connection connection = DBConnection.getConnection()) {
            return owners.findAll(connection);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not list owners. Check MySQL.", e);
        }
    }
}
