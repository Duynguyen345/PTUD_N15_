package entity;

/** Quy định tài khoản được hoạt động hay bị khóa. */
public enum TrangThaiTaiKhoan {
    HOAT_DONG, BI_KHOA;

    /**
     * Tạo chuỗi hiển thị cho trạng thái tài khoản.
     * @return chuỗi biểu diễn dùng để hiển thị
     */
    @Override
    public String toString() {
        return this == HOAT_DONG ? "Hoạt động" : "Bị khóa";
    }
}
