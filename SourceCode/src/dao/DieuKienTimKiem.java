package dao;

/** Giá trị tham số LIKE, tìm ký tự người dùng nhập thay vì wildcard SQL. */
final class DieuKienTimKiem {
    /** Dùng lớp qua các thành viên tĩnh. */
    private DieuKienTimKiem() { }

    /**
     * Tạo mẫu LIKE tìm chuỗi con và xử lý ký tự đại diện trong từ khóa.
     * @param tu từ khóa cần tìm
     * @return mẫu LIKE đã bao ký tự đại diện ở hai đầu
     */
    static String chua(String tu) {
        return "%" + util.GoiTuKhoa.chuanHoa(tu).replace("!", "!!").replace("%", "!%")
                .replace("_", "!_").replace("[", "![") + "%";
    }
}
