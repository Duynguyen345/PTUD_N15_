package dao;

/** Giá trị tham số LIKE, tìm ký tự người dùng nhập thay vì wildcard SQL. */
final class DieuKienTimKiem {
    private DieuKienTimKiem() { }

    static String chua(String tu) {
        return "%" + util.GoiTuKhoa.chuanHoa(tu).replace("!", "!!").replace("%", "!%")
                .replace("_", "!_").replace("[", "![") + "%";
    }
}
