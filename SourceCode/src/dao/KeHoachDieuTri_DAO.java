package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import connectDB.ConnectDB;
import entity.BenhNhan;
import entity.ChiDinhDichVu;
import entity.DichVu;
import entity.DuToanDichVu;
import entity.TrangThaiDichVu;
import util.MaThongBao;
import entity.GhiNhanKham;
import entity.KeHoachDieuTri;
import entity.NhanVien;
import entity.KeHoachDieuTri.HangMuc;

/** Đọc và ghi dữ liệu kế hoạch điều trị trong SQL Server. */
public class KeHoachDieuTri_DAO {
    /**
     * Tra các kế hoạch điều trị đã lập cho bệnh nhân.
     * @param ma mã định danh cần tra cứu
     * @return danh sách kế hoạch điều trị
     */
    public static List<KeHoachDieuTri> layTheoBenhNhan(String ma) {
        List<KeHoachDieuTri> ds = new ArrayList<>();
        String sql = "SELECT k.maKeHoach,k.maBenhNhan,k.maBacSi,n.hoTen,k.tenKeHoach,k.chanDoan,k.mucTieu,k.tuVan,"
                + "k.lyDoThayDoi,k.ghiChu,k.dongY,k.trangThai,k.soBuoiDuKien,k.phienBan,k.thoiDiem"
                + " FROM KeHoachDieuTri k JOIN NhanVien n ON n.maNhanVien=k.maBacSi WHERE k.maBenhNhan=? ORDER BY k.thoiDiem DESC,k.maKeHoach DESC";
        try (PreparedStatement p = ConnectDB.getInstance().getConnection().prepareStatement(sql)) {
            p.setString(1, ma);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    KeHoachDieuTri k = new KeHoachDieuTri(r.getString(1));
                    k.setBenhNhan(new BenhNhan(r.getString(2)));
                    NhanVien n = new NhanVien(r.getString(3));
                    n.setHoTen(r.getString(4));
                    k.setBacSi(n);
                    k.setTenKeHoach(r.getString(5));
                    k.setChanDoan(r.getString(6));
                    k.setMucTieu(r.getString(7));
                    k.setTuVan(r.getString(8));
                    k.setLyDoThayDoi(r.getString(9));
                    k.setGhiChu(r.getString(10));
                    k.setDongY(KeHoachDieuTri.DongY.valueOf(r.getString(11)));
                    k.setTrangThai(KeHoachDieuTri.TrangThai.valueOf(r.getString(12)));
                    k.setSoBuoiDuKien((Integer) r.getObject(13));
                    k.setPhienBan(r.getInt(14));
                    k.setThoiDiem(r.getTimestamp(15).toLocalDateTime());
                    ds.add(k);
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi đọc kế hoạch điều trị", ex);
        }
        return ds;
    }

    /**
     * Khóa bản ghi kế hoạch trước khi cập nhật các hạng mục.
     * @param con kết nối JDBC đang dùng
     * @param ma mã định danh cần tra cứu
     */
    public static void khoa(Connection con, String ma) throws SQLException {
        try (PreparedStatement p = con
                .prepareStatement("SELECT maKeHoach FROM KeHoachDieuTri WITH (UPDLOCK,HOLDLOCK) WHERE maKeHoach=?")) {
            p.setString(1, ma);
            try (ResultSet r = p.executeQuery()) {
                if (!r.next())
                    throw new SQLException(util.MaThongBao.BS05);
            }
        }
    }

    /**
     * Lấy hạng mục.
     * @param ma mã định danh cần tra cứu
     * @return danh sách hạng mục
     */
    public static List<HangMuc> layHangMuc(String ma) {
        List<HangMuc> ds = new ArrayList<>();
        Connection con = ConnectDB.getInstance().getConnection();
        boolean nhieuDichVu = coBangDuToan(con);
        String sql = "SELECT h.maHangMuc,h.maKeHoach,h.thuTu,h.phamVi,h.soRang,h.viTriKhac,h.noiDung,h.ghiChu,h.trangThai,h.maDichVu,h.duToan,d.tenDichVu"
                + " FROM HangMucDieuTri h LEFT JOIN DichVu d ON d.maDichVu=h.maDichVu WHERE h.maKeHoach=? ORDER BY h.thuTu,h.maHangMuc";
        try (PreparedStatement p = ConnectDB.getInstance().getConnection().prepareStatement(sql)) {
            p.setString(1, ma);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    HangMuc h = new HangMuc(r.getString(1));
                    h.setMaKeHoach(r.getString(2));
                    h.setThuTu(r.getInt(3));
                    h.setPhamVi(GhiNhanKham.PhamVi.valueOf(r.getString(4)));
                    h.setSoRang(r.getString(5));
                    h.setViTriKhac(r.getString(6));
                    h.setNoiDung(r.getString(7));
                    h.setGhiChu(r.getString(8));
                    h.setTrangThai(KeHoachDieuTri.TrangThai.valueOf(r.getString(9)));
                    if (!nhieuDichVu && r.getString(10) != null) {
                        DichVu d = new DichVu(r.getString(10));
                        d.setTenDichVu(r.getString(12));
                        DuToanDichVu dt = new DuToanDichVu(h, d);
                        dt.setDonGia(r.getBigDecimal(11));
                        h.setDsDichVu(List.of(dt));
                    }
                    ds.add(h);
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi đọc hạng mục", ex);
        }
        if (nhieuDichVu) {
            for (HangMuc h : ds) h.setDsDichVu(layDuToan(con, h));
        }
        return ds;
    }

