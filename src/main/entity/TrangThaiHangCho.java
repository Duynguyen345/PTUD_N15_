package entity;

/** Các trạng thái điều phối; hoàn tất được cập nhật bởi luồng bác sĩ. */
public enum TrangThaiHangCho {
    CHO_KHAM("Chờ khám"), DANG_GOI("Đang gọi"), DANG_KHAM("Đang khám"),
    VANG_MAT("Vắng mặt"), HOAN_TAT("Hoàn tất");

    /** Nhãn hiển thị trên giao diện. */
    private final String nhan;

    /**
     * Khởi tạo trạng thái hàng chờ.
     * @param nhan nhãn hiển thị
     */
    TrangThaiHangCho(String nhan) { this.nhan = nhan; }

    /**
     * Tạo chuỗi hiển thị cho trạng thái hàng chờ.
     * @return chuỗi biểu diễn dùng để hiển thị
     */
    @Override
    public String toString() { return nhan; }
}
