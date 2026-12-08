package connect;

import java.sql.Connection;
import java.sql.SQLException;

/** Cấp kết nối JDBC cho các lớp truy cập dữ liệu. */
@FunctionalInterface
public interface NguonKetNoi {
    /**
     * Mở kết nối.
     * @return kết nối JDBC đang dùng
     */
    Connection moKetNoi() throws SQLException;
}
