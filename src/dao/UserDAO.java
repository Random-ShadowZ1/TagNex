package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import model.Role;
import model.User;

public class UserDAO {

    public boolean adminExists(Connection connection) throws SQLException {
        String query = "SELECT user_id FROM users WHERE role = 'ADMIN'";
        try (PreparedStatement preparedStatement = connection.prepareStatement(query);
             ResultSet resultSet = preparedStatement.executeQuery()) {
            return resultSet.next();
        }
    }

    public void save(Connection connection, String username, String password, Role role) throws SQLException {
        String query = "INSERT INTO users (username, demo_password, role) VALUES (?, ?, ?)";
        try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {
            preparedStatement.setString(1, username);
            preparedStatement.setString(2, password);
            preparedStatement.setString(3, role.name());
            int rowsAffected = preparedStatement.executeUpdate();
            if (rowsAffected != 1) {
                throw new SQLException("Could not create the account.");
            }
        }
    }

    public User login(Connection connection, String username, String password, Role role) throws SQLException {
        // Compare the demo password exactly, including case and trailing spaces.
        String query = "SELECT user_id, username, role FROM users "
                + "WHERE username = ? AND CAST(demo_password AS BINARY) = ? AND role = ?";
        try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {
            preparedStatement.setString(1, username);
            preparedStatement.setString(2, password);
            preparedStatement.setString(3, role.name());
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                if (resultSet.next()) {
                    return readUser(resultSet);
                }
                return null;
            }
        }
    }

    public List<User> findOperators(Connection connection) throws SQLException {
        List<User> operators = new ArrayList<>();
        String query = "SELECT user_id, username, role FROM users WHERE role = 'OPERATOR' ORDER BY user_id";
        try (PreparedStatement preparedStatement = connection.prepareStatement(query);
             ResultSet resultSet = preparedStatement.executeQuery()) {
            while (resultSet.next()) {
                operators.add(readUser(resultSet));
            }
        }
        return operators;
    }

    private User readUser(ResultSet resultSet) throws SQLException {
        long id = resultSet.getLong("user_id");
        String username = resultSet.getString("username");
        Role role = Role.valueOf(resultSet.getString("role"));
        return new User(id, username, role);
    }
}
