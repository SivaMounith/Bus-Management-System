import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class connect {
     private static final String URL = "jdbc:mysql://localhost:3306/pit";
     private static final String USER = "root";
     private static final String PASSWORD = "mounith@2006";

     public static void main(String[] args) {
         try (Connection connection = DriverManager.getConnection(URL, USER, PASSWORD)) {
             if (connection != null) {
                                 System.out.println("Connected to the database successfully!");
             }
         } catch (SQLException e) {
             System.err.println("Database connection failed!");e.printStackTrace();
         }
     }
 }