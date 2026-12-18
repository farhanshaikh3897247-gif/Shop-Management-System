import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class ShopServer {

    public static void main(String[] args) throws Exception {

        HttpServer server = HttpServer.create(
                new InetSocketAddress(8080), 0);

        server.createContext("/api/products", ShopServer::handleProducts);
        server.createContext("/api/sales", ShopServer::handleSales);
        server.createContext("/api/customers", ShopServer::handleCustomers);
        server.createContext("/api/inventory", ShopServer::handleInventory);
        server.createContext("/api/login", ShopServer::handleLogin);


        


        server.setExecutor(null);
        server.start();

        System.out.println("Shop Server started!");
        System.out.println("Open: http://localhost:8080/api/products");
    }


    // ==============================
    // PRODUCT API
    // ==============================

    private static void handleProducts(HttpExchange exchange) throws IOException{

        try {

            addCorsHeaders(exchange);

            String method = exchange.getRequestMethod();

            // CORS preflight
            if (method.equalsIgnoreCase("OPTIONS")) {

                exchange.sendResponseHeaders(204, -1);
                exchange.close();

                return;
            }


            // ==============================
            // GET PRODUCTS
            // ==============================

            if (method.equalsIgnoreCase("GET")) {

                getProducts(exchange);

                return;
            }


            // ==============================
            // POST PRODUCT
            // ==============================

            if (method.equalsIgnoreCase("POST")) {

                addProduct(exchange);

                return;
            }


            // ==============================
            // PUT PRODUCT
            // ==============================

            if (method.equalsIgnoreCase("PUT")) {

                updateProduct(exchange);

                return;
            }


            // ==============================
            // DELETE PRODUCT
            // ==============================

            if (method.equalsIgnoreCase("DELETE")) {

                deleteProduct(exchange);

                return;
            }


            sendResponse(
                    exchange,
                    405,
                    "{\"error\":\"Method not allowed\"}"
            );


        } catch (Exception e) {

            e.printStackTrace();

            try {

                sendResponse(
                        exchange,
                        500,
                        "{\"error\":\"Server error\"}"
                );

            } catch (IOException ignored) {
            }
        }
    }


    // ==============================
    // GET PRODUCTS
    // ==============================

    private static void getProducts(HttpExchange exchange)
            throws Exception {

        Connection connection =
                DatabaseConnection.getConnection();

        String sql =
                "SELECT id, name, category, price, stock " +
                "FROM products ORDER BY id";

        PreparedStatement statement =
                connection.prepareStatement(sql);

        ResultSet result =
                statement.executeQuery();

        StringBuilder json =
                new StringBuilder("[");

        boolean first = true;

        while (result.next()) {

            if (!first) {
                json.append(",");
            }

            json.append("{");

            json.append("\"id\":")
                    .append(result.getInt("id"))
                    .append(",");

            json.append("\"name\":\"")
                    .append(escapeJson(result.getString("name")))
                    .append("\",");

            json.append("\"category\":\"")
                    .append(escapeJson(result.getString("category")))
                    .append("\",");

            json.append("\"price\":")
                    .append(result.getDouble("price"))
                    .append(",");

            json.append("\"stock\":")
                    .append(result.getInt("stock"));

            json.append("}");

            first = false;
        }

        json.append("]");

        result.close();
        statement.close();
        connection.close();

        sendResponse(
                exchange,
                200,
                json.toString()
        );
    }


    // ==============================
    // ADD PRODUCT
    // ==============================

    private static void addProduct(HttpExchange exchange)
            throws Exception {

        String body = readRequestBody(exchange);

        String name =
                getJsonString(body, "name");

        String category =
                getJsonString(body, "category");

        double price =
                getJsonDouble(body, "price");

        int stock =
                getJsonInt(body, "stock");


        String sql =
                "INSERT INTO products " +
                "(name, category, price, stock) " +
                "VALUES (?, ?, ?, ?) " +
                "RETURNING id";


        Connection connection =
                DatabaseConnection.getConnection();

        PreparedStatement statement =
                connection.prepareStatement(sql);

        statement.setString(1, name);
        statement.setString(2, category);
        statement.setDouble(3, price);
        statement.setInt(4, stock);

        ResultSet result =
                statement.executeQuery();

        int id = 0;

        if (result.next()) {
            id = result.getInt("id");
        }

        result.close();
        statement.close();
        connection.close();


        sendResponse(
                exchange,
                201,
                "{\"message\":\"Product added successfully\",\"id\":" + id + "}"
        );
    }


    // ==============================
    // UPDATE PRODUCT
    // ==============================

    private static void updateProduct(HttpExchange exchange)
            throws Exception {

        int id = getIdFromPath(exchange);

        String body = readRequestBody(exchange);

        String name =
                getJsonString(body, "name");

        String category =
                getJsonString(body, "category");

        double price =
                getJsonDouble(body, "price");

        int stock =
                getJsonInt(body, "stock");


        String sql =
                "UPDATE products SET " +
                "name = ?, category = ?, price = ?, stock = ? " +
                "WHERE id = ?";


        Connection connection =
                DatabaseConnection.getConnection();

        PreparedStatement statement =
                connection.prepareStatement(sql);

        statement.setString(1, name);
        statement.setString(2, category);
        statement.setDouble(3, price);
        statement.setInt(4, stock);
        statement.setInt(5, id);

        int rows =
                statement.executeUpdate();

        statement.close();
        connection.close();


        if (rows > 0) {

            sendResponse(
                    exchange,
                    200,
                    "{\"message\":\"Product updated successfully\"}"
            );

        } else {

            sendResponse(
                    exchange,
                    404,
                    "{\"error\":\"Product not found\"}"
            );
        }
    }


    // ==============================
    // DELETE PRODUCT
    // ==============================

    private static void deleteProduct(HttpExchange exchange)
        throws Exception {

    int id = getIdFromPath(exchange);

    String sql = "DELETE FROM products WHERE id = ?";

    try (Connection connection = DatabaseConnection.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {

        statement.setInt(1, id);

        int rows = statement.executeUpdate();

        if (rows > 0) {
            sendResponse(
                    exchange,
                    200,
                    "{\"message\":\"Product deleted successfully\"}"
            );
        } else {
            sendResponse(
                    exchange,
                    404,
                    "{\"error\":\"Product not found\"}"
            );
        }

    } catch (org.postgresql.util.PSQLException e) {

        if ("23503".equals(e.getSQLState())) {
            sendResponse(
                    exchange,
                    409,
                    "{\"error\":\"This product is linked to existing sales and cannot be deleted. Update its stock to 0 instead.\"}"
            );
        } else {
            throw e;
        }
    }
}


    // ==============================
    // READ REQUEST BODY
    // ==============================

    private static String readRequestBody(
            HttpExchange exchange) throws IOException {

        InputStream input =
                exchange.getRequestBody();

        return new String(
                input.readAllBytes(),
                StandardCharsets.UTF_8
        );
    }


    // ==============================
    // GET JSON STRING
    // ==============================

    private static String getJsonString(
            String json,
            String key) {

        String search =
                "\"" + key + "\":\"";

        int start =
                json.indexOf(search);

        if (start == -1) {
            return "";
        }

        start += search.length();

        int end =
                json.indexOf("\"", start);

        if (end == -1) {
            return "";
        }

        return json.substring(start, end);
    }


    // ==============================
    // GET JSON DOUBLE
    // ==============================

    private static double getJsonDouble(
            String json,
            String key) {

        String value =
                getJsonNumber(json, key);

        return Double.parseDouble(value);
    }


    // ==============================
    // GET JSON INT
    // ==============================

    private static int getJsonInt(
            String json,
            String key) {

        String value =
                getJsonNumber(json, key);

        return Integer.parseInt(value);
    }


    // ==============================
    // GET JSON NUMBER
    // ==============================

    private static String getJsonNumber(
            String json,
            String key) {

        String search =
                "\"" + key + "\":";

        int start =
                json.indexOf(search);

        if (start == -1) {
            return "0";
        }

        start += search.length();

        int end = start;

        while (
                end < json.length()
                &&
                (
                    Character.isDigit(json.charAt(end))
                    ||
                    json.charAt(end) == '.'
                    ||
                    json.charAt(end) == '-'
                )
        ) {

            end++;
        }

        return json.substring(start, end);
    }


    // ==============================
    // GET ID FROM URL
    // ==============================

    private static int getIdFromPath(
            HttpExchange exchange) {

        String path =
                exchange.getRequestURI().getPath();

        String[] parts =
                path.split("/");

        return Integer.parseInt(
                parts[parts.length - 1]
        );
    }


    // ==============================
    // ESCAPE JSON
    // ==============================

    private static String escapeJson(
            String text) {

        if (text == null) {
            return "";
        }

        return text
                .replace("\\", "\\\\")
                .replace("\"", "\\\"");
    }


    // ==============================
    // CORS
    // ==============================

    private static void addCorsHeaders(
            HttpExchange exchange) {

        exchange.getResponseHeaders()
                .set(
                    "Access-Control-Allow-Origin",
                    "*"
                );

        exchange.getResponseHeaders()
                .set(
                    "Access-Control-Allow-Methods",
                    "GET, POST, PUT, DELETE, OPTIONS"
                );

        exchange.getResponseHeaders()
                .set(
                    "Access-Control-Allow-Headers",
                    "Content-Type"
                );
    }

// ==============================
// SALES API
// ==============================

private static void handleSales(HttpExchange exchange) {

    try {

        addCorsHeaders(exchange);

        String method = exchange.getRequestMethod();


        // CORS preflight
        if (method.equalsIgnoreCase("OPTIONS")) {

            exchange.sendResponseHeaders(204, -1);
            exchange.close();

            return;
        }


        // ==============================
        // GET SALES
        // ==============================

        if (method.equalsIgnoreCase("GET")) {

            getSales(exchange);

            return;
        }


        // ==============================
        // POST SALE
        // ==============================

        if (method.equalsIgnoreCase("POST")) {

            addSale(exchange);

            return;
        }


        // ==============================
        // PUT SALE
        // ==============================

        if (method.equalsIgnoreCase("PUT")) {

            updateSale(exchange);

            return;
        }


        // ==============================
        // DELETE SALE
        // ==============================

        if (method.equalsIgnoreCase("DELETE")) {

            deleteSale(exchange);

            return;
        }


        sendResponse(
                exchange,
                405,
                "{\"error\":\"Method not allowed\"}"
        );


    } catch (Exception e) {

        e.printStackTrace();

        try {

            sendResponse(
                    exchange,
                    500,
                    "{\"error\":\"Sales server error\"}"
            );

        } catch (IOException ignored) {
        }
    }
}


// ==============================
// GET SALES
// ==============================

private static void getSales(HttpExchange exchange)
        throws Exception {

    String sql =
            "SELECT s.id, s.product_id, " +
            "p.name AS product_name, " +
            "s.customer_id, s.quantity, " +
            "s.total, s.sale_date " +
            "FROM sales s " +
            "LEFT JOIN products p " +
            "ON s.product_id = p.id " +
            "ORDER BY s.id";


    Connection connection =
            DatabaseConnection.getConnection();

    PreparedStatement statement =
            connection.prepareStatement(sql);

    ResultSet result =
            statement.executeQuery();


    StringBuilder json =
            new StringBuilder("[");

    boolean first = true;


    while (result.next()) {

        if (!first) {
            json.append(",");
        }


        json.append("{");


        json.append("\"id\":")
                .append(result.getInt("id"))
                .append(",");


        json.append("\"product_id\":");

        if (result.getObject("product_id") == null) {

            json.append("null");

        } else {

            json.append(result.getInt("product_id"));
        }

        json.append(",");


        json.append("\"product\":\"")
                .append(
                    escapeJson(
                        result.getString("product_name")
                    )
                )
                .append("\",");


        json.append("\"quantity\":")
                .append(result.getInt("quantity"))
                .append(",");


        json.append("\"total\":")
                .append(result.getDouble("total"))
                .append(",");


        json.append("\"customer_id\":");

        if (result.getObject("customer_id") == null) {

            json.append("null");

        } else {

            json.append(result.getInt("customer_id"));
        }


        json.append("}");


        first = false;
    }


    json.append("]");


    result.close();
    statement.close();
    connection.close();


    sendResponse(
            exchange,
            200,
            json.toString()
    );
}


// ==============================
// ADD SALE
// ==============================

private static void addSale(HttpExchange exchange)
        throws Exception {

    String body =
            readRequestBody(exchange);


    String product =
            getJsonString(body, "product");


    int quantity =
            getJsonInt(body, "quantity");


    double price =
            getJsonDouble(body, "price");


    double total =
            quantity * price;


    // Find product ID
    String productSql =
            "SELECT id FROM products " +
            "WHERE name = ? LIMIT 1";


    Connection connection =
            DatabaseConnection.getConnection();


    PreparedStatement productStatement =
            connection.prepareStatement(productSql);


    productStatement.setString(1, product);


    ResultSet productResult =
            productStatement.executeQuery();


    Integer productId = null;


    if (productResult.next()) {

        productId =
                productResult.getInt("id");
    }


    productResult.close();
    productStatement.close();


    if (productId == null) {

        connection.close();

        sendResponse(
                exchange,
                404,
                "{\"error\":\"Product not found\"}"
        );

        return;
    }


    String sql =
            "INSERT INTO sales " +
            "(product_id, quantity, total, sale_date) " +
            "VALUES (?, ?, ?, CURRENT_TIMESTAMP)";


    PreparedStatement statement =
            connection.prepareStatement(sql);


    statement.setInt(1, productId);

    statement.setInt(2, quantity);

    statement.setDouble(3, total);


    statement.executeUpdate();


    statement.close();
    connection.close();


    sendResponse(
            exchange,
            201,
            "{\"message\":\"Sale added successfully\"}"
    );
}


// ==============================
// UPDATE SALE
// ==============================

private static void updateSale(HttpExchange exchange)
        throws Exception {

    int id =
            getIdFromPath(exchange);


    String body =
            readRequestBody(exchange);


    String product =
            getJsonString(body, "product");


    int quantity =
            getJsonInt(body, "quantity");


    double price =
            getJsonDouble(body, "price");


    double total =
            quantity * price;


    Connection connection =
            DatabaseConnection.getConnection();


    // Find product ID

    String productSql =
            "SELECT id FROM products " +
            "WHERE name = ? LIMIT 1";


    PreparedStatement productStatement =
            connection.prepareStatement(productSql);


    productStatement.setString(1, product);


    ResultSet productResult =
            productStatement.executeQuery();


    Integer productId = null;


    if (productResult.next()) {

        productId =
                productResult.getInt("id");
    }


    productResult.close();
    productStatement.close();


    if (productId == null) {

        connection.close();

        sendResponse(
                exchange,
                404,
                "{\"error\":\"Product not found\"}"
        );

        return;
    }


    String sql =
            "UPDATE sales SET " +
            "product_id = ?, " +
            "quantity = ?, " +
            "total = ? " +
            "WHERE id = ?";


    PreparedStatement statement =
            connection.prepareStatement(sql);


    statement.setInt(1, productId);

    statement.setInt(2, quantity);

    statement.setDouble(3, total);

    statement.setInt(4, id);


    int rows =
            statement.executeUpdate();


    statement.close();
    connection.close();


    if (rows > 0) {

        sendResponse(
                exchange,
                200,
                "{\"message\":\"Sale updated successfully\"}"
        );

    } else {

        sendResponse(
                exchange,
                404,
                "{\"error\":\"Sale not found\"}"
        );
    }
}


// ==============================
// DELETE SALE
// ==============================

private static void deleteSale(HttpExchange exchange)
        throws Exception {

    int id =
            getIdFromPath(exchange);


    String sql =
            "DELETE FROM sales WHERE id = ?";


    Connection connection =
            DatabaseConnection.getConnection();


    PreparedStatement statement =
            connection.prepareStatement(sql);


    statement.setInt(1, id);


    int rows =
            statement.executeUpdate();


    statement.close();
    connection.close();


    if (rows > 0) {

        sendResponse(
                exchange,
                200,
                "{\"message\":\"Sale deleted successfully\"}"
        );

    } else {

        sendResponse(
                exchange,
                404,
                "{\"error\":\"Sale not found\"}"
        );
    }
}


// ==============================
// CUSTOMERS API
// ==============================

private static void handleCustomers(HttpExchange exchange) {

    try {

        addCorsHeaders(exchange);

        String method = exchange.getRequestMethod();

        if (method.equalsIgnoreCase("OPTIONS")) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }

        if (method.equalsIgnoreCase("GET")) {
            getCustomers(exchange);
            return;
        }

        if (method.equalsIgnoreCase("POST")) {
            addCustomer(exchange);
            return;
        }

        if (method.equalsIgnoreCase("PUT")) {
            updateCustomer(exchange);
            return;
        }

        if (method.equalsIgnoreCase("DELETE")) {
            deleteCustomer(exchange);
            return;
        }

        sendResponse(
                exchange,
                405,
                "{\"error\":\"Method not allowed\"}"
        );

    } catch (Exception e) {

        e.printStackTrace();

        try {
            sendResponse(
                    exchange,
                    500,
                    "{\"error\":\"Customer server error\"}"
            );
        } catch (IOException ignored) {
        }
    }
}


// ==============================
// GET CUSTOMERS
// ==============================

private static void getCustomers(HttpExchange exchange)
        throws Exception {

    String sql =
            "SELECT id, name, phone, email, address " +
            "FROM customers ORDER BY id";

    Connection connection =
            DatabaseConnection.getConnection();

    PreparedStatement statement =
            connection.prepareStatement(sql);

    ResultSet result =
            statement.executeQuery();

    StringBuilder json =
            new StringBuilder("[");

    boolean first = true;

    while (result.next()) {

        if (!first) {
            json.append(",");
        }

        json.append("{");

        json.append("\"id\":")
                .append(result.getInt("id"))
                .append(",");

        json.append("\"name\":\"")
                .append(
                    escapeJson(
                        result.getString("name")
                    )
                )
                .append("\",");

        json.append("\"phone\":\"")
                .append(
                    escapeJson(
                        result.getString("phone")
                    )
                )
                .append("\",");

        json.append("\"email\":\"")
                .append(
                    escapeJson(
                        result.getString("email")
                    )
                )
                .append("\",");

        json.append("\"address\":\"")
                .append(
                    escapeJson(
                        result.getString("address")
                    )
                )
                .append("\"");

        json.append("}");

        first = false;
    }

    json.append("]");

    result.close();
    statement.close();
    connection.close();

    sendResponse(
            exchange,
            200,
            json.toString()
    );
}


// ==============================
// ADD CUSTOMER
// ==============================

private static void addCustomer(HttpExchange exchange)
        throws Exception {

    String body =
            readRequestBody(exchange);

    String name =
            getJsonString(body, "name");

    String phone =
            getJsonString(body, "phone");

    String email =
            getJsonString(body, "email");

    String address =
            getJsonString(body, "address");

    String sql =
            "INSERT INTO customers " +
            "(name, phone, email, address) " +
            "VALUES (?, ?, ?, ?)";

    Connection connection =
            DatabaseConnection.getConnection();

    PreparedStatement statement =
            connection.prepareStatement(sql);

    statement.setString(1, name);
    statement.setString(2, phone);
    statement.setString(3, email);
    statement.setString(4, address);

    statement.executeUpdate();

    statement.close();
    connection.close();

    sendResponse(
            exchange,
            201,
            "{\"message\":\"Customer added successfully\"}"
    );
}


// ==============================
// UPDATE CUSTOMER
// ==============================

private static void updateCustomer(HttpExchange exchange)
        throws Exception {

    int id =
            getIdFromPath(exchange);

    String body =
            readRequestBody(exchange);

    String name =
            getJsonString(body, "name");

    String phone =
            getJsonString(body, "phone");

    String email =
            getJsonString(body, "email");

    String address =
            getJsonString(body, "address");

    String sql =
            "UPDATE customers SET " +
            "name = ?, " +
            "phone = ?, " +
            "email = ?, " +
            "address = ? " +
            "WHERE id = ?";

    Connection connection =
            DatabaseConnection.getConnection();

    PreparedStatement statement =
            connection.prepareStatement(sql);

    statement.setString(1, name);
    statement.setString(2, phone);
    statement.setString(3, email);
    statement.setString(4, address);
    statement.setInt(5, id);

    int rows =
            statement.executeUpdate();

    statement.close();
    connection.close();

    if (rows > 0) {

        sendResponse(
                exchange,
                200,
                "{\"message\":\"Customer updated successfully\"}"
        );

    } else {

        sendResponse(
                exchange,
                404,
                "{\"error\":\"Customer not found\"}"
        );
    }
}


// ==============================
// DELETE CUSTOMER
// ==============================

private static void deleteCustomer(HttpExchange exchange)
        throws Exception {

    int id =
            getIdFromPath(exchange);

    String sql =
            "DELETE FROM customers WHERE id = ?";

    Connection connection =
            DatabaseConnection.getConnection();

    PreparedStatement statement =
            connection.prepareStatement(sql);

    statement.setInt(1, id);

    int rows =
            statement.executeUpdate();

    statement.close();
    connection.close();

    if (rows > 0) {

        sendResponse(
                exchange,
                200,
                "{\"message\":\"Customer deleted successfully\"}"
        );

    } else {

        sendResponse(
                exchange,
                404,
                "{\"error\":\"Customer not found\"}"
        );
    }
}
    // ==============================
    // SEND RESPONSE
    // ==============================

    private static void sendResponse(
            HttpExchange exchange,
            int statusCode,
            String response) throws IOException {

        exchange.getResponseHeaders()
                .set(
                    "Content-Type",
                    "application/json"
                );

        byte[] bytes =
                response.getBytes(
                        StandardCharsets.UTF_8
                );

        exchange.sendResponseHeaders(
                statusCode,
                bytes.length
        );

        OutputStream output =
                exchange.getResponseBody();

        output.write(bytes);

        output.close();
    }



    private static void handleInventory(HttpExchange exchange) {

    try {

        if (!exchange.getRequestMethod().equals("GET")) {
            sendResponse(exchange, 405, "Method Not Allowed");
            return;
        }

        String sql =
                "SELECT id, name, category, price, stock " +
                "FROM products ORDER BY id";

        Connection connection =
                DatabaseConnection.getConnection();

        PreparedStatement statement =
                connection.prepareStatement(sql);

        ResultSet result =
                statement.executeQuery();

        StringBuilder json =
                new StringBuilder("[");

        boolean first = true;

        while (result.next()) {

            if (!first) {
                json.append(",");
            }

            int stock = result.getInt("stock");

            String status;

            if (stock == 0) {
                status = "Out of Stock";
            } else if (stock <= 10) {
                status = "Low Stock";
            } else {
                status = "In Stock";
            }

            json.append("{");

            json.append("\"id\":")
                    .append(result.getInt("id"))
                    .append(",");

            json.append("\"name\":\"")
                    .append(escapeJson(result.getString("name")))
                    .append("\",");

            json.append("\"category\":\"")
                    .append(escapeJson(result.getString("category")))
                    .append("\",");

            json.append("\"price\":")
                    .append(result.getDouble("price"))
                    .append(",");

            json.append("\"stock\":")
                    .append(stock)
                    .append(",");

            json.append("\"status\":\"")
                    .append(status)
                    .append("\"");

            json.append("}");

            first = false;
        }

        json.append("]");

    result.close();
    statement.close();
    connection.close();

    sendResponse(
            exchange,
            200,
            json.toString()
    );

} catch (Exception e) {

    e.printStackTrace();

    try {
        sendResponse(
                exchange,
                500,
                "Inventory server error"
        );
    } catch (IOException ex) {
        ex.printStackTrace();
    }
}

}

// ==============================
// ADMIN LOGIN
// ==============================

private static void handleLogin(HttpExchange exchange)
throws IOException {

try {
    addCorsHeaders(exchange);

    String method = exchange.getRequestMethod();

    // Handle browser preflight request
    if (method.equalsIgnoreCase("OPTIONS")) {
        exchange.sendResponseHeaders(204, -1);
        exchange.close();
        return;
    }

    if (!method.equalsIgnoreCase("POST")) {
        sendResponse(
                exchange,
                405,
                "{\"success\":false,\"message\":\"Method not allowed\"}"
        );
        return;
    }

    // Read login form data
    String body = readRequestBody(exchange);

    String username = getJsonString(body, "username");
    String password = getJsonString(body, "password");

    if (username.isEmpty() || password.isEmpty()) {
        sendResponse(
                exchange,
                400,
                "{\"success\":false,\"message\":\"Enter username and password\"}"
        );
        return;
    }

    // Check credentials in PostgreSQL
    String sql =
            "SELECT id FROM admin WHERE username = ? AND password = ?";

    try (
            Connection connection = DatabaseConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)
    ) {
        statement.setString(1, username);
        statement.setString(2, password);

        try (ResultSet result = statement.executeQuery()) {

            if (result.next()) {
                sendResponse(
                        exchange,
                        200,
                        "{\"success\":true,\"message\":\"Login successful\"}"
                );
            } else {
                sendResponse(
                        exchange,
                        401,
                        "{\"success\":false,\"message\":\"Invalid username or password\"}"
                );
            }
        }
    }

} catch (Exception e) {
    e.printStackTrace();

    try {
        sendResponse(
                exchange,
                500,
                "{\"success\":false,\"message\":\"Login server error\"}"
        );
    } catch (IOException ignored) {
    }
}

}


}
