package entity;

import java.time.LocalDate;
import java.util.Objects;
import util.MaThongBao;

/** Thông tin nhân sự, chức vụ và tình trạng làm việc của nhân viên. */
public class NhanVien {
    /** Mã nhân viên. */
    private String maNhanVien;
    /** Họ tên. */
    private String hoTen;
    /** Số điện thoại. */
    private String soDienThoai;
    /** Ngày sinh. */
    private LocalDate ngaySinh;
    private Boolean gioiTinh; // true = nam
    /** CCCD. */
    private String cccd;
    /** Chức vụ. */
    private ChucVu chucVu;
    /** Trạng thái còn làm việc của nhân viên. */
    private boolean conLamViec;

    /** Khởi tạo nhân viên. */
    public NhanVien() {
    }

    /**
     * Tạo nhân viên từ mã định danh.
     * @param maNhanVien mã nhân viên
     */
    public NhanVien(String maNhanVien) {
        this.maNhanVien = maNhanVien;
    }

    /**
     * Khởi tạo nhân viên.
     * @param maNhanVien mã nhân viên
     * @param hoTen họ tên
     * @param soDienThoai số điện thoại liên hệ
     * @param ngaySinh ngày sinh
     * @param gioiTinh giới tính
     * @param cccd số căn cước công dân
     * @param chucVu chức vụ dùng để phân quyền
     * @param conLamViec trạng thái làm việc
     */
    public NhanVien(String maNhanVien, String hoTen, String soDienThoai, LocalDate ngaySinh,
            Boolean gioiTinh, String cccd, ChucVu chucVu, boolean conLamViec) {
        this.maNhanVien = maNhanVien;
        this.hoTen = hoTen;
        this.soDienThoai = soDienThoai;
        this.ngaySinh = ngaySinh;
        this.gioiTinh = gioiTinh;
        this.cccd = cccd;
        this.chucVu = chucVu;
        this.conLamViec = conLamViec;
    }

    /** @return mã nhân viên */
    public String getMaNhanVien() {
        return maNhanVien;
    }

    /**
     * Gán mã nhân viên lần đầu và bảo vệ mã đã cấp.
     * @param maNhanVien mã nhân viên
     */
    public void setMaNhanVien(String maNhanVien) {
        if (this.maNhanVien != null && !Objects.equals(this.maNhanVien, maNhanVien)) {
            throw new IllegalArgumentException(MaThongBao.EN01);
        }
        this.maNhanVien = maNhanVien;
    }

    /** @return họ tên */
    public String getHoTen() {
        return hoTen;
    }

    /** @param hoTen họ tên cần gán */
    public void setHoTen(String hoTen) {
        this.hoTen = hoTen;
    }

    /** @return số điện thoại */
    public String getSoDienThoai() {
        return soDienThoai;
    }

    /** @param soDienThoai số điện thoại cần gán */
    public void setSoDienThoai(String soDienThoai) {
        this.soDienThoai = soDienThoai;
    }

    /** @return ngày sinh */
    public LocalDate getNgaySinh() {
        return ngaySinh;
    }

    /** @param ngaySinh ngày sinh cần gán */
    public void setNgaySinh(LocalDate ngaySinh) {
        this.ngaySinh = ngaySinh;
    }

    /** @return true nếu nam, false nếu nữ, null nếu chưa cung cấp */
    public Boolean getGioiTinh() {
        return gioiTinh;
    }

    /** @param gioiTinh giới tính cần gán */
    public void setGioiTinh(Boolean gioiTinh) {
        this.gioiTinh = gioiTinh;
    }

    /** @return CCCD */
    public String getCccd() {
        return cccd;
    }

    /** @param cccd CCCD cần gán */
    public void setCccd(String cccd) {
        this.cccd = cccd;
    }

    /** @return chức vụ */
    public ChucVu getChucVu() {
        return chucVu;
    }

    /** @param chucVu chức vụ cần gán */
    public void setChucVu(ChucVu chucVu) {
        this.chucVu = chucVu;
    }

    /**
     * Kiểm tra trạng thái làm việc.
     * @return true nếu nhân viên còn làm việc
     */
    public boolean isConLamViec() {
        return conLamViec;
    }

    /** @param conLamViec trạng thái làm việc cần gán */
    public void setConLamViec(boolean conLamViec) {
        this.conLamViec = conLamViec;
    }

    /** @return giới tính string */
    public String getGioiTinhString() {
        return gioiTinh == null ? "" : (gioiTinh ? "Nam" : "Nữ");
    }

    /**
     * So sánh hai đối tượng theo điều kiện định danh của nhân viên.
     * @param obj đối tượng cần xét
     * @return true nếu hai đối tượng bằng nhau
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        NhanVien other = (NhanVien) obj;
        return maNhanVien != null && !maNhanVien.isBlank() && maNhanVien.equals(other.maNhanVien);
    }

    /**
     * Cung cấp mã băm dùng khi lưu nhân viên trong tập hợp.
     * @return mã băm của đối tượng
     */
    @Override
    public int hashCode() {
        // Giữ nguyên bucket khi đối tượng mới được cấp mã sau lúc khởi tạo.
        return getClass().hashCode();
    }

    /**
     * Tạo chuỗi hiển thị cho nhân viên.
     * @return chuỗi biểu diễn dùng để hiển thị
     */
    @Override
    public String toString() {
        return Objects.toString(hoTen, "");
    }
}
