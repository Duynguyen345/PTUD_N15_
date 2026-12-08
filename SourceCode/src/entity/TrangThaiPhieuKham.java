package entity;

/** Các trạng thái của phiếu từ khâu tiếp nhận đến khi kết thúc lượt khám. */
public enum TrangThaiPhieuKham {
    CHO_KHAM, DANG_KHAM, HOAN_TAT, DA_THU_DU;

    /**
     * Tạo chuỗi hiển thị cho trạng thái phiếu khám.
     * @return chuỗi biểu diễn dùng để hiển thị
     */
    @Override
    public String toString() {
        return switch (this) {
        case CHO_KHAM -> "Chờ khám";
        case DANG_KHAM -> "Đang khám";
        case HOAN_TAT -> "Đã khám";
        case DA_THU_DU -> "Đã thanh toán";
        };
    }
}
