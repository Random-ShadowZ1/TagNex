package service;

import dao.UserDAO;
import database.DBConnection;
import java.sql.Connection;
import java.sql.SQLException;
import model.Role;
import model.User;
import util.PasswordUtil;

public class AuthService {
    private final UserDAO users = new UserDAO();

    public Role login(String username, char[] password) throws SQLException {
        User user;
        try (Connection connection = DBConnection.getConnection()) {
            user = users.findByUsername(connection, username.trim());
        }
        if (user == null || !PasswordUtil.matches(password, user)) {
            return null;
        }
        return user.getRole();
    }
}
