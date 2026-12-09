package Trading_Database_Manager;

import java.sql.Connection;
import java.sql.DriverManager;
import io.github.cdimascio.dotenv.Dotenv;

public class DatabaseConnectionTest {

    public static void main(String[] args) {

        Dotenv dotenv = Dotenv.load();

        String url = dotenv.get("dbUrl");
        String username = dotenv.get("username");
        String password = dotenv.get("password");

        try {
            Connection connection = DriverManager.getConnection(
                    url, username, password
            );

            System.out.println("MySQL connection successful!");

            connection.close();

        } catch (Exception e) {
            System.out.println("MySQL connection failed!");
            e.printStackTrace();
        }
    }
}