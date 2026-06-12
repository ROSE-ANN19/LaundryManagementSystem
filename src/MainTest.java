import java.sql.Connection;

public class MainTest {
    public static void main(String[] args) {
        Connection conn = DBConnection.getConnection();
        if (conn != null) {
            System.out.println("✅ Database Connected!");
        } else {
            System.out.println("❌ Failed to connect.");
        }
    }
}
