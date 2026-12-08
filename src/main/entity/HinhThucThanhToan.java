package entity;

/** Các hình thức thanh toán được chấp nhận tại quầy. */
public enum HinhThucThanhToan {
    TIEN_MAT("Tiền mặt"), CHUYEN_KHOAN("Chuyển khoản");
    /** Nhãn hiển thị trên giao diện. */
    private final String nhan;
    /**
     * Khởi tạo hình thức thanh toán.
     * @param nhan nhãn hiển thị
     */
    HinhThucThanhToan(String nhan) { this.nhan = nhan; }
    /**
     * Tạo chuỗi hiển thị cho hình thức thanh toán.
     * @return chuỗi biểu diễn dùng để hiển thị
     */
    @Override public String toString() { return nhan; }
}
