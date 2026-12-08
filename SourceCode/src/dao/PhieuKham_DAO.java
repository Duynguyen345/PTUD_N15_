package dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import connectDB.ConnectDB;
import entity.PhieuKham;
import entity.TrangThaiPhieuKham;

/** Đọc và ghi dữ liệu phiếu khám trong SQL Server. */
public class PhieuKham_DAO {

    /**
     * Kiểm tra mã định danh đã có trong bảng.
     * @param con kết nối JDBC đang dùng
     * @param ma mã định danh cần tra cứu
     * @return true nếu tìm thấy bản ghi phù hợp
     */
    public static boolean tonTaiMa(Connection con, String ma) throws SQLException {
        try (PreparedStatement p = con.prepareStatement("SELECT 1 FROM PhieuKham WHERE maPhieuKham = ?")) {
            p.setString(1, ma);
            try (ResultSet rs = p.executeQuery()) { return rs.next(); }
        }
    }

    /**
     * Kiểm tra số thứ tự đã cấp trong phòng và ngày khám.
     * @param con kết nối JDBC đang dùng
     * @param ngay ngày được xét
     * @param maPhong mã phòng
     * @param stt số thứ tự
     * @return true nếu tìm thấy bản ghi phù hợp
     */
    public static boolean tonTaiSoThuTu(Connection con, java.time.LocalDate ngay, String maPhong, int stt) throws SQLException {
        String sql = "SELECT 1 FROM PhieuKham WHERE ngayKham = ? AND maPhong = ? AND soThuTu = ?";
        try (PreparedStatement p = con.prepareStatement(sql)) {
            p.setDate(1, Date.valueOf(ngay)); p.setString(2, maPhong); p.setInt(3, stt);
            try (ResultSet rs = p.executeQuery()) { return rs.next(); }
        }
    }

    /** Các cột dùng chung khi đọc dữ liệu. */
    private static final String COLS = "pk.maPhieuKham, pk.ngayKham, pk.soThuTu, pk.lyDoKham, pk.chanDoan,"
            + " pk.ketQuaDieuTri, pk.ghiChuThuocSuDung, pk.ghiChuThuocTuMua, CASE WHEN pk.trangThai='HOAN_TAT' AND EXISTS(SELECT 1 FROM HoaDon h WHERE h.maPhieuKham=pk.maPhieuKham AND h.daThanhToan=1) THEN 'DA_THU_DU' ELSE pk.trangThai END trangThai, pk.maBenhNhan,"
            + " pk.phacDieuTri, pk.ngayHenTiep, pk.phienBan, pk.trieuChung, pk.khamLamSang, pk.tienSuTaiLanKham, pk.diUngTaiLanKham, pk.thuocDangDung, pk.danDo, pk.chanDoanSoBo,"
            + " pk.maNhanVien, pk.maPhong, pk.maHoSo, pk.maHoaDonPhiKham, bn.hoTen AS tenBenhNhan, nv.hoTen AS tenBacSi,"
            + " p.tenPhong AS tenPhong, pk.tenDonThuoc";
    // ghep data tao thanh phieu kham - phuc vu in phieu kham
    /** Các phép nối dùng để dựng đầy đủ đối tượng từ dòng kết quả. */
    private static final String JOINS = " FROM PhieuKham pk"
            + " JOIN BenhNhan bn ON bn.maBenhNhan = pk.maBenhNhan"
            + " JOIN NhanVien nv ON nv.maNhanVien = pk.maNhanVien"
            + " JOIN PhongKham p ON p.maPhong = pk.maPhong";

