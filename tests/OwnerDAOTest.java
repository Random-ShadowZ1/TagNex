import dao.OwnerDAO;
import database.DBConnection;
import java.sql.Connection;
import model.Owner;

public class OwnerDAOTest {
    public static void main(String[] args) throws Exception {
        OwnerDAO owners = new OwnerDAO();
        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            Owner saved;
            try {
                saved = owners.save(connection, "Sam O'Neil");
                Owner found = owners.findById(connection, saved.getOwnerId().toLowerCase());
                if (found == null || !saved.getName().equals(found.getName())) {
                    throw new AssertionError("Owner did not round-trip.");
                }
                if (owners.findById(connection, "OWN-1 OR 1=1") != null) {
                    throw new AssertionError("Invalid ID accepted.");
                }
            } finally {
                connection.rollback();
            }
            if (owners.findById(connection, saved.getOwnerId()) != null) {
                throw new AssertionError("Rollback failed.");
            }
            System.out.println("OwnerDAO passed.");
        }
    }
}
