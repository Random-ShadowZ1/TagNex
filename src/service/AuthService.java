package service;

import dao.UserDAO;
import database.DBConnection;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.List;
import model.Role;
import model.User;

public class AuthService {
    private final UserDAO users = new UserDAO();

    public User login(String username, String password, Role role) throws SQLException {
        if (username == null || password == null || role == null) {
            return null;
        }
        try (Connection connection = DBConnection.getConnection()) {
            return users.login(connection, username.trim(), password, role);
        }
    }

    public boolean adminExists() throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            return users.adminExists(connection);
        }
    }

    public void registerAdmin(String username, String password) throws SQLException {
        register(username, password, Role.ADMIN);
    }

    public void addOperator(User currentUser, String username, String password) throws SQLException {
        requireAdmin(currentUser);
        register(username, password, Role.OPERATOR);
    }

    public List<User> listOperators(User currentUser) throws SQLException {
        requireAdmin(currentUser);
        try (Connection connection = DBConnection.getConnection()) {
            return users.findOperators(connection);
        }
    }

    private void requireAdmin(User currentUser) {
        if (currentUser == null || currentUser.getRole() != Role.ADMIN) {
            throw new IllegalArgumentException("Only the admin can manage operators.");
        }
    }

    private void register(String username, String password, Role role) throws SQLException {
        if (username == null || password == null || role == null) {
            throw new IllegalArgumentException("Username, password, and role are required.");
        }
        username = username.trim();
        if (username.isBlank() || username.length() > 50) {
            throw new IllegalArgumentException("Enter a username of 1 to 50 characters.");
        }
        if (password.isBlank() || password.length() < 8 || password.length() > 128) {
            throw new IllegalArgumentException("Use a non-blank demo password of 8 to 128 characters.");
        }

        try (Connection connection = DBConnection.getConnection()) {
            users.save(connection, username, password, role);
        } catch (SQLIntegrityConstraintViolationException e) {
            if (role == Role.ADMIN && adminExists()) {
                throw new IllegalArgumentException("An admin already exists. Choose Admin Login.");
            }
            throw new IllegalArgumentException("Username already taken.");
        }
    }
}