    /** Thời điểm hoàn tất. */
    private static final String THOI_DIEM_HOAN_TAT = " OUTER APPLY (SELECT TOP 1 nk.thoiDiem,nk.maNhatKy"
            + " FROM NhatKyBenhAn nk WHERE nk.maPhieuKham=pk.maPhieuKham AND nk.thaoTac='HOAN_TAT'"
            + " ORDER BY nk.thoiDiem DESC,nk.maNhatKy DESC) hoanTat";
    /** Thứ tự sắp xếp lịch sử. */
    private static final String THU_TU_LICH_SU = " ORDER BY COALESCE(hoanTat.thoiDiem,CAST(pk.ngayKham AS datetime2)) DESC,"
            + " hoanTat.maNhatKy DESC,pk.maPhieuKham DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";

    /**
     * Chuyển dòng kết quả hiện tại thành phiếu khám.
     * @param rs dòng hiện tại của kết quả truy vấn
     * @return phiếu khám
     */
    private static PhieuKham map(ResultSet rs) throws SQLException {
        PhieuKham pk = new PhieuKham();
        pk.setMaPhieuKham(rs.getString("maPhieuKham"));
        pk.setNgayKham(rs.getDate("ngayKham").toLocalDate());
        pk.setSoThuTu(rs.getInt("soThuTu"));
        pk.setLyDoKham(rs.getString("lyDoKham"));
        pk.setChanDoan(rs.getString("chanDoan"));
        pk.setKetQuaDieuTri(rs.getString("ketQuaDieuTri"));
        pk.setGhiChuThuocSuDung(rs.getString("ghiChuThuocSuDung"));
        pk.setGhiChuThuocTuMua(rs.getString("ghiChuThuocTuMua"));
        pk.setTenDonThuoc(rs.getString("tenDonThuoc"));
        pk.setTrangThai(TrangThaiPhieuKham.valueOf(rs.getString("trangThai")));
        // Liên kết của phiếu với các thực thể liên quan. (N11-style): nap object tu JOIN, khong giu FK String rieng
        entity.BenhNhan bn = new entity.BenhNhan(rs.getString("maBenhNhan"));
        bn.setHoTen(rs.getString("tenBenhNhan"));
        pk.setBenhNhan(bn);
        entity.NhanVien nv = new entity.NhanVien(rs.getString("maNhanVien"));
        nv.setHoTen(rs.getString("tenBacSi"));
        pk.setNhanVien(nv);
        entity.PhongKham phong = new entity.PhongKham(rs.getString("maPhong"));
        phong.setTenPhong(rs.getString("tenPhong"));
        pk.setPhong(phong);
        pk.setHoaDonPhiKham(new entity.HoaDon(rs.getString("maHoaDonPhiKham")));  // setter chap nhan null
        pk.setMaHoSo(rs.getString("maHoSo"));
        pk.setPhacDieuTri(rs.getString("phacDieuTri"));
        Date hen = rs.getDate("ngayHenTiep");
        pk.setNgayHenTiep(hen == null ? null : hen.toLocalDate());
        pk.setPhienBan(rs.getInt("phienBan"));
        pk.setTrieuChung(rs.getString("trieuChung"));
        pk.setKhamLamSang(rs.getString("khamLamSang"));
        pk.setTienSuTaiLanKham(rs.getString("tienSuTaiLanKham"));
        pk.setDiUngTaiLanKham(rs.getString("diUngTaiLanKham"));
        pk.setThuocDangDung(rs.getString("thuocDangDung"));
        pk.setDanDo(rs.getString("danDo"));
        pk.setChanDoanSoBo(rs.getBoolean("chanDoanSoBo"));
        return pk;
    }

