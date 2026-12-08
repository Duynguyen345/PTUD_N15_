package connectDB;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Cấp kết nối SQL Server theo cấu hình của ứng dụng JavaFX. */
public class ConnectDB {
    // CFG khai bao TRUOC INSTANCE: static khoi tao theo thu tu khai bao,
    // constructor cua INSTANCE can CFG da san sang.
    /** Cấu hình kết nối cơ sở dữ liệu. */
    private static final Properties CFG = new Properties();
    /** Đối tượng quản lý kết nối dùng chung. */
    private static final ConnectDB INSTANCE = new ConnectDB();
    /** Kết nối JDBC dùng để truy cập cơ sở dữ liệu. */
    private static Connection con;

    /** Khởi tạo connect db. */
    private ConnectDB() {
        try (InputStream is = ConnectDB.class.getResourceAsStream("/db.properties")) {
            if (is == null) {
                throw new RuntimeException(
                        "Thiếu file db.properties trong src/main/resources/ (copy từ db.properties.example).");
            }
            CFG.load(is);
        } catch (IOException ex) {
            throw new RuntimeException("Không đọc được db.properties: " + ex.getMessage(), ex);
        }
    }

    /** @return đối tượng quản lý kết nối dùng chung */
    public static ConnectDB getInstance() {
        return INSTANCE;
    }

    /**
     * Mở kết nối SQL Server theo cấu hình ứng dụng.
     * @return kết nối JDBC vừa mở
     */
    public Connection openConnection() throws SQLException {
        return DriverManager.getConnection(CFG.getProperty("db.url"), CFG.getProperty("db.user"), CFG.getProperty("db.password"));
    }

    /** Thiết lập kết nối dùng chung nếu chưa có kết nối đang mở. */
    public void connect() {
        try {
            if (con == null || con.isClosed()) {
                con = DriverManager.getConnection(
                        CFG.getProperty("db.url"),
                        CFG.getProperty("db.user"),
                        CFG.getProperty("db.password"));
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Không kết nối được SQL Server: " + ex.getMessage(), ex);
        }
    }

    /** @return kết nối đang dùng, được mở nếu cần */
    public Connection getConnection() {
        connect();
        return con;
    }
}
