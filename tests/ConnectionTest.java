import database.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ConnectionTest {
    public static void main(String[] args) throws SQLException {
        String query = "SELECT DATABASE() AS db_name";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(query);
             ResultSet resultSet = preparedStatement.executeQuery()) {

            if (!resultSet.next() || resultSet.getString("db_name") == null) {
                throw new SQLException("Select a database in db.url.");
            }
            System.out.println("Connected to " + resultSet.getString("db_name"));
        }
    }
}
