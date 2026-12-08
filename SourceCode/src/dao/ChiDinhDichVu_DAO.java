package dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import entity.ChiDinhDichVu;

/** Lưu và đọc các dịch vụ bác sĩ chỉ định cho từng phiếu khám. */
public class ChiDinhDichVu_DAO {

    /**
     * Xóa chi tiết điều trị răng và liên kết ghi nhận trước khi xóa các chỉ định của phiếu.
     * @param con kết nối dùng cho lần cập nhật phiếu
     * @param maPhieuKham mã phiếu cần xóa chỉ định
     */
    public static void xoaTheoPhieu(Connection con, String maPhieuKham) throws SQLException {
        DieuTriRang_DAO.xoa(con, maPhieuKham);
        try (PreparedStatement p = con.prepareStatement("DELETE FROM ChiDinhGhiNhan WHERE maPhieuKham=?")) {
            p.setString(1, maPhieuKham);
            p.executeUpdate();
        }
        try (PreparedStatement pstm = con.prepareStatement("DELETE FROM ChiDinhDichVu WHERE maPhieuKham = ?")) {
            pstm.setString(1, maPhieuKham);
            pstm.executeUpdate();
        }
    }

    /**
     * Lưu dịch vụ, số lượng, đơn giá tại lượt khám và chi tiết điều trị từng răng.
     * @param con kết nối dùng cho lần cập nhật phiếu
     * @param cd chỉ định dịch vụ cần lưu
     */
    public static void themChiDinh(Connection con, ChiDinhDichVu cd) throws SQLException {
        try (PreparedStatement pstm = con.prepareStatement(
                "INSERT INTO ChiDinhDichVu (maPhieuKham, maDichVu, soRang,soLuong,donGia,tenDichVu,donViTinh,maHangMuc,maGhiNhan) VALUES (?, ?, ?,?,?,?,?,?,?)")) {
            pstm.setString(1, cd.getMaPhieuKham());
            pstm.setString(2, cd.getMaDichVu());
            pstm.setString(3, cd.getSoRang());
            pstm.setInt(4, cd.getSoLuong());
            pstm.setBigDecimal(5, cd.getDonGia());
            pstm.setString(6, cd.getTenDichVu());
            pstm.setString(7, cd.getDonViTinh());
            pstm.setString(8, cd.getHangMuc() == null ? null : cd.getHangMuc().getMaHangMuc());
            pstm.setString(9, cd.getGhiNhan() == null ? null : cd.getGhiNhan().getMaGhiNhan());
            pstm.executeUpdate();
        }
        DieuTriRang_DAO.luu(con, cd);
    }

    /**
     * Liên kết chỉ định với từng ghi nhận khám đi kèm.
     * @param con kết nối dùng cho lần cập nhật phiếu
     * @param cd chỉ định chứa danh sách ghi nhận cần liên kết
     */
    public static void themLienKet(Connection con, ChiDinhDichVu cd) throws SQLException {
        try (PreparedStatement p = con
                .prepareStatement("INSERT INTO ChiDinhGhiNhan(maPhieuKham,maDichVu,maGhiNhan) VALUES(?,?,?)")) {
            for (entity.GhiNhanKham g : cd.getDsGhiNhan()) {
                p.setString(1, cd.getMaPhieuKham());
                p.setString(2, cd.getMaDichVu());
                p.setString(3, g.getMaGhiNhan());
                p.addBatch();
            }
            p.executeBatch();
        }
    }

