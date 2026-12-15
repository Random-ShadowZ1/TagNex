package UI;

import java.io.Console;
import java.sql.SQLException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;
import model.Role;
import model.User;
import service.AuthService;

public class LoginMenu {
    private final Scanner scanner;
    private final AuthService auth;

    public LoginMenu(Scanner scanner, AuthService auth) {
        this.scanner = scanner;
        this.auth = auth;
    }

    public User run() {
        while (true) {
            System.out.println("\n=== TagNex ===");
            System.out.println("1. Admin Login");
            System.out.println("2. Operator Login");
            System.out.println("3. Register Admin");
            System.out.println("0. Exit");
            System.out.print("Enter your choice: ");
            if (!scanner.hasNextLine()) return null;
            String choice = scanner.nextLine().trim();

            try {
                if (choice.equals("0")) return null;
                if (choice.equals("3")) {
                    if (auth.adminExists()) {
                        System.out.println("An admin already exists. Choose Admin Login.");
                    } else {
                        register(null);
                    }
                    continue;
                }
                if (!choice.equals("1") && !choice.equals("2")) {
                    System.out.println("Invalid choice.");
                    continue;
                }
                Role role = choice.equals("1") ? Role.ADMIN : Role.OPERATOR;
                System.out.print("Username: ");
                String username = scanner.nextLine();
                String password = readPassword("Password: ");
                User user = auth.login(username, password, role);
                if (user != null) return user;
                System.out.println("Invalid username, password or role.");
            } catch (IllegalArgumentException e) {
                System.out.println(e.getMessage());
            } catch (SQLException e) {
                System.out.println("Check MySQL, database/schema.sql and the tagnex_phase2 URL in db.properties.");
            }
        }
    }

    public void manageOperators(User admin) {
        if (admin.getRole() != Role.ADMIN) return;
        while (true) {
            System.out.println("\n--- Employee Management ---");
            System.out.println("1. Register Operator");
            System.out.println("2. View Operators");
            System.out.println("0. Back");
            System.out.print("Enter your choice: ");
            String choice = scanner.nextLine().trim();
            try {
                switch (choice) {
                    case "0" -> { return; }
                    case "1" -> register(admin);
                    case "2" -> {
                        List<User> operators = auth.listOperators(admin);
                        if (operators.isEmpty()) System.out.println("No operators yet.");
                        for (User operator : operators) {
                            System.out.println(operator.getId() + " | " + operator.getUsername()
                                    + " | " + operator.getRole());
                        }
                    }
                    default -> System.out.println("Invalid choice.");
                }
            } catch (IllegalArgumentException e) {
                System.out.println(e.getMessage());
            } catch (SQLException e) {
                System.out.println("Could not access employee accounts. Check MySQL.");
            }
        }
    }

    private void register(User currentUser) throws SQLException {
        System.out.println("Local demo only. Passwords are stored as plain text. Use a dummy password.");
        System.out.print("New username: ");
        String username = scanner.nextLine();
        String password = readPassword("New password (8-128 characters): ");
        String confirm = readPassword("Confirm password: ");
        if (!password.equals(confirm)) {
            System.out.println("Passwords do not match.");
            return;
        }
        if (currentUser == null) {
            auth.registerAdmin(username, password);
            System.out.println("Admin registered. Choose Admin Login.");
        } else {
            auth.addOperator(currentUser, username, password);
            System.out.println("Operator registered.");
        }
    }

    private String readPassword(String prompt) {
        Console console = System.console();
        if (console != null) {
            char[] password = console.readPassword("%s", prompt);
            if (password == null) throw new NoSuchElementException();
            return new String(password);
        }
        System.out.print(prompt);
        return scanner.nextLine();
    }
}
