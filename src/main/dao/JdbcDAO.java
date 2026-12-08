package dao;

import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import connect.NguonKetNoi;

/** Hạ tầng JDBC dùng chung: kết nối, truy vấn, giao dịch và sinh mã. */
public abstract class JdbcDAO {
    /** Nguồn cấp kết nối đến cơ sở dữ liệu. */
    private final NguonKetNoi nguonKetNoi;

    /**
     * Gắn nguồn kết nối dùng cho các truy vấn JDBC.
     * @param nguonKetNoi nguồn cấp kết nối JDBC
     */
    protected JdbcDAO(NguonKetNoi nguonKetNoi) {
        this.nguonKetNoi = nguonKetNoi;
    }

    /**
     * Thao tác đọc hoặc ghi chạy trên một kết nối JDBC.
     * @param <T> kiểu kết quả của tác vụ JDBC
     */
    @FunctionalInterface
    protected interface TacVuCSDL<T> {
        /**
         * Thực hiện phần việc JDBC trên kết nối được cấp.
         * @param ketNoi kết nối JDBC đang dùng
         * @return kết quả do tác vụ cung cấp
         */
        T execute(Connection ketNoi) throws SQLException;
    }

    /**
     * Chuyển dòng hiện tại của kết quả truy vấn thành đối tượng.
     * @param <T> kiểu đối tượng đọc từ một dòng kết quả
     */
    @FunctionalInterface
    protected interface AnhXaDuLieu<T> {
        /**
         * Chuyển dòng kết quả hiện tại thành giá trị do tác vụ cung cấp.
         * @param ketQua dòng hiện tại của kết quả truy vấn
         * @return kết quả do tác vụ cung cấp
         */
        T map(ResultSet ketQua) throws SQLException;
    }

    /**
     * Thực hiện tác vụ đọc và trả dữ liệu cho lớp gọi.
     * @param <T> kiểu kết quả của tác vụ JDBC
     * @param tacVu công việc cần thực hiện
     * @return kết quả do tác vụ cung cấp
     */
    protected <T> T docDuLieu(TacVuCSDL<T> tacVu) {
        try (Connection ketNoi = nguonKetNoi.moKetNoi()) {
            return tacVu.execute(ketNoi);
        } catch (SQLException loi) {
            throw chuyenLoiSQL(loi);
        }
    }

    /**
     * Chạy tác vụ ghi, xác nhận hoặc hoàn tác trên cùng kết nối.
     * @param <T> kiểu kết quả của tác vụ JDBC
     * @param tacVu công việc cần thực hiện
     * @return kết quả của tác vụ sau khi xác nhận giao dịch
     */
    protected <T> T thucHienGiaoDich(TacVuCSDL<T> tacVu) {
        return docDuLieu(ketNoi -> {
            ketNoi.setAutoCommit(false);
            try {
                T ketQua = tacVu.execute(ketNoi);
                ketNoi.commit();
                return ketQua;
            } catch (SQLException | RuntimeException loi) {
                try {
                    ketNoi.rollback();
                } catch (SQLException loiHoanTac) {
                    loi.addSuppressed(loiHoanTac);
                }
                throw loi;
            }
        });
    }

    /**
     * Chuyển lỗi JDBC thành ngoại lệ truy cập dữ liệu của ứng dụng.
     * @param loi ngoại lệ cần xử lý
     * @return ngoại lệ truy cập dữ liệu
     */
    private NgoaiLeTruyCapDuLieu chuyenLoiSQL(SQLException loi) {
        String thongBao = switch (loi.getErrorCode()) {
        case 2601, 2627 ->
            "Dữ liệu đã tồn tại: kiểm tra tên dịch vụ, tên hàng, mã tài khoản hoặc tài khoản của nhân viên.";
        case 547 ->
            "Dữ liệu đang được sử dụng hoặc không hợp lệ. Không thể xóa nhân viên đã có tài khoản/phiếu khám.";
        case 208, 207 -> "Database thiếu bảng hoặc cột. Chạy script nâng cấp Duy trước khi sử dụng.";
        default ->
            "Không thực hiện được thao tác database. Kiểm tra db.properties, SQL Server và script cài đặt.";
        };
        return new NgoaiLeTruyCapDuLieu(thongBao, loi);
    }

