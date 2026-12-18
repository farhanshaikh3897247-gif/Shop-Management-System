import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

public class TestDatabase {

    public static void main(String[] args) {

        try {
            Connection connection = DatabaseConnection.getConnection();

            if (connection != null) {

                System.out.println("Connected to shop_management database!");

                Statement statement = connection.createStatement();

                ResultSet result = statement.executeQuery(
                    "SELECT table_name FROM information_schema.tables " +
                    "WHERE table_schema = 'public' " +
                    "ORDER BY table_name"
                );

                System.out.println("\nTables in database:");

                while (result.next()) {
                    System.out.println(result.getString("table_name"));
                }

                result.close();
                statement.close();
                connection.close();
            }

        } catch (Exception e) {
            System.out.println("Error occurred!");
            e.printStackTrace();
        }
    }
}