package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import model.Role;
import model.User;

public class UserDAO {

    public void save(Connection connection, User user) throws SQLException {
        String query = "INSERT INTO users (username, role, password_hash, salt, iterations) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {
            preparedStatement.setString(1, user.getUsername());
            preparedStatement.setString(2, user.getRole().name());
            preparedStatement.setBytes(3, user.getPasswordHash());
            preparedStatement.setBytes(4, user.getSalt());
            preparedStatement.setInt(5, user.getIterations());
            int rowsAffected = preparedStatement.executeUpdate();
            if (rowsAffected != 1) {
                throw new SQLException("Could not create the account.");
            }
        }
    }

    public User findByUsername(Connection connection, String username) throws SQLException {
        String query = "SELECT username, role, password_hash, salt, iterations FROM users WHERE username = ?";
        try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {
            preparedStatement.setString(1, username);
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                if (!resultSet.next()) {
                    return null;
                }
                String name = resultSet.getString("username");
                Role role = Role.valueOf(resultSet.getString("role"));
                byte[] passwordHash = resultSet.getBytes("password_hash");
                byte[] salt = resultSet.getBytes("salt");
                int iterations = resultSet.getInt("iterations");
                return new User(name, role, passwordHash, salt, iterations);
            }
        }
    }
}
