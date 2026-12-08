package bus;

import connectDB.ConnectDB;
import dao.BoDem_DAO;
import dao.HangHoa_DAO;
import entity.ChucVu;
import entity.HangHoa;
import entity.SessionContext;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import util.MaThongBao;
import util.QuyenUtil;
import util.ValidateUtil;

/** Kiểm tra dữ liệu hàng hóa trước khi cập nhật danh mục và mức tồn. */
public final class HangHoa_BUS {
    /** Dùng lớp qua các thành viên tĩnh. */
    private HangHoa_BUS() { }

    /**
     * @param session phiên đăng nhập của nhân viên
     * @return danh sách hàng hóa
     */
    public static ArrayList<HangHoa> danhSach(SessionContext session) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.QUAN_LY);
        return HangHoa_DAO.getAllHangHoa();
    }

    /**
     * Tra danh mục theo từ khóa và các tiêu chí lọc.
     * @param session phiên đăng nhập của nhân viên
     * @param tuKhoa chuỗi tìm theo tiêu chí đã chọn
     * @return danh sách hàng hóa
     */
    public static ArrayList<HangHoa> timDanhMuc(SessionContext session, String tuKhoa) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.QUAN_LY);
        return tuKhoa == null || tuKhoa.isBlank() ? new ArrayList<>() : HangHoa_DAO.timDanhMuc(tuKhoa.trim());
    }

    /**
     * Lấy danh sách đơn vị.
     * @param session phiên đăng nhập của nhân viên
     * @return các đơn vị tính của hàng hóa
     */
    public static java.util.List<String> danhSachDonVi(SessionContext session) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.QUAN_LY);
        return HangHoa_DAO.danhSachDonVi();
    }

    /**
     * So khớp từ khóa với các trường tra cứu của danh mục.
     * @param session phiên đăng nhập của nhân viên
     * @param tuKhoa chuỗi tìm theo tiêu chí đã chọn
     * @param tinhTrangTon tình trạng tồn kho
     * @param donVi đơn vị
     * @return danh sách hàng hóa
     */
    public static ArrayList<HangHoa> timKiemThongMinh(SessionContext session, String tuKhoa,
                                                     String tinhTrangTon, String donVi) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.QUAN_LY);
        boolean khongDieuKien = (tuKhoa == null || tuKhoa.isBlank())
                && (tinhTrangTon == null || tinhTrangTon.isBlank())
                && (donVi == null || donVi.isBlank());
        if (khongDieuKien) return new ArrayList<>();
        return HangHoa_DAO.timKiemThongMinh(tuKhoa, tinhTrangTon, donVi);
    }


    /**
     * Kiểm tra tên, đơn vị tính và số lượng trước khi tạo đối tượng hàng hóa.
     * @param ma mã định danh cần xử lý
     * @param ten tên hiển thị
     * @param donVi đơn vị
     * @param soLuong số lượng
     * @param mucToiThieu mục tối thiểu
     * @return hàng hóa
     */
    private static HangHoa duLieu(String ma, String ten, String donVi, String soLuong, String mucToiThieu) {
        String tenHopLe = ValidateUtil.khongRong(ten, MaThongBao.VL15);
        String donViHopLe = ValidateUtil.khongRong(donVi, MaThongBao.VL16);
        if (tenHopLe.length() > 100 || donViHopLe.length() > 30) throw new IllegalArgumentException(MaThongBao.VL17);
        try {
            int ton = Integer.parseInt(soLuong.trim());
            int toiThieu = Integer.parseInt(mucToiThieu.trim());
            if (ton < 0 || toiThieu < 0) throw new NumberFormatException();
            return new HangHoa(ma, tenHopLe, donViHopLe, ton, toiThieu);
        } catch (NullPointerException | NumberFormatException ex) {
            throw new IllegalArgumentException(MaThongBao.VL18);
        }
    }

    /**
     * Kiểm tra dữ liệu rồi thêm mặt hàng vào danh mục kho.
     * @param session phiên đăng nhập của nhân viên
     * @param ten tên hiển thị
     * @param donVi đơn vị
     * @param soLuong số lượng
     * @param mucToiThieu mục tối thiểu
     * @return hàng hóa
     */
    public static HangHoa them(SessionContext session, String ten, String donVi, String soLuong, String mucToiThieu) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.QUAN_LY);
        HangHoa nhap = duLieu(null, ten, donVi, soLuong, mucToiThieu);
        if (HangHoa_DAO.tenDaCo(null, nhap.getTenHangHoa())) throw new IllegalArgumentException(MaThongBao.TB18);
        Connection con = ConnectDB.getInstance().getConnection();
        try {
            con.setAutoCommit(false);
            String ma;
            do { ma = BoDem_DAO.layMaMoi(con, "HH", LocalDate.now()); }
            while (HangHoa_DAO.tonTaiMa(con, ma));
            HangHoa moi = new HangHoa(ma, nhap.getTenHangHoa(), nhap.getDonViTinh(), nhap.getSoLuongTon(), nhap.getMucTonToiThieu());
            HangHoa_DAO.them(con, moi);
            con.commit();
            return moi;
        } catch (SQLException | RuntimeException ex) {
            try { con.rollback(); } catch (SQLException ignored) { }
            if (ex instanceof RuntimeException r) throw r;
            throw new RuntimeException(MaThongBao.TB09, ex);
        } finally {
            try { con.setAutoCommit(true); } catch (SQLException ignored) { }
        }
    }

    /**
     * Cập nhật hàng hóa.
     * @param session phiên đăng nhập của nhân viên
     * @param ma mã định danh cần xử lý
     * @param ten tên hiển thị
     * @param donVi đơn vị
     * @param soLuong số lượng
     * @param mucToiThieu mục tối thiểu
     */
    public static void capNhat(SessionContext session, String ma, String ten, String donVi, String soLuong, String mucToiThieu) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.QUAN_LY);
        HangHoa h = duLieu(ma, ten, donVi, soLuong, mucToiThieu);
        if (HangHoa_DAO.tenDaCo(ma, h.getTenHangHoa())) throw new IllegalArgumentException(MaThongBao.TB18);
        try {
            if (!HangHoa_DAO.capNhat(ConnectDB.getInstance().getConnection(), h)) throw new IllegalArgumentException(MaThongBao.TB19);
        } catch (SQLException ex) {
            throw new RuntimeException(MaThongBao.TB09, ex);
        }
    }
}
