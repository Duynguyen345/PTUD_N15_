package entity;

import java.time.LocalDate;

/**
 * Thông tin định danh và liên hệ của bệnh nhân.
 * @param maBenhNhan mã bệnh nhân
 * @param hoTen họ tên
 * @param ngaySinh ngày sinh
 * @param gioiTinh giới tính
 * @param soDienThoai số điện thoại liên hệ
 * @param diaChi địa chỉ
 * @param tienSu tiền sử
 * @param diUng dị ứng
 * @param cccd số căn cước công dân
 * @param tienSuDiUng tiền sử dị ứng
 */
public record BenhNhan(String maBenhNhan, String hoTen, LocalDate ngaySinh, String gioiTinh,
        String soDienThoai, String diaChi, String tienSu, String diUng, String cccd, String tienSuDiUng) {
    /**
     * Khởi tạo bệnh nhân.
     * @param ma mã định danh cần xử lý
     * @param ten tên hiển thị
     * @param sinh ngày sinh
     * @param gioi giới tính
     * @param sdt số điện thoại
     * @param diaChi địa chỉ
     * @param tienSu tiền sử
     * @param diUng dị ứng
     */
    public BenhNhan(String ma, String ten, LocalDate sinh, String gioi, String sdt,
            String diaChi, String tienSu, String diUng) {
        this(ma, ten, sinh, gioi, sdt, diaChi, tienSu, diUng, null,
                String.join("; ", tienSu == null ? "" : tienSu, diUng == null ? "" : diUng));
    }
    /**
     * Khởi tạo bệnh nhân.
     * @param ma mã định danh cần xử lý
     * @param ten tên hiển thị
     * @param sdt số điện thoại
     * @param sinh ngày sinh
     * @param cccd số căn cước công dân
     * @param diaChi địa chỉ
     * @param tienSuDiUng tiền sử dị ứng
     */
    public BenhNhan(String ma, String ten, String sdt, LocalDate sinh, String cccd,
            String diaChi, String tienSuDiUng) {
        this(ma, ten, sinh, null, sdt, diaChi, null, null, cccd, tienSuDiUng);
    }
    /**
     * Tạo chuỗi hiển thị cho bệnh nhân.
     * @return chuỗi biểu diễn dùng để hiển thị
     */
    @Override public String toString() { return maBenhNhan + " · " + hoTen + " · " + soDienThoai; }
}