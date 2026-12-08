package entity;

/** Phân loại nhân viên để xác định quyền thực hiện nghiệp vụ. */
public enum ChucVu {
    LE_TAN, BAC_SI, PHU_TA, QUAN_LY;

    /**
     * Tạo chuỗi hiển thị cho chức vụ.
     * @return chuỗi biểu diễn dùng để hiển thị
     */
    @Override
    public String toString() {
        return switch (this) {
        case LE_TAN -> "Lễ tân";
        case BAC_SI -> "Bác sĩ";
        case PHU_TA -> "Phụ tá";
        case QUAN_LY -> "Quản lý";
        };
    }
}
