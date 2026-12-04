package dao;

import connectDB.ConnectDB;
import java.sql.*;
import java.util.*;

/** Mỗi giao dịch quầy dùng một kết nối riêng, kể cả khi tìm bệnh nhân chạy nền. */
public final class Sql {
    private Sql() {}
    public interface Work<T> { T run(Connection c) throws SQLException; }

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

    public static int update(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement p = prepare(c, sql, args)) { return p.executeUpdate(); }
    }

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

    public record Grid(List<String> columns, List<List<String>> rows) {}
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

    public static Grid read(String sql, Object... args) {
        return transaction(c -> query(c,sql,args));
    }

    public static String one(Connection c, String sql, Object... args) throws SQLException {
        var rows = query(c,sql,args).rows();
        return rows.isEmpty() ? null : rows.getFirst().getFirst();
    }
}
