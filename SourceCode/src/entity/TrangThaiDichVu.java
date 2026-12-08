package entity;

/** Phân biệt dịch vụ đang phục vụ và dịch vụ đã ngừng. */
public enum TrangThaiDichVu {
    DANG_PHUC_VU, NGUNG_PHUC_VU;

    /**
     * Tạo chuỗi hiển thị cho trạng thái dịch vụ.
     * @return chuỗi biểu diễn dùng để hiển thị
     */
    @Override
    public String toString() {
        return this == DANG_PHUC_VU ? "Đang phục vụ" : "Ngừng phục vụ";
    }
}
