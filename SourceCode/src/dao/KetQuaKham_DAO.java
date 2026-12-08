package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import entity.GhiNhanKham;
import entity.KetQuaKham;
import entity.NhanVien;
import entity.PhieuKham;
import connectDB.ConnectDB;

/** Ánh xạ kết quả khám vào bảng KetQuaKhaoSat đã có; không đổi dữ liệu lịch sử. */
public class KetQuaKham_DAO {
    /**
     * Lấy theo phiếu.
     * @param ma mã định danh cần tra cứu
     * @return danh sách kết quả khám
     */
    public static List<KetQuaKham> layTheoPhieu(String ma) {
        List<KetQuaKham> ds = new ArrayList<>();
        String sql = "SELECT k.maKetQua,k.maGhiNhan,k.maPhieuKham,k.maNguoiGhi,n.hoTen,k.ngayThucHien,k.thoiDiemGhi,k.nhanXet,k.lyDoBoSung,k.tenTep,k.loaiTep FROM KetQuaKhaoSat k JOIN NhanVien n ON n.maNhanVien=k.maNguoiGhi WHERE k.maPhieuKham=? ORDER BY k.thoiDiemGhi,k.maKetQua";
        try (PreparedStatement p = ConnectDB.getInstance().getConnection().prepareStatement(sql)) {
            p.setString(1, ma);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    KetQuaKham k = new KetQuaKham(r.getString(1));
                    GhiNhanKham g = new GhiNhanKham(r.getString(2));
                    g.setPhieuKham(new PhieuKham(r.getString(3)));
                    k.setGhiNhan(g);
                    NhanVien n = new NhanVien(r.getString(4));
                    n.setHoTen(r.getString(5));
                    k.setNguoiGhi(n);
                    k.setNgayThucHien(r.getTimestamp(6).toLocalDateTime());
                    k.setThoiDiemGhi(r.getTimestamp(7).toLocalDateTime());
                    k.setNhanXet(r.getString(8));
                    k.setLyDoBoSung(r.getString(9));
                    k.setTenTep(r.getString(10));
                    k.setLoaiTep(r.getString(11));
                    ds.add(k);
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi đọc kết quả khám", ex);
        }
        return ds;
    }

    /**
     * Tra mã của kết quả khám đã có liên kết tương ứng.
     * @param con kết nối JDBC đang dùng
     * @param ghiNhan ghi nhận
     * @param bam chuỗi băm dùng để đối chiếu
     * @return mã kết quả khớp với ghi nhận và nội dung tệp, hoặc null nếu chưa có
     */
    public static String daCo(Connection con, String ghiNhan, String bam) throws SQLException {
        try (PreparedStatement p = con
                .prepareStatement("SELECT maKetQua FROM KetQuaKhaoSat WHERE maGhiNhan=? AND dauVanTay=?")) {
            p.setString(1, ghiNhan);
            p.setString(2, bam);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? r.getString(1) : null;
            }
        }
    }

    /**
     * Thêm kết quả khám.
     * @param con kết nối JDBC đang dùng
     * @param k kết quả khám
     * @param ma mã định danh cần tra cứu
     * @param bam chuỗi băm dùng để đối chiếu
     * @param tep tệp
     */
    public static void them(Connection con, KetQuaKham k, String ma, String bam, byte[] tep) throws SQLException {
        try (PreparedStatement p = con.prepareStatement(
                "INSERT INTO KetQuaKhaoSat(maKetQua,maGhiNhan,maPhieuKham,maNguoiGhi,ngayThucHien,nhanXet,lyDoBoSung,tenTep,loaiTep,noiDungTep,dauVanTay) VALUES(?,?,?,?,?,?,?,?,?,?,?)")) {
            p.setString(1, ma);
            p.setString(2, k.getGhiNhan().getMaGhiNhan());
            p.setString(3, k.getGhiNhan().getPhieuKham().getMaPhieuKham());
            p.setString(4, k.getNguoiGhi().getMaNhanVien());
            p.setObject(5, k.getNgayThucHien());
            p.setString(6, k.getNhanXet());
            p.setString(7, k.getLyDoBoSung());
            p.setString(8, k.getTenTep());
            p.setString(9, k.getLoaiTep());
            p.setBytes(10, tep);
            p.setString(11, bam);
            p.executeUpdate();
        }
    }

    /**
     * Đọc nội dung tệp kết quả khám đã lưu.
     * @param ma mã định danh cần tra cứu
     * @param phieu mã phiếu khám
     * @return các byte của tệp kết quả khám
     */
    public static byte[] docTep(String ma, String phieu) {
        try (PreparedStatement p = ConnectDB.getInstance().getConnection()
                .prepareStatement("SELECT noiDungTep FROM KetQuaKhaoSat WHERE maKetQua=? AND maPhieuKham=?")) {
            p.setString(1, ma);
            p.setString(2, phieu);
            try (ResultSet r = p.executeQuery()) {
                if (!r.next())
                    throw new IllegalArgumentException(util.MaThongBao.BS05);
                return r.getBytes(1);
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi đọc tệp kết quả", ex);
        }
    }

    /** Dùng lớp qua các thành viên tĩnh. */
    private KetQuaKham_DAO() {
    }
}