    /**
     * Tạo câu lệnh.
     * @param ketNoi kết nối JDBC đang dùng
     * @param cauLenhSQL câu lệnh SQL
     * @param cacGiaTri các giá trị
     * @return câu lệnh đã gắn tham số
     */
    private PreparedStatement taoCauLenh(Connection ketNoi, String cauLenhSQL, Object... cacGiaTri)
            throws SQLException {
        PreparedStatement cauLenh = ketNoi.prepareStatement(cauLenhSQL);
        try {
            cauLenh.setQueryTimeout(15);
            for (int i = 0; i < cacGiaTri.length; i++) {
                Object giaTri = cacGiaTri[i];
                if (giaTri instanceof LocalDate ngay)
                    cauLenh.setDate(i + 1, Date.valueOf(ngay));
                else
                    cauLenh.setObject(i + 1, giaTri);
            }
            return cauLenh;
        } catch (SQLException loi) {
            cauLenh.close();
            throw loi;
        }
    }

    /**
     * Thi hành câu lệnh ghi và trả số dòng bị tác động.
     * @param ketNoi kết nối JDBC đang dùng
     * @param cauLenhSQL câu lệnh SQL
     * @param cacGiaTri các giá trị
     * @return số bản ghi bị tác động
     */
    protected int thucHienCapNhat(Connection ketNoi, String cauLenhSQL, Object... cacGiaTri)
            throws SQLException {
        try (PreparedStatement cauLenh = taoCauLenh(ketNoi, cauLenhSQL, cacGiaTri)) {
            return cauLenh.executeUpdate();
        }
    }

    /**
     * Gắn tham số và đọc các dòng kết quả của câu truy vấn.
     * @param <T> kiểu đối tượng đọc từ một dòng kết quả
     * @param ketNoi kết nối JDBC đang dùng
     * @param cauLenhSQL câu lệnh SQL
     * @param boAnhXa hàm đọc đối tượng từ dòng kết quả
     * @param cacGiaTri giá trị cho các dấu hỏi theo thứ tự trong câu SQL
     * @return các đối tượng ánh xạ từ từng dòng của kết quả truy vấn
     */
    protected <T> List<T> truyVan(Connection ketNoi, String cauLenhSQL, AnhXaDuLieu<T> boAnhXa,
            Object... cacGiaTri) throws SQLException {
        try (PreparedStatement cauLenh = taoCauLenh(ketNoi, cauLenhSQL, cacGiaTri);
                ResultSet ketQua = cauLenh.executeQuery()) {
            List<T> cacDong = new ArrayList<>();
            while (ketQua.next())
                cacDong.add(boAnhXa.map(ketQua));
            return cacDong;
        }
    }

    /**
     * Phát hiện thao tác ghi không tác động đúng số dòng mong đợi.
     * @param soLuong số lượng
     */
    protected void kiemTraSoDongCapNhat(int soLuong) {
        if (soLuong != 1)
            throw new IllegalArgumentException("Bản ghi không còn tồn tại. Vui lòng tải lại.");
    }

    /**
     * Bộ đếm được khóa trong cùng transaction với INSERT, không dùng MAX+1.
     * @param ketNoi kết nối JDBC đang dùng
     * @param tienTo tiền tố
     * @param bang bảng
     * @param cot cột đang xét
     * @return mã kế tiếp theo loại và ngày cấp
     */
    protected String taoMaTiepTheo(Connection ketNoi, String tienTo, String bang, String cot)
            throws SQLException {
        String ngay = tienTo.equals("DV") ? ""
                : LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd"));
        String khoa = tienTo + ngay;
        // Range lock giữ cả khóa chưa tồn tại, tránh hai transaction cùng INSERT bộ đếm.
        List<Integer> cacGiaTri = truyVan(ketNoi,
                "SELECT giaTri FROM DuyBoDem WITH (UPDLOCK,HOLDLOCK) WHERE khoa=?", r -> r.getInt(1), khoa);
        int boDem = cacGiaTri.isEmpty() ? 0 : cacGiaTri.getFirst();
        String ma;
        do {
            boDem++;
            if (boDem > 9999)
                throw new IllegalArgumentException("Đã hết dải mã " + khoa + ".");
            ma = khoa + String.format("%04d", boDem);
        } while (!truyVan(ketNoi, "SELECT 1 FROM " + bang + " WHERE " + cot + "=?", r -> r.getInt(1), ma)
                .isEmpty());
        if (cacGiaTri.isEmpty())
            thucHienCapNhat(ketNoi, "INSERT INTO DuyBoDem(khoa,giaTri) VALUES (?,?)", khoa, boDem);
        else
            thucHienCapNhat(ketNoi, "UPDATE DuyBoDem SET giaTri=? WHERE khoa=?", boDem, khoa);
        return ma;
    }

}
