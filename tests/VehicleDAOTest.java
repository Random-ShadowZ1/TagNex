import dao.OwnerDAO;
import dao.VehicleDAO;
import database.DBConnection;
import java.sql.Connection;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.UUID;
import model.Bus;
import model.Car;
import model.Truck;
import model.Vehicle;

public class VehicleDAOTest {
    public static void main(String[] args) throws Exception {
        VehicleDAO vehicles = new VehicleDAO();
        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                String owner = new OwnerDAO().save(connection, "Test owner").getOwnerId();
                String id = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
                Vehicle[] sample = {new Car("C" + id, owner), new Bus("B" + id, owner),
                        new Truck("T" + id, owner)};
                for (Vehicle vehicle : sample) {
                    vehicles.save(connection, vehicle);
                    Vehicle found = vehicles.findByRegistration(connection, vehicle.getRegistrationNumber());
                    if (found == null || found.getClass() != vehicle.getClass()
                            || !owner.equals(found.getOwnerId())) {
                        throw new AssertionError("Vehicle mapping failed.");
                    }
                }
                try {
                    vehicles.save(connection, sample[0]);
                    throw new AssertionError("Duplicate registration accepted.");
                } catch (SQLIntegrityConstraintViolationException e) {
                    if (e.getErrorCode() != 1062) {
                        throw e;
                    }
                }
            } finally {
                connection.rollback();
            }
            System.out.println("VehicleDAO passed.");
        }
    }
}