    /**
     * Thêm phiếu khám.
     * @param con kết nối JDBC đang dùng
     * @param pk phiếu khám
     */
    public static void themPhieuKham(Connection con, PhieuKham pk) throws SQLException {
        String sql = "INSERT INTO PhieuKham (maPhieuKham, ngayKham, soThuTu, lyDoKham, trangThai,"
                + " maBenhNhan, maNhanVien, maPhong, maHoaDonPhiKham) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, pk.getMaPhieuKham());
            pstm.setDate(2, Date.valueOf(pk.getNgayKham()));
            pstm.setInt(3, pk.getSoThuTu());
            pstm.setString(4, pk.getLyDoKham());
            pstm.setString(5, pk.getTrangThai().name());
            pstm.setString(6, pk.getMaBenhNhan());
            pstm.setString(7, pk.getMaNhanVien());
            pstm.setString(8, pk.getMaPhong());
            pstm.setString(9, pk.getMaHoaDonPhiKham());
            pstm.executeUpdate();
        }
    }

    /**
     * Lấy phiếu khám theo mã.
     * @param maPhieuKham mã phiếu khám
     * @return phiếu khám
     */
    public static PhieuKham layPhieuKhamTheoMa(String maPhieuKham) {
        String sql = "SELECT " + COLS + JOINS + " WHERE pk.maPhieuKham = ?";
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, maPhieuKham);
            try (ResultSet rs = pstm.executeQuery()) {
                if (rs.next()) {
                    return map(rs);
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn PhieuKham", ex);
        }
        return null;
    }

    /**
     * Tra phiếu theo ngày, phòng và trạng thái để hiển thị hàng chờ.
     * @param ngay ngày được xét
     * @param maPhong mã phòng
     * @param trangThai trạng thái nghiệp vụ
     * @return danh sách phiếu khám
     */
    public static ArrayList<PhieuKham> layDanhSachTheoNgayVaPhong(java.time.LocalDate ngay, String maPhong,
                                                                  TrangThaiPhieuKham trangThai) {
        String sql = "SELECT " + COLS + JOINS + " WHERE pk.ngayKham = ? AND pk.maPhong = ? AND pk.trangThai = ?"
                + " ORDER BY pk.soThuTu";
        ArrayList<PhieuKham> ds = new ArrayList<>();
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setDate(1, Date.valueOf(ngay));
            pstm.setString(2, maPhong);
            pstm.setString(3, trangThai.name());
            try (ResultSet rs = pstm.executeQuery()) {
                while (rs.next()) {
                    ds.add(map(rs));
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn PhieuKham", ex);
        }
        return ds;
    }

    /**
     * Tra các phiếu đang chờ hoặc đang khám trong ngày của bác sĩ.
     * @param maBacSi mã bác sĩ
     * @param ngay ngày được xét
     * @return danh sách phiếu khám
     */
    public static ArrayList<PhieuKham> layDanhSachTheoBacSi(String maBacSi, java.time.LocalDate ngay) {
        String sql = "SELECT " + COLS + JOINS + " WHERE pk.maNhanVien = ? AND pk.ngayKham = ?"
                + " AND pk.trangThai IN ('CHO_KHAM', 'DANG_KHAM') ORDER BY CASE WHEN pk.trangThai='DANG_KHAM' THEN 0 ELSE 1 END,pk.thoiDiemTiepNhan,pk.maPhieuKham";
        ArrayList<PhieuKham> ds = new ArrayList<>();
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, maBacSi);
            pstm.setDate(2, Date.valueOf(ngay));
            try (ResultSet rs = pstm.executeQuery()) {
                while (rs.next()) {
                    ds.add(map(rs));
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn PhieuKham", ex);
        }
        return ds;
    }

    /**
     * Lấy theo bệnh nhân.
     * @param maBenhNhan mã bệnh nhân
     * @return danh sách phiếu khám
     */
    public static ArrayList<PhieuKham> layTheoBenhNhan(String maBenhNhan) {
        String sql = "SELECT " + COLS
                + ", ROW_NUMBER() OVER (ORDER BY pk.ngayKham, pk.soThuTu, pk.maPhieuKham) AS lanThu"
                + JOINS + " WHERE pk.maBenhNhan = ?"
                + " ORDER BY pk.ngayKham DESC, pk.soThuTu DESC, pk.maPhieuKham DESC";
        ArrayList<PhieuKham> ds = new ArrayList<>();
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, maBenhNhan);
            try (ResultSet rs = pstm.executeQuery()) {
                while (rs.next()) {
                    PhieuKham pk = map(rs);
                    pk.setLanThu(rs.getInt("lanThu"));
                    ds.add(pk);
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn PhieuKham", ex);
        }
        return ds;
    }

    /**
     * Lưu thông tin chuyên môn khi bác sĩ phụ trách và trạng thái phiếu còn khớp.
     * @param con kết nối JDBC đang dùng
     * @param maPhieuKham mã phiếu khám
     * @param maBacSi mã bác sĩ
     * @param chanDoan chẩn đoán
     * @param ketQuaDieuTri kết quả điều trị
     * @param ghiChuThuocTuMua ghi chú về thuốc bệnh nhân tự mua
     * @param maHoSo mã hồ sơ
     * @param phacDieuTri phác đồ điều trị
     * @param ngayHenTiep ngày hẹn tiếp theo
     * @return số bản ghi bị tác động
     */
    public static int capNhatThongTinKham(Connection con, String maPhieuKham, String maBacSi, String chanDoan,
                                          String ketQuaDieuTri, String ghiChuThuocTuMua, String maHoSo,
                                          String phacDieuTri, java.time.LocalDate ngayHenTiep) throws SQLException {
        String sql = "UPDATE PhieuKham SET chanDoan = ?, ketQuaDieuTri = ?, ghiChuThuocTuMua = ?, maHoSo = ?,"
                + " phacDieuTri = ?, ngayHenTiep = ?"
                + " WHERE maPhieuKham = ? AND maNhanVien = ? AND trangThai = 'DANG_KHAM'";
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, chanDoan);
            pstm.setString(2, ketQuaDieuTri);
            pstm.setString(3, ghiChuThuocTuMua);
            pstm.setString(4, maHoSo);
            pstm.setString(5, phacDieuTri == null || phacDieuTri.isBlank() ? null : phacDieuTri);
            pstm.setDate(6, ngayHenTiep == null ? null : Date.valueOf(ngayHenTiep));
            pstm.setString(7, maPhieuKham);
            pstm.setString(8, maBacSi);
            return pstm.executeUpdate();
        }
    }

    /**
     * da bi doi trang thai).=Chuyển trạng thái khi phiếu còn ở trạng thái cũ. Số dòng bằng 0 cho biết điều kiện cập nhật đã thay đổi.= da bi doi trang thai).
     * @param con kết nối JDBC đang dùng
     * @param maPhieuKham mã phiếu khám
     * @param trangThaiMoi trạng thái mới
     * @param trangThaiCu trạng thái trước khi sửa
     * @return số bản ghi đã cập nhật
     */
    public static int capNhatTrangThai(Connection con, String maPhieuKham, TrangThaiPhieuKham trangThaiMoi,
            TrangThaiPhieuKham trangThaiCu) throws SQLException {
        String sql = "UPDATE PhieuKham SET trangThai = ? WHERE maPhieuKham = ? AND trangThai = ?";
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, trangThaiMoi.name());
            pstm.setString(2, maPhieuKham);
            pstm.setString(3, trangThaiCu.name());
            return pstm.executeUpdate();
        }
    }

    /**
     * Kiểm tra có phiếu đang khám theo điều kiện đã cho.
     * @param con kết nối JDBC đang dùng
     * @param maPhong mã phòng
     * @return true nếu có phiếu đang khám
     */
    public static boolean coPhieuDangKham(Connection con, String maPhong) throws SQLException {
        try (PreparedStatement p = con.prepareStatement(
                "SELECT TOP 1 maPhieuKham FROM PhieuKham WHERE maPhong=? AND ngayKham=CONVERT(date,GETDATE()) AND trangThai='DANG_KHAM'")) {
            p.setString(1, maPhong);
            try (ResultSet rs = p.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Đếm theo bác sĩ.
     * @param maBacSi mã bác sĩ
     * @return số bản ghi phù hợp
     */
    public static int demTheoBacSi(String maBacSi) {
        String sql = "SELECT COUNT(*) FROM PhieuKham WHERE maNhanVien = ?";
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, maBacSi);
            try (ResultSet rs = pstm.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi đếm phiếu khám", ex);
        }
    }

    /**
     * (Gop y GV 2/7) So phieu kham cua mot benh nhan (moi trang thai) — de hien lan dieu tri thu N.
     * @param maBenhNhan mã bệnh nhân
     * @return số bản ghi phù hợp
     */
    public static int demTheoBenhNhan(String maBenhNhan) {
        String sql = "SELECT COUNT(*) FROM PhieuKham WHERE maBenhNhan = ?";
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, maBenhNhan);
            try (ResultSet rs = pstm.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi đếm phiếu khám theo bệnh nhân", ex);
        }
    }

    /**
     * Tra lịch sử phiếu khám ở mọi trạng thái.
     * @param bs mã bác sĩ
     * @return danh sách phiếu khám
     */
    public static ArrayList<PhieuKham> layToanBoLichSu(String bs) {
        String sql = "SELECT " + COLS + JOINS + " WHERE pk.maNhanVien=? ORDER BY pk.ngayKham DESC, pk.soThuTu";
        ArrayList<PhieuKham> ds = new ArrayList<>();
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1,bs);
            try (ResultSet rs=pstm.executeQuery()) { while(rs.next()) ds.add(map(rs)); }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn lịch sử khám", ex);
        }
        return ds;
    }

    /**
     * Tra lịch sử theo khoảng ngày và giới hạn số dòng trả về.
     * @param tu ngày bắt đầu
     * @param den ngày kết thúc
     * @param gioiHan số kết quả tối đa
     * @param bs mã bác sĩ
     * @return danh sách phiếu khám
     */
    public static ArrayList<PhieuKham> layLichSuKhoang(java.time.LocalDate tu, java.time.LocalDate den, int gioiHan, String bs) {
        String sql = "SELECT " + COLS + JOINS
                + " WHERE pk.ngayKham >= ? AND pk.ngayKham <= ? AND (? IS NULL OR pk.maNhanVien=?)"
                + " ORDER BY pk.ngayKham DESC, pk.soThuTu"
                + " OFFSET 0 ROWS FETCH NEXT ? ROWS ONLY";
        ArrayList<PhieuKham> ds = new ArrayList<>();
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setDate(1, Date.valueOf(tu));
            pstm.setDate(2, Date.valueOf(den));
            pstm.setString(3,bs);pstm.setString(4,bs);pstm.setInt(5, Math.max(1, gioiHan));
            try (ResultSet rs = pstm.executeQuery()) {
                while (rs.next()) {
                    ds.add(map(rs));
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn lịch sử khám", ex);
        }
        return ds;
    }

    /**
     * Tra lịch sử trong khoảng ngày và đánh số lần khám riêng cho từng bệnh nhân.
     * @param tu ngày bắt đầu
     * @param den ngày kết thúc
     * @param gioiHan số kết quả tối đa
     * @param bs mã bác sĩ
     * @return danh sách phiếu khám
     */
    public static ArrayList<PhieuKham> layLichSuKhoangLanThu(java.time.LocalDate tu, java.time.LocalDate den,
                                                             int gioiHan, String bs) {
        String sql = "SELECT x.* FROM (SELECT " + COLS + ","
                + " ROW_NUMBER() OVER (PARTITION BY pk.maBenhNhan ORDER BY pk.ngayKham, pk.soThuTu) AS lanThu"
                + JOINS + ") x"
                + " WHERE x.ngayKham >= ? AND x.ngayKham <= ? AND (? IS NULL OR x.maNhanVien=?)"
                + " ORDER BY x.ngayKham DESC, x.soThuTu"
                + " OFFSET 0 ROWS FETCH NEXT ? ROWS ONLY";
        ArrayList<PhieuKham> ds = new ArrayList<>();
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setDate(1, Date.valueOf(tu));
            pstm.setDate(2, Date.valueOf(den));
            pstm.setString(3,bs);pstm.setString(4,bs);pstm.setInt(5, Math.max(1, gioiHan));
            try (ResultSet rs = pstm.executeQuery()) {
                while (rs.next()) {
                    PhieuKham pk = map(rs);
                    pk.setLanThu(rs.getInt("lanThu"));
                    ds.add(pk);
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn lịch sử khám", ex);
        }
        return ds;
    }

    /**
     * Tra phiếu đã hoàn tất, có chỉ định và chưa lập hóa đơn dịch vụ.
     * @return danh sách phiếu khám
     */
    public static ArrayList<PhieuKham> layPhieuHoanTatChuaThanhToan() {
        String sql = "SELECT " + COLS + JOINS
                + " WHERE pk.trangThai = 'HOAN_TAT'"
                + " AND EXISTS (SELECT 1 FROM SoHoaDon hd WHERE hd.maPhieuKham=pk.maPhieuKham AND hd.conNo>0)"
                + " ORDER BY pk.ngayKham DESC,pk.maPhieuKham DESC";
        ArrayList<PhieuKham> ds = new ArrayList<>();
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql); ResultSet rs = pstm.executeQuery()) {
            while (rs.next()) {
                ds.add(map(rs));
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn phiếu chờ thanh toán", ex);
        }
        return ds;
    }

    /**
     * Đếm phiếu theo phòng và trạng thái trong khoảng ngày.
     * @param tu ngày bắt đầu
     * @param den ngày kết thúc
     * @return mỗi dòng gồm tên phòng kèm mã, số lượt chờ, đang khám, hoàn tất và tổng số lượt
     */
    public static ArrayList<Object[]> thongKeTheoPhong(java.time.LocalDate tu, java.time.LocalDate den) {
        String sql = "SELECT p.tenPhong, p.maPhong,"
                + " SUM(CASE WHEN pk.trangThai = 'CHO_KHAM' THEN 1 ELSE 0 END),"
                + " SUM(CASE WHEN pk.trangThai = 'DANG_KHAM' THEN 1 ELSE 0 END),"
                + " SUM(CASE WHEN pk.trangThai = 'HOAN_TAT' THEN 1 ELSE 0 END),"
                + " COUNT(*)"
                + " FROM PhieuKham pk JOIN PhongKham p ON p.maPhong = pk.maPhong"
                + " WHERE pk.ngayKham >= ? AND pk.ngayKham <= ?"
                + " GROUP BY p.tenPhong, p.maPhong ORDER BY COUNT(*) DESC";
        ArrayList<Object[]> ds = new ArrayList<>();
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setDate(1, Date.valueOf(tu));
            pstm.setDate(2, Date.valueOf(den));
            try (ResultSet rs = pstm.executeQuery()) {
                while (rs.next()) {
                    ds.add(new Object[]{rs.getString(1) + " (" + rs.getString(2) + ")",
                            rs.getInt(3), rs.getInt(4), rs.getInt(5), rs.getInt(6)});
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi thống kê hàng chờ theo phòng", ex);
        }
        return ds;
    }

    /**
     * Khóa phiếu trong transaction BUS; không cấp quyền ở DAO.
     * @param con kết nối JDBC đang dùng
     * @param ma mã định danh cần tra cứu
     */
    public static void khoaPhieu(Connection con, String ma) throws SQLException {
        try (PreparedStatement p = con
                .prepareStatement("SELECT maPhieuKham FROM PhieuKham WITH (UPDLOCK,HOLDLOCK) WHERE maPhieuKham=?")) {
            p.setString(1, ma);
            try (ResultSet rs = p.executeQuery()) {
                if (!rs.next())
                    throw new SQLException(util.MaThongBao.TB10);
            }
        }
    }

    /**
     * Cập nhật thông tin khám và điều trị trên phiếu.
     * @param con kết nối JDBC đang dùng
     * @param pk phiếu khám
     * @param maBacSi mã bác sĩ
     * @param hoanTat hoàn tất
     * @return số bản ghi bị tác động
     */
    public static int luuChuyenMon(Connection con, PhieuKham pk, String maBacSi, boolean hoanTat) throws SQLException {
        String sql = "UPDATE PhieuKham SET chanDoan=?,ketQuaDieuTri=?,ghiChuThuocTuMua=?,maHoSo=?,phacDieuTri=?,ngayHenTiep=?,"
                + "trieuChung=?,khamLamSang=?,tienSuTaiLanKham=?,diUngTaiLanKham=?,thuocDangDung=?,danDo=?,chanDoanSoBo=?,"
                + "phienBan=phienBan+1,trangThai=? WHERE maPhieuKham=? AND maNhanVien=? AND trangThai='DANG_KHAM' AND phienBan=?";
        try (PreparedStatement p = con.prepareStatement(sql)) {
            p.setString(1, pk.getChanDoan());
            p.setString(2, pk.getKetQuaDieuTri());
            p.setString(3, pk.getGhiChuThuocTuMua());
            p.setString(4, pk.getMaHoSo());
            p.setString(5, pk.getPhacDieuTri());
            p.setDate(6, pk.getNgayHenTiep() == null ? null : Date.valueOf(pk.getNgayHenTiep()));
            p.setString(7, pk.getTrieuChung());
            p.setString(8, pk.getKhamLamSang());
            p.setString(9, pk.getTienSuTaiLanKham());
            p.setString(10, pk.getDiUngTaiLanKham());
            p.setString(11, pk.getThuocDangDung());
            p.setString(12, pk.getDanDo());
            p.setBoolean(13, pk.isChanDoanSoBo());
            p.setString(14, hoanTat ? "HOAN_TAT" : "DANG_KHAM");
            p.setString(15, pk.getMaPhieuKham());
            p.setString(16, maBacSi);
            p.setInt(17, pk.getPhienBan());
            return p.executeUpdate();
        }
    }

    /**
     * Tìm đúng bệnh nhân trước; ngày rỗng nghĩa là không giới hạn ngày.
     * @param ma mã định danh cần tra cứu
     * @param tu ngày bắt đầu
     * @param den ngày kết thúc
     * @param trang trang cần hiển thị
     * @param coTrang bật phân trang khi đọc dữ liệu
     * @return danh sách phiếu khám
     */
    public static ArrayList<PhieuKham> lichSuBenhNhan(String ma, java.time.LocalDate tu, java.time.LocalDate den,
            int trang, int coTrang) {
        return lichSuBenhNhan(ma, tu, den, trang, coTrang, false);
    }

    /**
     * Lấy đơn thuốc bệnh nhân.
     * @param ma mã định danh cần tra cứu
     * @param trang trang cần hiển thị
     * @param coTrang bật phân trang khi đọc dữ liệu
     * @return danh sách phiếu khám
     */
    public static ArrayList<PhieuKham> donThuocBenhNhan(String ma, int trang, int coTrang) {
        return lichSuBenhNhan(ma, null, null, trang, coTrang, true);
    }

    /**
     * Lấy lịch sử bệnh nhân.
     * @param ma mã định danh cần tra cứu
     * @param tu ngày bắt đầu
     * @param den ngày kết thúc
     * @param trang trang cần hiển thị
     * @param coTrang bật phân trang khi đọc dữ liệu
     * @param coDonThuoc điều kiện lọc theo đơn thuốc
     * @return danh sách phiếu khám
     */
    private static ArrayList<PhieuKham> lichSuBenhNhan(String ma, java.time.LocalDate tu, java.time.LocalDate den,
            int trang, int coTrang, boolean coDonThuoc) {
        String sql = "SELECT " + COLS + JOINS + THOI_DIEM_HOAN_TAT + " WHERE pk.maBenhNhan=?" + (tu == null ? "" : " AND pk.ngayKham>=?")
                + (den == null ? "" : " AND pk.ngayKham<=?")
                + (coDonThuoc ? " AND EXISTS(SELECT 1 FROM ChiTietCapThuoc t WHERE t.maPhieuKham=pk.maPhieuKham)" : "")
                + THU_TU_LICH_SU;
        ArrayList<PhieuKham> ds = new ArrayList<>();
        try (PreparedStatement p = ConnectDB.getInstance().getConnection().prepareStatement(sql)) {
            int i = 1;
            p.setString(i++, ma);
            if (tu != null)
                p.setDate(i++, Date.valueOf(tu));
            if (den != null)
                p.setDate(i++, Date.valueOf(den));
            p.setInt(i++, trang * coTrang);
            p.setInt(i, coTrang);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next())
                    ds.add(map(rs));
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi tra cứu lịch sử bệnh nhân", ex);
        }
        return ds;
    }
    /**
     * Ngày khám kiểu DATE, gồm cả hai đầu khoảng; tìm trên SQL trước khi phân trang.
     * @param tuKhoa chuỗi tìm theo tiêu chí đã chọn
     * @param tu ngày bắt đầu
     * @param den ngày kết thúc
     * @param trang trang cần hiển thị
     * @param coTrang bật phân trang khi đọc dữ liệu
     * @param bacSi mã bác sĩ
     * @return danh sách phiếu khám
     */
    public static ArrayList<PhieuKham> timLichSuHoanTat(String tuKhoa, java.time.LocalDate tu, java.time.LocalDate den,
            int trang, int coTrang, String bacSi) {
        String sql = "SELECT " + COLS + JOINS + THOI_DIEM_HOAN_TAT + " WHERE pk.trangThai='HOAN_TAT' AND EXISTS(SELECT 1 FROM PhieuKham own WHERE own.maBenhNhan=pk.maBenhNhan AND own.maNhanVien=?)"
                + (tu == null ? "" : " AND pk.ngayKham>=?")
                + (den == null ? "" : " AND pk.ngayKham<=?")
                + (tuKhoa.isEmpty() ? "" : " AND (pk.maPhieuKham=? OR pk.maBenhNhan=? OR bn.soDienThoai=?"
                        + " OR REPLACE(REPLACE(bn.hoTen,N'đ',N'd'),N'Đ',N'D') COLLATE Latin1_General_CI_AI LIKE ? ESCAPE '~')")
                + THU_TU_LICH_SU;
        ArrayList<PhieuKham> ds = new ArrayList<>();
        try (PreparedStatement p = ConnectDB.getInstance().getConnection().prepareStatement(sql)) {
            int i = 1;
            p.setString(i++,bacSi);
            if (tu != null)
                p.setDate(i++, Date.valueOf(tu));
            if (den != null)
                p.setDate(i++, Date.valueOf(den));
            if (!tuKhoa.isEmpty()) {
                p.setString(i++, tuKhoa);
                p.setString(i++, tuKhoa);
                p.setString(i++, tuKhoa);
                String ten = tuKhoa.replace('đ', 'd').replace('Đ', 'D').replace("~", "~~")
                        .replace("%", "~%").replace("_", "~_").replace("[", "~[");
                p.setNString(i++, "%" + ten + "%");
            }
            p.setInt(i++, trang * coTrang);
            p.setInt(i, coTrang + 1);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next())
                    ds.add(map(rs));
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi tra cứu lịch sử khám", ex);
        }
        return ds;
    }

    /** Dùng lớp qua các thành viên tĩnh. */
    private PhieuKham_DAO() { }
}
