package uni;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DBConnection {

    private static final String DEFAULT_URL
            = "jdbc:mysql://localhost:3306/university?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "presido";

    private DBConnection() {
    }

    public static Connection getConnection() throws SQLException {
        String url = System.getProperty("db.url",
                System.getenv().getOrDefault("SUPABASE_DB_URL",
                        System.getenv().getOrDefault("DB_URL", DEFAULT_URL)));
        String user = System.getProperty("db.user",
                System.getenv().getOrDefault("SUPABASE_DB_USER",
                        System.getenv().getOrDefault("DB_USER", DEFAULT_USER)));
        String password = System.getProperty("db.password",
                System.getenv().getOrDefault("SUPABASE_DB_PASSWORD",
                        System.getenv().getOrDefault("DB_PASSWORD", DEFAULT_PASSWORD)));

        String driver;
        if (url.startsWith("jdbc:postgresql")) {
            driver = "org.postgresql.Driver";
        } else {
            driver = "com.mysql.cj.jdbc.Driver";
        }

        try {
            Class.forName(driver);
        } catch (ClassNotFoundException e) {
            throw new SQLException("JDBC driver not found: " + driver
                    + ". Add the corresponding driver jar to lib/.", e);
        }

        return DriverManager.getConnection(url, user, password);
    }
}
