package bus;

import java.util.Set;
import entity.ChucVu;
import entity.Quyen;

/** Chính sách vai trò dùng chung cho menu và kiểm tra nghiệp vụ. */
public final class PhanQuyenBUS {
    /** Dùng lớp qua các thành viên tĩnh. */
    private PhanQuyenBUS() { }

    /**
     * Trả tập quyền bất biến của vai trò; không nhận vai trò từ form đăng nhập.
     * @param chucVu chức vụ dùng để phân quyền
     * @return tập hợp quyền thao tác
     */
    public static Set<Quyen> layQuyen(ChucVu chucVu) {
        if (chucVu == null) return Set.of();
        return switch (chucVu) {
            case QUAN_LY -> Set.of(Quyen.QUAN_TRI);
            case LE_TAN -> Set.of(Quyen.LE_TAN, Quyen.TRA_CUU_HO_SO);
            case BAC_SI -> Set.of(Quyen.XEM_HANG_CHO, Quyen.BAT_TAT_PHONG, Quyen.TRA_CUU_HO_SO);
            case PHU_TA -> Set.of(Quyen.XEM_HANG_CHO, Quyen.DIEU_PHOI_HANG_CHO, Quyen.BAT_TAT_PHONG);
        };
    }
}