    /**
     * Đọc các chỉ định cùng ghi nhận liên kết và chi tiết điều trị từng răng.
     * @param maPhieuKham mã phiếu cần tra cứu
     * @return các dịch vụ đã chỉ định, hoặc danh sách rỗng nếu phiếu chưa có chỉ định
     */
    public static ArrayList<ChiDinhDichVu> layTheoPhieu(String maPhieuKham) {
        // Phí khám đã có hóa đơn riêng được tính bằng 0 ở đây để tránh thu hai lần.
        // Với dữ liệu cũ thiếu đơn giá, ưu tiên giá trên hóa đơn gần nhất rồi mới dùng giá niêm yết.
        String sql = "SELECT cd.maPhieuKham, cd.maDichVu, COALESCE(cd.tenDichVu,dv.tenDichVu) AS tenDichVu, cd.soRang,"
                + " CASE WHEN cd.maDichVu = 'DV0001' AND pk.maHoaDonPhiKham IS NOT NULL"
                + " THEN CAST(0 AS decimal(18,2)) ELSE COALESCE(cd.donGia,giaCu.donGia,dv.donGiaNiemYet) END AS donGia, COALESCE(giaCu.soLuong,cd.soLuong) AS soLuong,COALESCE(cd.donViTinh,dv.donViTinh) AS donViTinh,cd.maHangMuc,cd.maGhiNhan, CASE WHEN cd.donGia IS NULL AND giaCu.donGia IS NULL AND NOT (cd.maDichVu='DV0001' AND pk.maHoaDonPhiKham IS NOT NULL) THEN 1 ELSE 0 END AS giaThamKhao,dv.phamViApDung"
                + " FROM ChiDinhDichVu cd JOIN DichVu dv ON dv.maDichVu = cd.maDichVu"
                + " JOIN PhieuKham pk ON pk.maPhieuKham = cd.maPhieuKham"
                + " OUTER APPLY (SELECT TOP 1 ct.donGia,ct.soLuong FROM ChiTietHoaDon ct JOIN HoaDon hd ON hd.maHoaDon=ct.maHoaDon WHERE hd.maPhieuKham=cd.maPhieuKham AND ct.maDichVu=cd.maDichVu ORDER BY hd.ngayThu DESC,hd.maHoaDon DESC) giaCu"
                + " WHERE cd.maPhieuKham = ?";
        ArrayList<ChiDinhDichVu> ds = new ArrayList<>();
        Connection con = connectDB.ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, maPhieuKham);
            try (ResultSet rs = pstm.executeQuery()) {
                while (rs.next()) {
                    ChiDinhDichVu cd = new ChiDinhDichVu(rs.getString(1), rs.getString(2));
                    entity.DichVu dv = new entity.DichVu(rs.getString(2));
                    dv.setTenDichVu(rs.getString(3));
                    dv.setPhamViApDung(entity.DichVu.PhamViApDung.valueOf(rs.getString("phamViApDung")));
                    cd.setDichVu(dv);
                    cd.setSoRang(rs.getString(4));
                    cd.setDonGia(rs.getBigDecimal(5));
                    cd.setGiaThamKhao(rs.getBoolean("giaThamKhao"));
                    cd.setSoLuong(rs.getInt(6));
                    cd.setDonViTinh(rs.getString(7));
                    if (rs.getString(8) != null)
                        cd.setHangMuc(new entity.KeHoachDieuTri.HangMuc(rs.getString(8)));
                    if (rs.getString(9) != null)
                        cd.setGhiNhan(new entity.GhiNhanKham(rs.getString(9)));
                    ds.add(cd);
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn ChiDinhDichVu", ex);
        }
        java.util.Map<String, java.util.List<entity.GhiNhanKham>> lienKet = new java.util.HashMap<>();
        try (PreparedStatement p = con.prepareStatement(
                "SELECT l.maDichVu,l.maGhiNhan,g.maHangMuc FROM ChiDinhGhiNhan l JOIN GhiNhanKham g ON g.maGhiNhan=l.maGhiNhan WHERE l.maPhieuKham=?")) {
            p.setString(1, maPhieuKham);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    entity.GhiNhanKham g = new entity.GhiNhanKham(r.getString(2));
                    if (r.getString(3) != null)
                        g.setHangMuc(new entity.KeHoachDieuTri.HangMuc(r.getString(3)));
                    lienKet.computeIfAbsent(r.getString(1), x -> new java.util.ArrayList<>()).add(g);
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi đọc liên kết dịch vụ - ghi nhận", ex);
        }
        for (ChiDinhDichVu cd : ds)
            if (lienKet.containsKey(cd.getMaDichVu()))
                cd.setDsGhiNhan(lienKet.get(cd.getMaDichVu()));
        try {
            DieuTriRang_DAO.nap(con, maPhieuKham, ds);
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi đọc điều trị từng răng. Kiểm tra nâng cấp 037.", ex);
        }
        return ds;
    }

    private ChiDinhDichVu_DAO() {
    }
}
