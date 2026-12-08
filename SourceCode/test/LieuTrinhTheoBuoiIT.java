import bus.*;
import dao.*;
import entity.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Kiểm tra việc ghi nhận từng buổi và tính phí cho liệu trình. */
public class LieuTrinhTheoBuoiIT {
    /**
     * Dừng kịch bản và báo lỗi khi điều kiện kiểm tra không đạt.
     * @param ok điều kiện cần thỏa mãn
     * @param message nội dung thông báo
     */
    static void check(boolean ok,String message) { if (!ok) throw new AssertionError(message); }
    /**
     * So sánh hai số tiền theo giá trị thập phân.
     * @param actual giá trị thực tế
     * @param expected giá trị mong đợi
     */
    static void money(BigDecimal actual,String expected) { check(actual.compareTo(new BigDecimal(expected))==0,actual+" vs "+expected); }
    /**
     * Chạy kịch bản kiểm thử liệu trình theo buổi.
     * @param args tham số dòng lệnh
     */
    public static void main(String[] args) {
        check(Sql.read("SELECT DB_NAME()").rows().getFirst().getFirst().startsWith("N15_Plan_Test_"),"Test DB only");
        var dentist=TaiKhoan_BUS.dangNhap("NV0009","123456");
        var reception=TaiKhoan_BUS.dangNhap("NV0001","123456");
        try { TaiKhoan_BUS.dangNhap("NV0005","123456"); throw new AssertionError("Legacy login"); }
        catch (IllegalArgumentException expected) { check(expected.getMessage().equals(util.MaThongBao.TB01),"Generic login error"); }
        var prices=DichVu_DAO.layDichVuTheoMa("DV0019");
        money(LieuTrinh_BUS.donGia(null,prices,"11"),"500000");
        money(LieuTrinh_BUS.donGia(null,prices,"46"),"1000000");
        money(LieuTrinh_BUS.donGia(null,prices,""),"2000000");
        String tel="09"+String.format("%08d",new java.security.SecureRandom().nextInt(100000000));
        var today=LocalDate.now();
        var patient=BenhNhan_BUS.taoHoSo(reception,"Kiểm thử liệu trình",today.minusYears(24),tel,null,null,null);
        var service=DichVu_DAO.layDichVuTheoMa("DV0021");
        var steps=LieuTrinh_BUS.cacBuoi("DV0021");
        money(steps.stream().map(b->b.chiPhi(service.getDonGiaNiemYet())).reduce(BigDecimal.ZERO,BigDecimal::add),"1500000");
        String invoice=null;
        for(int visit=1;visit<=3;visit++) {
            var visitRow=PhieuKham_BUS.lapPhieuKham(reception,patient,"NV0009","P003","Kiểm thử",null);
            String id=visitRow.getMaPhieuKham();
            HangCho_BUS.tiepNhanVaoKham(dentist,id);
            var pk=KhamBenh_BUS.layPhieuCuaToi(dentist,id);
            List<ChiDinhDichVu> services;
            if(visit==1) {
                var d=new ChiDinhDichVu(id,service.getMaDichVu()); d.setDichVu(service); d.setSoLuong(1);
                d.setDonGia(service.getDonGiaNiemYet()); d.setSoRang("");
                var line=new DieuTriRang("",service.getDonGiaNiemYet()); line.setBuoiLieuTrinh(1);
                d.getChiTietRang().put("",line); services=List.of(d);
            } else services=KhamBenh_BUS.keHoachConLai(dentist,id);
            var line=services.getFirst().getChiTietRang().get("");
            check(line.getBuoiLieuTrinh()==visit,"Next session in sequence");
            line.setTrangThai(visit==3?DieuTriRang.TrangThai.XONG:DieuTriRang.TrangThai.DANG);
            line.getTienTrinh().add(new DieuTriRang.TienTrinh(UUID.randomUUID().toString(),today,"NV0009","NV0009","",line.getTrangThai()));
            if(visit<3) pk.setNgayHenTiep(today.plusDays(visit));
            KhamBenh_BUS.luuKham(dentist,pk,List.of(),services,List.of(),true);
            var next=Sql.read("SELECT maBacSi,choGio,CAST(batDau AS date) FROM LichHen WHERE phieuChiDinh=?",id).rows();
            if(visit==3) check(next.isEmpty(),"No fourth appointment");
            else check(next.size()==1 && next.getFirst().equals(List.of("NV0009","1",today.plusDays(visit).toString())),"One date-only appointment for the treating dentist");
            if(visit==1) {
                invoice=SoThu_BUS.hoaDonCuaPhieu(dentist,id);
                check(SoThu_BUS.choPhepTraTheoDot(reception,invoice),"Package allows installments");
                if(SoThu_BUS.quayDangMo(reception).rows().isEmpty()) SoThu_BUS.nhanCa(reception);
                SoThu_BUS.thu(reception,invoice,new BigDecimal("500000"),"TIEN_MAT");
                money(new BigDecimal(SoThu_BUS.phieuThu(reception,invoice).hoaDon().get(8)),"1000000");
            } else check(SoThu_BUS.hoaDonCuaPhieu(dentist,id)==null,"No second invoice for the same package");
        }
        SoThu_BUS.thu(reception,invoice,new BigDecimal("1000000"),"CHUYEN_KHOAN");
        money(new BigDecimal(SoThu_BUS.phieuThu(reception,invoice).hoaDon().get(8)),"0");
        System.out.println("PASS 3 visits, 2 date-only appointments, one invoice, installments, tariff scopes and generic legacy login");
    }
}
