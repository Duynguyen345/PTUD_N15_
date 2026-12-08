package dao;

import java.util.List;
import connect.NguonKetNoi;
import entity.*;

/** Đọc và lưu hàng hóa cùng số lượng tồn kho. */
public class HangHoaDAO extends JdbcDAO {
    /**
     * Gắn nguồn kết nối dùng cho các truy vấn hàng hóa.
     * @param nguonKetNoi nguồn cấp kết nối JDBC
     */
    public HangHoaDAO(NguonKetNoi nguonKetNoi) {
        super(nguonKetNoi);
    }

    /** @return danh sách hàng hóa */
    public List<HangHoa> danhSachHangHoa() {
        return docDuLieu(c -> truyVan(c,
                "SELECT maHangHoa,tenHangHoa,donViTinh,soLuongTon,mucTonToiThieu FROM HangHoa ORDER BY maHangHoa",
                r -> new HangHoa(r.getString(1), r.getString(2), r.getString(3), r.getInt(4), r.getInt(5))));
    }

    /**
     * Lưu hàng hóa.
     * @param hangHoa hàng hóa
     * @param themMoi tạo bản ghi mới khi đúng
     */
    public void luuHangHoa(HangHoa hangHoa, boolean themMoi) {
        thucHienGiaoDich(c -> {
            if (themMoi)
                thucHienCapNhat(c,
                        "INSERT INTO HangHoa(maHangHoa,tenHangHoa,donViTinh,soLuongTon,mucTonToiThieu) VALUES (?,?,?,?,?)",
                        taoMaTiepTheo(c, "HH", "HangHoa", "maHangHoa"), hangHoa.ten(), hangHoa.donVi(),
                        hangHoa.ton(), hangHoa.toiThieu());
            else
                kiemTraSoDongCapNhat(thucHienCapNhat(c,
                        "UPDATE HangHoa SET tenHangHoa=?,donViTinh=?,soLuongTon=?,mucTonToiThieu=? WHERE maHangHoa=?",
                        hangHoa.ten(), hangHoa.donVi(), hangHoa.ton(), hangHoa.toiThieu(), hangHoa.ma()));
            return null;
        });
    }
}
