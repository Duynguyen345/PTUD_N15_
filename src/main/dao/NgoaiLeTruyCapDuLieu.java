package dao;

/** Chuyển lỗi truy cập dữ liệu thành ngoại lệ của ứng dụng. */
public final class NgoaiLeTruyCapDuLieu extends RuntimeException {
    /**
     * Khởi tạo ngoại lệ truy cập dữ liệu.
     * @param thongBao thông báo cho người dùng
     * @param nguyenNhan ngoại lệ gốc
     */
    public NgoaiLeTruyCapDuLieu(String thongBao, Throwable nguyenNhan) {
        super(thongBao, nguyenNhan);
    }
}
