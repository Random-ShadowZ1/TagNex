import dao.UserDAO;
import database.DBConnection;
import java.sql.Connection;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.UUID;
import model.Role;
import model.User;

public class UserDAOTest {
    public static void main(String[] args) throws Exception {
        UserDAO users = new UserDAO();
        String name = UUID.randomUUID().toString();
        String password = "DemoOnly8";
        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                if (!users.adminExists(connection)) {
                    users.save(connection, name, password, Role.ADMIN);
                }
                expectDuplicate(users, connection, name + "admin", Role.ADMIN);

                int before = users.findOperators(connection).size();
                users.save(connection, name + "1", password, Role.OPERATOR);
                users.save(connection, name + "2", password, Role.OPERATOR);
                expectDuplicate(users, connection, name + "1", Role.OPERATOR);
                if (users.findOperators(connection).size() != before + 2) {
                    throw new AssertionError("Expected two more operators.");
                }

                User operator = users.login(connection, name + "1", password, Role.OPERATOR);
                if (operator == null || operator.getRole() != Role.OPERATOR
                        || users.login(connection, name + "1", password, Role.ADMIN) != null
                        || users.login(connection, name + "1", "demoonly8", Role.OPERATOR) != null
                        || users.login(connection, name + "1", password + " ", Role.OPERATOR) != null) {
                    throw new AssertionError("Check login credentials and role.");
                }
            } finally {
                connection.rollback();
            }
            if (users.login(connection, name + "1", password, Role.OPERATOR) != null) {
                throw new AssertionError("Rollback failed.");
            }
        }
        System.out.println("UserDAO passed.");
    }

    private static void expectDuplicate(UserDAO users, Connection connection,
                                        String username, Role role) throws Exception {
        try {
            users.save(connection, username, "DemoOnly8", role);
            throw new AssertionError("Duplicate admin or username accepted.");
        } catch (SQLIntegrityConstraintViolationException expected) {
            // MySQL rejected the duplicate.
        }
    }
}
