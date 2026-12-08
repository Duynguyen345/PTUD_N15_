package dao;

import connectDB.ConnectDB;
import java.sql.*;
import java.util.*;

/** Mỗi giao dịch quầy dùng một kết nối riêng, kể cả khi tìm bệnh nhân chạy nền. */
public final class Sql {
    /** Dùng lớp qua các thành viên tĩnh. */
    private Sql() {}
    /**
     * Tác vụ JDBC sử dụng kết nối do giao dịch cấp.
     * @param <T> kiểu kết quả của tác vụ JDBC
     */
    public interface Work<T> { 
        /**
         * Thực hiện phần việc của giao dịch trên kết nối được cấp.
         * @param c kết nối JDBC đang dùng
         * @return kết quả do tác vụ cung cấp
         */
        T run(Connection c) throws SQLException; }

    /**
     * Chạy tác vụ trên một kết nối, xác nhận khi thành công và hoàn tác khi lỗi.
     * @param <T> kiểu kết quả của tác vụ JDBC
     * @param work tác vụ trong giao dịch
     * @return kết quả của tác vụ sau khi giao dịch đã xác nhận
     */
    public static <T> T transaction(Work<T> work) {
        try (Connection c = ConnectDB.getInstance().openConnection()) {
            c.setAutoCommit(false);
            try {
                T value = work.run(c);
                c.commit();
                return value;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Lỗi lưu dữ liệu: " + e.getMessage(), e);
        }
    }

    /**
     * Thi hành lệnh cập nhật có tham số và đếm số dòng bị ảnh hưởng.
     * @param c kết nối JDBC đang dùng
     * @param sql câu lệnh SQL
     * @param args các giá trị gắn vào tham số của câu lệnh SQL
     * @return số dòng bị tác động
     */
    public static int update(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement p = prepare(c, sql, args)) { return p.executeUpdate(); }
    }

    /**
     * Tạo câu lệnh JDBC và gắn giá trị theo thứ tự tham số.
     * @param c kết nối JDBC đang dùng
     * @param sql câu lệnh SQL
     * @param args các giá trị gắn vào tham số của câu lệnh SQL
     * @return câu lệnh đã gắn tham số
     */
    private static PreparedStatement prepare(Connection c, String sql, Object... args) throws SQLException {
        PreparedStatement p = c.prepareStatement(sql);
        try {
            for (int i=0; i<args.length; i++) p.setObject(i+1, args[i]);
            return p;
        } catch (SQLException e) {
            p.close();
            throw e;
        }
    }

    /**
     * Kết quả truy vấn dạng bảng, giữ tên cột theo thứ tự của từng dòng.
     * @param columns các cột
     * @param rows các dòng dữ liệu
     */
    public record Grid(List<String> columns, List<List<String>> rows) {}
    /**
     * Đọc tên cột và các dòng kết quả của câu truy vấn.
     * @param c kết nối JDBC đang dùng
     * @param sql câu lệnh SQL
     * @param args các giá trị gắn vào tham số của câu lệnh SQL
     * @return tên cột và các dòng đọc được
     */
    public static Grid query(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement p=prepare(c,sql,args); ResultSet rs=p.executeQuery()) {
            var cols = new ArrayList<String>();
            for (int i=1;i<=rs.getMetaData().getColumnCount();i++) cols.add(rs.getMetaData().getColumnLabel(i));
            var rows = new ArrayList<List<String>>();
            while (rs.next()) {
                var row = new ArrayList<String>();
                for (int i=1;i<=cols.size();i++) row.add(Objects.toString(rs.getString(i),""));
                rows.add(row);
            }
            return new Grid(cols,rows);
        }
    }

    /**
     * Chạy truy vấn đọc trên kết nối do tầng dữ liệu quản lý.
     * @param sql câu lệnh SQL
     * @param args các giá trị gắn vào tham số của câu lệnh SQL
     * @return bảng kết quả gồm tên cột và các dòng dữ liệu
     */
    public static Grid read(String sql, Object... args) {
        return transaction(c -> query(c,sql,args));
    }

    /**
     * Lấy giá trị cột đầu của dòng đầu tiên, trả về null nếu không có dòng.
     * @param c kết nối JDBC đang dùng
     * @param sql câu lệnh SQL
     * @param args các giá trị gắn vào tham số của câu lệnh SQL
     * @return giá trị đầu tiên hoặc null nếu truy vấn không có dòng
     */
    public static String one(Connection c, String sql, Object... args) throws SQLException {
        var rows = query(c,sql,args).rows();
        return rows.isEmpty() ? null : rows.getFirst().getFirst();
    }
}
