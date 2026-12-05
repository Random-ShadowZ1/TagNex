package UI;

import java.io.Console;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Scanner;
import model.Role;
import service.AuthService;

public class LoginMenu {
    private final Scanner scanner;
    private final AuthService auth;

    public LoginMenu(Scanner scanner, AuthService auth) {
        this.scanner = scanner;
        this.auth = auth;
    }

    public Role run() {
        while (true) {
            System.out.println("\n=== TagNex ===");
            System.out.println("1. Login");
            System.out.println("0. Exit");
            System.out.print("Enter your choice: ");
            if (!scanner.hasNextLine()) return null;
            String choice = scanner.nextLine().trim();
            if (choice.equals("0")) return null;
            if (!choice.equals("1")) {
                System.out.println("Invalid choice.");
                continue;
            }

            System.out.print("Username: ");
            if (!scanner.hasNextLine()) return null;
            String username = scanner.nextLine();
            char[] password = readPassword();
            if (password == null) return null;
            try {
                Role role = auth.login(username, password);
                if (role != null) {
                    return role;
                }
                System.out.println("Invalid username or password.");
            } catch (SQLException e) {
                System.out.println("Login unavailable. Check MySQL, db.properties and database/schema.sql.");
            } finally {
                Arrays.fill(password, '\0');
            }
        }
    }

    private char[] readPassword() {
        Console console = System.console();
        if (console != null) {
            return console.readPassword("Password: ");
        }
        System.out.print("Password (input may be visible): ");
        return scanner.hasNextLine() ? scanner.nextLine().toCharArray() : null;
    }
}
