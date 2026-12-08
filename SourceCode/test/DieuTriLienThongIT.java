import bus.*;
import dao.*;
import entity.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

/** Kiểm thử dữ liệu điều trị từ ghi nhận khám đến tính phí và hẹn tái khám. */
public class DieuTriLienThongIT {
    /**
     * Dừng kịch bản và báo lỗi khi điều kiện kiểm tra không đạt.
     * @param ok điều kiện cần thỏa mãn
     * @param message nội dung thông báo
     */
    static void check(boolean ok,String message) { if(!ok) throw new AssertionError(message); }
    /**
     * Kiểm tra thao tác bị từ chối như kịch bản dự kiến.
     * @param action thao tác cần thực hiện
     */
    static void reject(Runnable action) {
        try {action.run();} catch(IllegalArgumentException|IllegalStateException|SecurityException ex) {return;}
        throw new AssertionError("Expected rejection");
    }
    /**
     * Chạy kịch bản kiểm thử điều trị liên thông.
     * @param args tham số dòng lệnh
     */
    public static void main(String[] args) {
        check(Sql.read("SELECT DB_NAME()").rows().getFirst().getFirst().startsWith("N15_Plan_Test_037_"),"Test database only");
        var lt=new SessionContext("NV0001","Lễ tân",ChucVu.LE_TAN);
        var ql=new SessionContext("NV0007","Quản lý",ChucVu.QUAN_LY);
        String token=UUID.randomUUID().toString().substring(0,8);
        String phone="09"+String.format("%08d",new java.security.SecureRandom().nextInt(100000000));
        var nv=NhanVien_BUS.themNhanVien(ql,"Nha sĩ răng "+token,phone,LocalDate.now().minusYears(30),true,null,ChucVu.BAC_SI);
        NhanVien_BUS.taoTaiKhoan(ql,nv,nv.getMaNhanVien(),token);
        var bs=new SessionContext(nv.getMaNhanVien(),nv.getHoTen(),ChucVu.BAC_SI);
        String room=Sql.transaction(c->{String r="X"+token.substring(0,3);Sql.update(c,"INSERT PhongKham(maPhong,tenPhong,dangNhanBenh,maBacSi) VALUES(?,?,1,?)",r,"Ghế "+token,nv.getMaNhanVien());return r;});
        DieuHanh_BUS.xepCa(ql,nv.getMaNhanVien(),LocalDate.now(),TiepNhan_BUS.caLuc(LocalTime.now()),"",room);
        var bn=BenhNhan_BUS.taoHoSo(lt,"Khách răng "+token,LocalDate.now().minusYears(20),phone,null,null,null);
        var bn2=BenhNhan_BUS.taoHoSo(lt,"Khách sau "+token,LocalDate.now().minusYears(20),"08"+phone.substring(2),null,null,null);
        var pk=PhieuKham_BUS.lapPhieuKham(lt,bn,nv.getMaNhanVien(),room,"Sâu răng",null);
        var pk2=PhieuKham_BUS.lapPhieuKham(lt,bn2,nv.getMaNhanVien(),room,"Kiểm tra",null);
        Sql.transaction(c->Sql.update(c,"DELETE LichLam WHERE maNhanVien=? AND ngay=?",nv.getMaNhanVien(),LocalDate.now()));
        reject(()->HangCho_BUS.tiepNhanVaoKham(bs,pk.getMaPhieuKham()));
        check(KhamBenh_BUS.layPhieuCuaToi(bs,pk.getMaPhieuKham()).getTrangThai()==TrangThaiPhieuKham.CHO_KHAM,"Missing shift must not invite or mutate visit");
        DieuHanh_BUS.xepCa(ql,nv.getMaNhanVien(),LocalDate.now(),TiepNhan_BUS.caLuc(LocalTime.now()),"",room);
        reject(()->HangCho_BUS.tiepNhanVaoKham(bs,pk2.getMaPhieuKham()));
        HangCho_BUS.tiepNhanVaoKham(bs,pk.getMaPhieuKham());
        var dv=DichVu_BUS.themDichVu(ql,"Thủ thuật "+token,"300000","Demo",DichVu.PhamViApDung.THEO_RANG);
        Sql.transaction(c->Sql.update(c,"INSERT GiaDichVuViTri(maDichVu,viTri,gia) VALUES(?, '12',250000),(?, '51',100000)",dv.getMaDichVu(),dv.getMaDichVu()));
        var d=new ChiDinhDichVu(pk.getMaPhieuKham(),dv.getMaDichVu());d.setDichVu(dv);d.setSoRang("11,12,51");d.setSoLuong(3);
        for(var code:List.of("11","12","51")) {
            var r=new DieuTriRang(code,new BigDecimal(code.equals("11")?"300000":code.equals("12")?"250000":"100000"));
            r.setTinhTrang("Sâu răng");r.setTrangThai(code.equals("51")?DieuTriRang.TrangThai.CHO:DieuTriRang.TrangThai.XONG);
            if (code.equals("11"))
                r.getTienTrinh().add(new DieuTriRang.TienTrinh("f"+UUID.randomUUID().toString().substring(1),LocalDate.now(),nv.getMaNhanVien(),nv.getMaNhanVien(),"Bắt đầu",DieuTriRang.TrangThai.DANG));
            if(!code.equals("51")) r.getTienTrinh().add(new DieuTriRang.TienTrinh(UUID.randomUUID().toString(),LocalDate.now(),nv.getMaNhanVien(),nv.getMaNhanVien(),"",r.getTrangThai()));
            d.getChiTietRang().put(code,r);
        }
        var p=KhamBenh_BUS.layPhieuCuaToi(bs,pk.getMaPhieuKham());p.setChanDoan("Sâu răng");
        p.setTenDonThuoc("Đơn thuốc kiểm thử");
        var t=new ChiTietCapThuoc(p.getMaPhieuKham(),KhamBenh_BUS.danhSachThuoc(bs).getFirst().getMaThuoc(),2,"Hướng dẫn kiểm thử");
        p.setNgayHenTiep(LocalDate.now().minusDays(1));
        reject(()->KhamBenh_BUS.luuKham(bs,p,List.of(),List.of(d),List.of(t),false));
        p.setNgayHenTiep(null);
        KhamBenh_BUS.luuKham(bs,p,List.of(),List.of(d),List.of(t),false);
        check(KhamBenh_BUS.donThuocLichSu(bs,bn.getMaBenhNhan(),0).stream()
                .anyMatch(x->x.getMaPhieuKham().equals(p.getMaPhieuKham())),"Prescription list uses stable patient ID");
        var saved=KhamBenh_BUS.layChiDinhCuaToi(bs,p.getMaPhieuKham()).getFirst();
        check(saved.getChiTietRang().size()==3,"Save all teeth including primary teeth");
        check(saved.getChiTietRang().get("12").getGia().compareTo(new BigDecimal("250000"))==0,"Retain independent tooth price");
        check(saved.getChiTietRang().get("11").getTienTrinh().equals(d.getChiTietRang().get("11").getTienTrinh()),"Preserve same-day progress order");
        check(saved.getThanhTien().compareTo(new BigDecimal("550000"))==0,"Only completed work is billable");
        reject(()->KhamBenh_BUS.luuKham(bs,p,List.of(),List.of(),List.of(t),false));
        var protectedTooth = saved.getChiTietRang().remove("11");saved.setSoRang("12,51");saved.setSoLuong(2);
        reject(()->KhamBenh_BUS.luuKham(bs,p,List.of(),List.of(saved),List.of(t),false));
        saved.getChiTietRang().put("11",protectedTooth);saved.setSoRang("11,12,51");saved.setSoLuong(3);
        protectedTooth.setTrangThai(DieuTriRang.TrangThai.HUY);
        reject(()->KhamBenh_BUS.luuKham(bs,p,List.of(),List.of(saved),List.of(t),false));
        protectedTooth.setTrangThai(DieuTriRang.TrangThai.XONG);
        var wrongStatus = new DieuTriRang.TienTrinh(UUID.randomUUID().toString(),LocalDate.now(),nv.getMaNhanVien(),nv.getMaNhanVien(),"",DieuTriRang.TrangThai.HUY);
        protectedTooth.getTienTrinh().add(wrongStatus);
        reject(()->KhamBenh_BUS.luuKham(bs,p,List.of(),List.of(saved),List.of(t),false));
        protectedTooth.getTienTrinh().removeLast();
        Collections.reverse(protectedTooth.getTienTrinh());
        reject(()->KhamBenh_BUS.luuKham(bs,p,List.of(),List.of(saved),List.of(t),false));
        Collections.reverse(protectedTooth.getTienTrinh());
        saved.getChiTietRang().get("11").setGia(new BigDecimal("-1"));
        reject(()->KhamBenh_BUS.luuKham(bs,p,List.of(),List.of(saved),List.of(t),false));
        saved.getChiTietRang().get("11").setGia(new BigDecimal("300000"));
        KhamBenh_BUS.luuKham(bs,p,List.of(),List.of(saved),List.of(t),true,Map.of(),new BigDecimal("550000"));
        String hd=SoThu_BUS.hoaDonCuaPhieu(bs,p.getMaPhieuKham());
        check(SoThu_BUS.dong(lt,hd).rows().size()==2,"Reception has two completed tooth lines");
        check(SoThu_BUS.conNo(lt,phone).rows().isEmpty(),"Unpaid new invoice only in checkout");
        check(!SoThu_BUS.danhSach(lt,hd,"Chưa thanh toán",null,null).rows().isEmpty(),"No date restriction");
        check(KhamBenh_BUS.layThuocLichSu(bs,p.getMaPhieuKham()).size()==1,"Prescription persisted");
        check(KhamBenh_BUS.layPhieuCuaToi(bs,p.getMaPhieuKham()).getTenDonThuoc().equals("Đơn thuốc kiểm thử"),"Prescription title persisted");
        check(KhamBenh_BUS.lichSu(bs,bn.getMaBenhNhan(),null,null,0).getFirst().getMaBenhNhan().equals(bn.getMaBenhNhan()),"Stable patient identity");
        HangCho_BUS.tiepNhanVaoKham(bs,pk2.getMaPhieuKham());
        var other=KhamBenh_BUS.layPhieuCuaToi(bs,pk2.getMaPhieuKham());other.setChanDoan("Khám định kỳ");
        KhamBenh_BUS.luuKham(bs,other,List.of(),List.of(),List.of(),true);
        var next=PhieuKham_BUS.lapPhieuKham(lt,bn,nv.getMaNhanVien(),room,"Tiếp tục",null);
        HangCho_BUS.tiepNhanVaoKham(bs,next.getMaPhieuKham());
        var pending=KhamBenh_BUS.keHoachConLai(bs,next.getMaPhieuKham());
        check(pending.size()==1 && pending.getFirst().getChiTietRang().keySet().equals(Set.of("51")),"Continue only unfinished tooth");
        var remaining=pending.getFirst().getChiTietRang().get("51");remaining.setTrangThai(DieuTriRang.TrangThai.XONG);
        remaining.getTienTrinh().add(new DieuTriRang.TienTrinh(UUID.randomUUID().toString(),LocalDate.now(),"NV0003",nv.getMaNhanVien(),"",DieuTriRang.TrangThai.XONG));
        var nextData=KhamBenh_BUS.layPhieuCuaToi(bs,next.getMaPhieuKham());nextData.setChanDoan("Tiếp tục điều trị");
        reject(()->KhamBenh_BUS.luuKham(bs,nextData,List.of(),pending,List.of(),true));
        remaining.getTienTrinh().clear();
        remaining.getTienTrinh().add(new DieuTriRang.TienTrinh(UUID.randomUUID().toString(),LocalDate.now(),bs.getMaNhanVien(),bs.getMaNhanVien(),"",DieuTriRang.TrangThai.XONG));
        KhamBenh_BUS.luuKham(bs,nextData,List.of(),pending,List.of(),true,Map.of(),new BigDecimal("100000"));
        check(KhamBenh_BUS.layChiDinhCuaToi(bs,nextData.getMaPhieuKham()).getFirst().getChiTietRang().get("51").getTienTrinh().getFirst().bacSi().equals(bs.getMaNhanVien()),"Treating dentist matches visit");
        var slot=LocalDate.now().plusDays(1).atTime(9,0);
        DieuHanh_BUS.xepCa(ql,nv.getMaNhanVien(),slot.toLocalDate(),"Sáng","",room);
        DieuHanh_BUS.hen(lt,null,bn.getMaBenhNhan(),nv.getMaNhanVien(),slot,slot.plusMinutes(30),token);
        reject(()->DieuHanh_BUS.hen(lt,null,bn.getMaBenhNhan(),nv.getMaNhanVien(),slot.plusMinutes(10),slot.plusMinutes(40),token));
        reject(()->DieuHanh_BUS.hen(lt,null,bn.getMaBenhNhan(),nv.getMaNhanVien(),slot.minusDays(2),slot.minusDays(2).plusMinutes(30),token));
        String suggestion=DieuHanh_BUS.kiemTraLichTrong(lt,null,nv.getMaNhanVien(),slot,slot.plusMinutes(30));
        check(suggestion.contains("09:30")||suggestion.contains("Bác sĩ có lịch trống"),"Suggest next complete free interval or available dentists");
        check(!suggestion.contains("("+nv.getMaNhanVien()+")"),"Busy dentist not suggested as available");
        var legacyPatient=BenhNhan_BUS.taoHoSo(lt,"Khách mã cũ "+token,LocalDate.now().minusYears(28),"07"+phone.substring(2),null,null,null);
        var legacyVisit=PhieuKham_BUS.lapPhieuKham(lt,legacyPatient,nv.getMaNhanVien(),room,"Lượt mã cũ",null);
        String legacyId="PK"+Long.toString(System.currentTimeMillis()).substring(3);
        Sql.transaction(c->Sql.update(c,"UPDATE PhieuKham SET maPhieuKham=? WHERE maPhieuKham=?",legacyId,legacyVisit.getMaPhieuKham()));
        HangCho_BUS.tiepNhanVaoKham(bs,legacyId);
        var legacyData=KhamBenh_BUS.layPhieuCuaToi(bs,legacyId);legacyData.setChanDoan("Lượt cũ kiểm thử");
        KhamBenh_BUS.luuKham(bs,legacyData,List.of(),List.of(),List.of(),true);
        var legacy=List.of(legacyId,legacyPatient.getMaBenhNhan());
        String origin=UUID.randomUUID().toString();
        Sql.transaction(c->{
            Sql.update(c,"INSERT ChiDinhDichVu(maPhieuKham,maDichVu,soRang,soLuong,donGia) VALUES(?,?,'48',1,200000)",legacy.get(0),dv.getMaDichVu());
            Sql.update(c,"INSERT ChiTietDieuTriRang(maPhieuKham,maDichVu,soRang,donGia,tinhTrang,trangThai,maKeHoach) VALUES(?,?,'48',200000,N'Sâu răng','CHO',?)",legacy.get(0),dv.getMaDichVu(),origin);
            return null;
        });
        var oldPatient=BenhNhan_BUS.layBenhNhanTheoMa(legacy.get(1));
        var follow=PhieuKham_BUS.lapPhieuKham(lt,oldPatient,nv.getMaNhanVien(),room,"Tiếp tục mã cũ",null);
        HangCho_BUS.tiepNhanVaoKham(bs,follow.getMaPhieuKham());
        var oldPlan=KhamBenh_BUS.keHoachConLai(bs,follow.getMaPhieuKham());
        check(oldPlan.stream().anyMatch(x->x.getChiTietRang().values().stream().anyMatch(rang->rang.getMaKeHoach().equals(origin))),"Continue 12-character legacy visit");
        oldPlan.forEach(x->x.getChiTietRang().values().forEach(rang->rang.setTrangThai(DieuTriRang.TrangThai.XONG)));
        var followData=KhamBenh_BUS.layPhieuCuaToi(bs,follow.getMaPhieuKham());followData.setChanDoan("Kiểm tra mã cũ");
        followData.setNgayHenTiep(slot.toLocalDate());
        KhamBenh_BUS.luuKham(bs,followData,List.of(),oldPlan,List.of(),false);
        var placeholder=Sql.read("SELECT maLich FROM LichHen WHERE phieuChiDinh=? AND choGio=1",followData.getMaPhieuKham()).rows().getFirst().getFirst();
        DieuHanh_BUS.henTaiKhamCoGio(bs,followData.getMaPhieuKham(),bs.getMaNhanVien(),slot.plusHours(1),slot.plusHours(1).plusMinutes(30),"Hẹn từ màn bác sĩ");
        var linked=Sql.read("SELECT maLich,choGio FROM LichHen WHERE phieuChiDinh=?",followData.getMaPhieuKham()).rows();
        check(linked.size()==1&&linked.getFirst().getFirst().equals(placeholder)&&linked.getFirst().get(1).equals("0"),"Doctor resolves existing follow-up placeholder without duplicate");
        reject(()->DieuHanh_BUS.henTaiKhamCoGio(bs,followData.getMaPhieuKham(),bs.getMaNhanVien(),slot.plusHours(2),slot.plusHours(2).plusMinutes(30),"Duplicate"));
        var another=new SessionContext("NV0003","Nha sĩ khác",ChucVu.BAC_SI);
        reject(()->DieuHanh_BUS.hen(another,null,bn.getMaBenhNhan(),bs.getMaNhanVien(),slot.plusHours(2),slot.plusHours(2).plusMinutes(30),"Patient not assigned"));
        check(KhamBenh_BUS.layPhieuLichSu(bs,legacy.get(0)).getMaBenhNhan().equals(oldPatient.getMaBenhNhan()),"Authorized historical prescription access across dentists");
        KhamBenh_BUS.luuKham(bs,followData,List.of(),oldPlan,List.of(),true);
        check(KhamBenh_BUS.keHoachConLai(bs,follow.getMaPhieuKham()).stream().noneMatch(x->x.getChiTietRang().values().stream().anyMatch(rang->rang.getMaKeHoach().equals(origin))),"Completed legacy plan no longer offered");
        System.out.println("PASS per-tooth prices, draft reload, pending work, primary teeth, append-only progress, prescription, checkout, FIFO, missing shift, historical access, doctor follow-up permissions, placeholder resolution, booking conflicts and wait suggestion");
    }
}
