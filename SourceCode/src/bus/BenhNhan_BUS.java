package bus;

import java.time.LocalDate;
import java.util.ArrayList;
import entity.BenhNhan;
import entity.ChucVu;
import entity.SessionContext;
import util.MaThongBao;
import util.QuyenUtil;
import util.ValidateUtil;

/** Kiểm tra thông tin định danh khi lập, sửa hoặc tìm hồ sơ bệnh nhân. */
public class BenhNhan_BUS {

    /**
     * Tạo hồ sơ.
     * @param session phiên đăng nhập của nhân viên
     * @param hoTen họ tên
     * @param ngaySinh ngày sinh
     * @param soDienThoai số điện thoại liên hệ
     * @param cccd số căn cước công dân
     * @param diaChi địa chỉ
     * @param tienSuDiUng tiền sử dị ứng
     * @return bệnh nhân
     */
    public static BenhNhan taoHoSo(SessionContext session, String hoTen, LocalDate ngaySinh,
                                   String soDienThoai, String cccd, String diaChi, String tienSuDiUng) {
        return taoHoSo(session,hoTen,ngaySinh,soDienThoai,cccd,diaChi,tienSuDiUng,null);
    }
    /**
     * Tạo hồ sơ.
     * @param session phiên đăng nhập của nhân viên
     * @param hoTen họ tên
     * @param ngaySinh ngày sinh
     * @param soDienThoai số điện thoại liên hệ
     * @param cccd số căn cước công dân
     * @param diaChi địa chỉ
     * @param tienSuDiUng tiền sử dị ứng
     * @param gioiTinh giới tính
     * @return bệnh nhân
     */
    public static BenhNhan taoHoSo(SessionContext session, String hoTen, LocalDate ngaySinh,
                                   String soDienThoai, String cccd, String diaChi, String tienSuDiUng, String gioiTinh) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN);
        String ten = ValidateUtil.khongRong(hoTen, MaThongBao.VL01);
        String sdt = ValidateUtil.sdt(soDienThoai);
        ValidateUtil.ngaySinh(ngaySinh);
        String cmnd = ValidateUtil.cccd(cccd);
        if (cmnd != null && dao.BenhNhan_DAO.layBenhNhanTheoCCCD(cmnd) != null) {
            throw new IllegalArgumentException(MaThongBao.TB13);
        }
        kiemTraSdtChuaTonTai(sdt, null);

        try {
            return dao.Sql.transaction(con -> {
                String maBN;
                do {
                    maBN = dao.BoDem_DAO.layMaMoi(con, "BN", LocalDate.now());
                } while (dao.BenhNhan_DAO.tonTaiMa(con, maBN));
                BenhNhan bn = new BenhNhan(maBN, ten, sdt, cmnd, ngaySinh, emptyThanNull(diaChi),
                        emptyThanNull(tienSuDiUng));
                bn.setGioiTinh(gioiTinh);
                dao.BenhNhan_DAO.themBenhNhan(con, bn);
                return bn;
            });
        } catch (IllegalStateException ex) {
            if (sdtDaTonTai(sdt,null)) throw new IllegalArgumentException(MaThongBao.TB20,ex);
            throw ex;
        }
    }

    /**
     * Cập nhật hồ sơ.
     * @param session phiên đăng nhập của nhân viên
     * @param bn bệnh nhân
     */
    public static void capNhatHoSo(SessionContext session, BenhNhan bn) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN);
        ValidateUtil.khongRong(bn.getHoTen(), MaThongBao.VL01);
        String sdt = ValidateUtil.sdt(bn.getSoDienThoai());
        kiemTraSdtChuaTonTai(sdt, bn.getMaBenhNhan());
        ValidateUtil.ngaySinh(bn.getNgaySinh());
        String cmnd = ValidateUtil.cccd(bn.getCccd());
        if (cmnd != null) {
            BenhNhan khac = dao.BenhNhan_DAO.layBenhNhanTheoCCCD(cmnd);
            if (khac != null && !khac.getMaBenhNhan().equals(bn.getMaBenhNhan())) {
                throw new IllegalArgumentException(MaThongBao.TB13);
            }
            bn.setCccd(cmnd);
        }
        java.sql.Connection con = connectDB.ConnectDB.getInstance().getConnection();
        try {
            dao.BenhNhan_DAO.suaBenhNhan(con, bn);
        } catch (java.sql.SQLException ex) {
            if (sdtDaTonTai(sdt, bn.getMaBenhNhan())) throw new IllegalArgumentException(MaThongBao.TB20, ex);
            throw new RuntimeException("Lỗi cập nhật hồ sơ: " + ex.getMessage(), ex);
        }
    }

    /**
     * Tra hồ sơ theo mã, số điện thoại hoặc họ tên, cho phép tìm tên không dấu.
     * @param session phiên đăng nhập của nhân viên
     * @param tieuChi tiêu chí dùng để tìm hồ sơ
     * @param tuKhoa chuỗi tìm theo tiêu chí đã chọn
     * @return danh sách bệnh nhân
     */
    public static ArrayList<BenhNhan> traCuu(SessionContext session, String tieuChi, String tuKhoa) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN);
        ArrayList<BenhNhan> ds = new ArrayList<>();
        String khoa = tuKhoa == null ? "" : tuKhoa.trim();
        if (khoa.isEmpty()) {
            return ds;
        }
        switch (tieuChi == null ? "" : tieuChi) {
            case "Mã" -> {
                BenhNhan bn = dao.BenhNhan_DAO.layBenhNhanTheoMa(khoa);
                if (bn != null) {
                    ds.add(bn);
                }
            }
            case "SĐT" -> ds.addAll(dao.BenhNhan_DAO.layBenhNhanTheoSDT(khoa));
            default -> ds.addAll(dao.BenhNhan_DAO.timBenhNhanTheoTen(khoa, 50));
        }
        return ds;
    }

    /**
     * Tra hồ sơ theo số căn cước để nhận diện bệnh nhân đã đăng ký.
     * @param cccd số căn cước công dân
     * @return bệnh nhân
     */
    public static BenhNhan layBenhNhanTheoCCCD(String cccd) {
        return dao.BenhNhan_DAO.layBenhNhanTheoCCCD(cccd);
    }

    /**
     * Lấy bệnh nhân theo mã.
     * @param maBenhNhan mã bệnh nhân
     * @return bệnh nhân
     */
    public static BenhNhan layBenhNhanTheoMa(String maBenhNhan) {
        return dao.BenhNhan_DAO.layBenhNhanTheoMa(maBenhNhan);
    }

    /**
     * Lịch sử phiếu khám của bệnh nhân (đọc qua PhieuKham_DAO, chỉ đọc).
     * @param session phiên đăng nhập của nhân viên
     * @param maBenhNhan mã bệnh nhân
     * @return danh sách phiếu khám
     */
    public static ArrayList<entity.PhieuKham> layLichSuPhieuKham(SessionContext session,
                                                                 String maBenhNhan) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN, ChucVu.BAC_SI);
        return dao.PhieuKham_DAO.layTheoBenhNhan(maBenhNhan);
    }

    /**
     * Chỉ tải toàn bộ khi người dùng bấm "Hiện tất cả" ở màn quản lý hồ sơ.
     * @param session phiên đăng nhập của nhân viên
     * @return danh sách bệnh nhân
     */
    public static ArrayList<BenhNhan> danhSachToanBo(SessionContext session) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN);
        return dao.BenhNhan_DAO.getAllBenhNhan();
    }

    /**
     * Thay cho "tải toàn bộ": chỉ lấy N bệnh nhân mới nhất.
     * @param session phiên đăng nhập của nhân viên
     * @param gioiHan số kết quả tối đa
     * @return danh sách bệnh nhân
     */
    public static ArrayList<BenhNhan> danhSachMoiNhat(SessionContext session, int gioiHan) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN);
        return dao.BenhNhan_DAO.layBenhNhanMoiNhat(gioiHan);
    }

    /**
     * (Góp ý GV P2-5 — gợi ý chọn nhanh) Truy vấn theo từ khóa và giới hạn kết quả ở SQL.
     * @param session phiên đăng nhập của nhân viên
     * @param tuKhoa chuỗi tìm theo tiêu chí đã chọn
     * @param gioiHan số kết quả tối đa
     * @return danh sách bệnh nhân
     */
    public static ArrayList<BenhNhan> goiYBenhNhan(SessionContext session, String tuKhoa, int gioiHan) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN, ChucVu.BAC_SI);
        String tu = tuKhoa == null ? "" : tuKhoa.trim();
        if (tu.isEmpty()) return new ArrayList<>();
        if(session.getChucVu()==ChucVu.BAC_SI)
            return new ArrayList<>(KhamBenh_BUS.timBenhNhan(session,tu).stream().limit(Math.max(1,gioiHan)).toList());
        return dao.BenhNhan_DAO.goiYBenhNhan(tu, gioiHan);
    }

    /**
     * Lấy bệnh nhân theo số điện thoại.
     * @param soDienThoai số điện thoại liên hệ
     * @return danh sách bệnh nhân
     */
    public static ArrayList<BenhNhan> layBenhNhanTheoSDT(String soDienThoai) {
        return dao.BenhNhan_DAO.layBenhNhanTheoSDT(soDienThoai);
    }

    /**
     * Ngăn hai hồ sơ bệnh nhân dùng trùng số điện thoại.
     * @param sdt số điện thoại
     * @param maBoQua mã bản ghi hiện tại được bỏ qua khi kiểm tra trùng
     */
    private static void kiemTraSdtChuaTonTai(String sdt, String maBoQua) {
        if (sdtDaTonTai(sdt, maBoQua)) throw new IllegalArgumentException(MaThongBao.TB20);
    }

    /**
     * Kiểm tra số điện thoại có thuộc hồ sơ bệnh nhân khác.
     * @param sdt số điện thoại
     * @param maBoQua mã bản ghi hiện tại được bỏ qua khi kiểm tra trùng
     * @return true nếu tìm thấy bản ghi phù hợp
     */
    private static boolean sdtDaTonTai(String sdt, String maBoQua) {
        return dao.BenhNhan_DAO.layBenhNhanTheoSDT(sdt).stream()
                .anyMatch(bn -> maBoQua == null || !maBoQua.equals(bn.getMaBenhNhan()));
    }

    /**
     * Đổi chuỗi rỗng thành giá trị null.
     * @param s chuỗi cần xử lý
     * @return chuỗi đã cắt khoảng trắng hoặc null nếu để trống
     */
    private static String emptyThanNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    /**
     * Hoàn tác các thay đổi chưa xác nhận trên kết nối.
     * @param con kết nối JDBC đang dùng
     */
    private static void rollback(java.sql.Connection con) {
        try {
            con.rollback();
            con.setAutoCommit(true);
        } catch (java.sql.SQLException ignored) { }
    }

    /** Dùng lớp qua các thành viên tĩnh. */
    private BenhNhan_BUS() { }
}
