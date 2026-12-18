import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class ProductBackend {

    // ADD PRODUCT
    public static void addProduct(String name, String category, double price, int stock) {

        String sql = "INSERT INTO products (name, category, price, stock) VALUES (?, ?, ?, ?)";

        try {
            Connection connection = DatabaseConnection.getConnection();

            PreparedStatement statement = connection.prepareStatement(sql);

            statement.setString(1, name);
            statement.setString(2, category);
            statement.setDouble(3, price);
            statement.setInt(4, stock);

            statement.executeUpdate();

            System.out.println("Product added successfully!");

            statement.close();
            connection.close();

        } catch (Exception e) {
            System.out.println("Error adding product!");
            e.printStackTrace();
        }
    }


    // DISPLAY PRODUCTS
    public static void displayProducts() {

        String sql = "SELECT id, name, category, price, stock FROM products ORDER BY id";

        try {
            Connection connection = DatabaseConnection.getConnection();

            PreparedStatement statement = connection.prepareStatement(sql);

            ResultSet result = statement.executeQuery();

            System.out.println("\n===== PRODUCTS =====");

            while (result.next()) {

                System.out.println(
                    "ID: " + result.getInt("id") +
                    " | Name: " + result.getString("name") +
                    " | Category: " + result.getString("category") +
                    " | Price: ₹" + result.getDouble("price") +
                    " | Stock: " + result.getInt("stock")
                );
            }

            result.close();
            statement.close();
            connection.close();

        } catch (Exception e) {
            System.out.println("Error displaying products!");
            e.printStackTrace();
        }
    }


    // TEST
    public static void main(String[] args) {

        System.out.println("Product Backend Started!");

        addProduct("Test Product", "General", 100, 10);

        displayProducts();
    }
}