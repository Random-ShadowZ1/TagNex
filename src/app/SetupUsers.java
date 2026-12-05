package app;

import dao.UserDAO;
import database.DBConnection;
import java.io.Console;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Scanner;
import model.Role;
import model.User;
import util.PasswordUtil;

public class SetupUsers {

    public static void main(String[] args) {
        UserDAO users = new UserDAO();
        try (Connection connection = DBConnection.getConnection();
             Scanner scanner = new Scanner(System.in)) {
            if (users.findByUsername(connection, "admin") != null
                    || users.findByUsername(connection, "operator") != null) {
                System.out.println("Accounts already exist. No changes made.");
                return;
            }

            Console console = System.console();
            if (console == null) {
                System.out.println("No console available. Typed passwords may be visible.");
            }
            User admin = readAccount("admin", Role.ADMIN, console, scanner);
            User operator = readAccount("operator", Role.OPERATOR, console, scanner);

            connection.setAutoCommit(false);
            try {
                users.save(connection, admin);
                users.save(connection, operator);
                connection.commit();
                System.out.println("Created admin and operator accounts.");
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            System.err.println("Setup failed. Check MySQL, db.properties and database/schema.sql.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.err.println(e.getMessage());
        }
    }

    private static User readAccount(String username, Role role, Console console, Scanner scanner) {
        System.out.print("Choose password for " + username + " (8+ characters): ");
        char[] password;
        if (console != null) {
            password = console.readPassword();
        } else {
            password = scanner.hasNextLine() ? scanner.nextLine().toCharArray() : null;
        }
        if (password == null) {
            throw new IllegalArgumentException("Setup cancelled.");
        }
        try {
            return PasswordUtil.createUser(username, role, password);
        } finally {
            Arrays.fill(password, '\0');
        }
    }
}