    /**
     * Kiểm tra cơ sở dữ liệu đã có bảng dự toán dịch vụ.
     * @param con kết nối JDBC đang dùng
     * @return true nếu tìm thấy bản ghi phù hợp
     */
    public static boolean coBangDuToan(Connection con) {
        try (PreparedStatement p = con.prepareStatement("SELECT OBJECT_ID('dbo.DuToanDichVu','U')");
                ResultSet r = p.executeQuery()) {
            return r.next() && r.getObject(1) != null;
        } catch (SQLException ex) { throw new RuntimeException(MaThongBao.TB09, ex); }
    }

    /**
     * Tra các dòng dự toán dịch vụ của hạng mục điều trị.
     * @param con kết nối JDBC đang dùng
     * @param h hạng mục
     * @return danh sách dự toán dịch vụ
     */
    private static List<DuToanDichVu> layDuToan(Connection con, HangMuc h) {
        List<DuToanDichVu> ds = new ArrayList<>();
        String sql = "SELECT dt.maDichVu,dt.soLuong,dt.donGia,dt.donViTinh,d.tenDichVu,d.trangThai,d.phamViApDung"
                + " FROM DuToanDichVu dt JOIN DichVu d ON d.maDichVu=dt.maDichVu WHERE dt.maHangMuc=? ORDER BY dt.maDichVu";
        try (PreparedStatement p = con.prepareStatement(sql)) {
            p.setString(1, h.getMaHangMuc());
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    DichVu d = new DichVu(r.getString(1));
                    d.setTenDichVu(r.getString(5));
                    d.setTrangThai(TrangThaiDichVu.valueOf(r.getString(6)));
                    d.setPhamViApDung(DichVu.PhamViApDung.valueOf(r.getString(7)));
                    DuToanDichVu dt = new DuToanDichVu(h, d);
                    dt.setSoLuong(r.getInt(2)); dt.setDonGia(r.getBigDecimal(3)); dt.setDonViTinh(r.getString(4));
                    ds.add(dt);
                }
            }
        } catch (SQLException ex) { throw new RuntimeException(MaThongBao.TB09, ex); }
        return ds;
    }

    /**
     * Tra mã kế hoạch chứa hạng mục đã chọn.
     * @param ma mã định danh cần tra cứu
     * @return mã kế hoạch theo hạng mục
     */
    public static String layMaKeHoachTheoHangMuc(String ma) {
        try (PreparedStatement p = ConnectDB.getInstance().getConnection()
                .prepareStatement("SELECT maKeHoach FROM HangMucDieuTri WHERE maHangMuc=?")) {
            p.setString(1, ma);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? r.getString(1) : null;
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi đọc hạng mục", ex);
        }
    }

    /**
     * Lưu kế hoạch điều trị.
     * @param con kết nối JDBC đang dùng
     * @param k kế hoạch điều trị
     * @param id mã định danh cần tra cứu
     * @param moi dữ liệu sau khi sửa
     */
    public static void luu(Connection con, KeHoachDieuTri k, String id, boolean moi) throws SQLException {
        String sql = moi
                ? "INSERT INTO KeHoachDieuTri(maBenhNhan,maBacSi,tenKeHoach,chanDoan,mucTieu,tuVan,lyDoThayDoi,ghiChu,dongY,trangThai,soBuoiDuKien,maKeHoach) VALUES(?,?,?,?,?,?,?,?,?,?,?,?)"
                : "UPDATE KeHoachDieuTri SET maBenhNhan=?,maBacSi=?,tenKeHoach=?,chanDoan=?,mucTieu=?,tuVan=?,lyDoThayDoi=?,ghiChu=?,dongY=?,trangThai=?,soBuoiDuKien=?,phienBan=phienBan+1 WHERE maKeHoach=? AND phienBan=?";
        try (PreparedStatement p = con.prepareStatement(sql)) {
            p.setString(1, k.getBenhNhan().getMaBenhNhan());
            p.setString(2, k.getBacSi().getMaNhanVien());
            p.setString(3, k.getTenKeHoach());
            p.setString(4, k.getChanDoan());
            p.setString(5, k.getMucTieu());
            p.setString(6, k.getTuVan());
            p.setString(7, k.getLyDoThayDoi());
            p.setString(8, k.getGhiChu());
            p.setString(9, k.getDongY().name());
            p.setString(10, k.getTrangThai().name());
            p.setObject(11, k.getSoBuoiDuKien(), Types.INTEGER);
            p.setString(12, id);
            if (!moi)
                p.setInt(13, k.getPhienBan());
            if (p.executeUpdate() != 1)
                throw new SQLException(util.MaThongBao.BS01);
        }
    }

    /**
     * Lưu hạng mục.
     * @param con kết nối JDBC đang dùng
     * @param h hạng mục
     * @param id mã định danh cần tra cứu
     * @param maKH mã kế hoạch
     * @param moi dữ liệu sau khi sửa
     */
    public static void luuHangMuc(Connection con, HangMuc h, String id, String maKH, boolean moi) throws SQLException {
        String sql = moi
                ? "INSERT INTO HangMucDieuTri(thuTu,phamVi,soRang,viTriKhac,noiDung,ghiChu,trangThai,maDichVu,duToan,maHangMuc,maKeHoach) VALUES(?,?,?,?,?,?,?,?,?,?,?)"
                : "UPDATE HangMucDieuTri SET thuTu=?,phamVi=?,soRang=?,viTriKhac=?,noiDung=?,ghiChu=?,trangThai=?,maDichVu=?,duToan=? WHERE maHangMuc=? AND maKeHoach=?";
        try (PreparedStatement p = con.prepareStatement(sql)) {
            p.setInt(1, h.getThuTu());
            p.setString(2, h.getPhamVi().name());
            p.setString(3, h.getSoRang());
            p.setString(4, h.getViTriKhac());
            p.setString(5, h.getNoiDung());
            p.setString(6, h.getGhiChu());
            p.setString(7, h.getTrangThai().name());
            p.setString(8, h.getDsDichVu().size() == 1 ? h.getDsDichVu().getFirst().getMaDichVu() : null);
            p.setBigDecimal(9, h.getDuToan());
            p.setString(10, id);
            p.setString(11, maKH);
            if (p.executeUpdate() != 1)
                throw new SQLException(util.MaThongBao.BS05);
        }
    }

    /**
     * Lưu các dịch vụ và chi phí dự kiến của hạng mục.
     * @param con kết nối JDBC đang dùng
     * @param h hạng mục
     * @param ma mã định danh cần tra cứu
     */
    public static void luuDuToan(Connection con, HangMuc h, String ma) throws SQLException {
        try (PreparedStatement p = con.prepareStatement("DELETE FROM DuToanDichVu WHERE maHangMuc=?")) {
            p.setString(1, ma); p.executeUpdate();
        }
        try (PreparedStatement p = con.prepareStatement(
                "INSERT INTO DuToanDichVu(maHangMuc,maDichVu,soLuong,donGia,donViTinh) VALUES(?,?,?,?,?)")) {
            for (DuToanDichVu d : h.getDsDichVu()) {
                p.setString(1, ma); p.setString(2, d.getMaDichVu()); p.setInt(3, d.getSoLuong());
                p.setBigDecimal(4, d.getDonGia()); p.setString(5, d.getDonViTinh()); p.addBatch();
            }
            p.executeBatch();
        }
    }

    /**
     * Ghi lại thay đổi để tra cứu lịch sử nghiệp vụ.
     * @param con kết nối JDBC đang dùng
     * @param ma mã định danh cần tra cứu
     * @param phieu mã phiếu khám
     * @param bs mã bác sĩ
     * @param thaoTac thao tác
     * @param lyDo lý do
     */
    public static void ghiNhatKy(Connection con, String ma, String phieu, String bs, String thaoTac, String lyDo)
            throws SQLException {
        String sql = "INSERT INTO NhatKyKeHoach(maKeHoach,maPhieuKham,maNhanVien,thaoTac,lyDo,noiDung) SELECT ?,?,?,?,?,"
                + " CONVERT(nvarchar(max),(SELECT k.maKeHoach,k.maBenhNhan,k.maBacSi,k.tenKeHoach,k.chanDoan,k.mucTieu,k.tuVan,k.dongY,k.trangThai,k.soBuoiDuKien,k.ghiChu,"
                + "(SELECT h.maHangMuc,h.thuTu,h.phamVi,h.soRang,h.viTriKhac,h.noiDung,h.ghiChu,h.trangThai,h.maDichVu,h.duToan,"
                + "(SELECT dt.maDichVu,dt.soLuong,dt.donGia,dt.donViTinh FROM DuToanDichVu dt WHERE dt.maHangMuc=h.maHangMuc FOR XML PATH('dichVu'),TYPE)"
                + " FROM HangMucDieuTri h WHERE h.maKeHoach=k.maKeHoach FOR XML PATH('hangMuc'),TYPE)"
                + " FROM KeHoachDieuTri k WHERE k.maKeHoach=? FOR XML PATH('keHoach'),TYPE))";
        try (PreparedStatement p = con.prepareStatement(sql)) {
            p.setString(1, ma);
            p.setString(2, phieu);
            p.setString(3, bs);
            p.setString(4, thaoTac);
            p.setString(5, lyDo);
            p.setString(6, ma);
            p.executeUpdate();
        }
    }

    /**
     * Tra phiếu đã ghi phí cho hạng mục dịch vụ.
     * @param con kết nối JDBC đang dùng
     * @param hangMuc hạng mục
     * @param dichVu mã dịch vụ
     * @return mã phiếu đã tính phí cho dịch vụ
     */
    public static String phieuDaTinhPhi(Connection con, String hangMuc, String dichVu) throws SQLException {
        try (PreparedStatement p = con.prepareStatement(
                "SELECT maPhieuKham FROM PhiHangMuc WITH (UPDLOCK,HOLDLOCK) WHERE maHangMuc=? AND maDichVu=?")) {
            p.setString(1, hangMuc);
            p.setString(2, dichVu);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? r.getString(1) : null;
            }
        }
    }

    /**
     * Xóa liên kết phí.
     * @param con kết nối JDBC đang dùng
     * @param ma mã định danh cần tra cứu
     */
    public static void xoaLienKetPhi(Connection con, String ma) throws SQLException {
        try (PreparedStatement p = con.prepareStatement("DELETE FROM PhiHangMuc WHERE maPhieuKham=?")) {
            p.setString(1, ma);
            p.executeUpdate();
        }
    }

    /**
     * Lưu liên kết giữa khoản phí và hạng mục điều trị.
     * @param con kết nối JDBC đang dùng
     * @param d chỉ định dịch vụ
     */
    public static void ghiLienKetPhi(Connection con, ChiDinhDichVu d) throws SQLException {
        if (d.getDsHangMuc().isEmpty())
            return;
        try (PreparedStatement p = con
                .prepareStatement("INSERT INTO PhiHangMuc(maHangMuc,maDichVu,maPhieuKham) VALUES(?,?,?)")) {
            for (entity.KeHoachDieuTri.HangMuc h : d.getDsHangMuc()) {
                p.setString(1, h.getMaHangMuc());
                p.setString(2, d.getMaDichVu());
                p.setString(3, d.getMaPhieuKham());
                p.addBatch();
            }
            p.executeBatch();
        }
    }

    /**
     * Kiểm tra hạng mục đã có dữ liệu khám liên quan.
     * @param con kết nối JDBC đang dùng
     * @param ma mã định danh cần tra cứu
     * @return true nếu tìm thấy bản ghi phù hợp
     */
    public static boolean coLienKetKham(Connection con, String ma) throws SQLException {
        String sql = "SELECT TOP 1 h.maHangMuc FROM HangMucDieuTri h WHERE h.maKeHoach=? AND ("
                + "EXISTS (SELECT 1 FROM GhiNhanKham g WHERE g.maHangMuc=h.maHangMuc) OR "
                + "EXISTS (SELECT 1 FROM ChiDinhDichVu d WHERE d.maHangMuc=h.maHangMuc) OR "
                + "EXISTS (SELECT 1 FROM PhiHangMuc p WHERE p.maHangMuc=h.maHangMuc))";
        try (PreparedStatement p = con.prepareStatement(sql)) {
            p.setString(1, ma);
            try (ResultSet rs = p.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Xóa kế hoạch điều trị.
     * @param con kết nối JDBC đang dùng
     * @param ma mã định danh cần tra cứu
     * @param phienBan phiên bản dữ liệu
     * @return số bản ghi bị tác động
     */
    public static int xoa(Connection con, String ma, int phienBan) throws SQLException {
        for (String sql : List.of(
                "DELETE FROM DuToanDichVu WHERE maHangMuc IN (SELECT maHangMuc FROM HangMucDieuTri WHERE maKeHoach=?)",
                "DELETE FROM NhatKyKeHoach WHERE maKeHoach=?",
                "DELETE FROM HangMucDieuTri WHERE maKeHoach=?")) {
            try (PreparedStatement p = con.prepareStatement(sql)) {
                p.setString(1, ma);
                p.executeUpdate();
            }
        }
        try (PreparedStatement p = con.prepareStatement("DELETE FROM KeHoachDieuTri WHERE maKeHoach=? AND phienBan=?")) {
            p.setString(1, ma);
            p.setInt(2, phienBan);
            return p.executeUpdate();
        }
    }

    /** Dùng lớp qua các thành viên tĩnh. */
    private KeHoachDieuTri_DAO() {
    }
}
