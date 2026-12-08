import bus.*;
import dao.*;
import entity.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;

/** Kiểm tra các lần thu tiền của cùng hóa đơn qua hai ca làm việc. */
public class NghiepVuHaiCaIT {
    /** Phiên lễ tân dùng trong kiểm thử. */
    static final SessionContext lt=new SessionContext("NV0001","Lễ tân",ChucVu.LE_TAN);

    /** Phiên quản lý dùng trong kiểm thử. */
    static final SessionContext ql=new SessionContext("NV0007","Quản lý",ChucVu.QUAN_LY);
    /** Ngày hiện tại. */
    static final LocalDate today=LocalDate.now();
    /**
     * Dừng kịch bản và báo lỗi khi điều kiện kiểm tra không đạt.
     * @param v giá trị cần xét
     * @param msg nội dung báo lỗi nếu kiểm thử thất bại
     */
    static void check(boolean v,String msg){if(!v) throw new AssertionError(msg);}
    /**
     * Đọc số tiền dạng thập phân dùng để đối chiếu kết quả.
     * @param value giá trị cần xử lý
     * @return số tiền
     */
    static BigDecimal money(String value){return new BigDecimal(value);}
    /**
     * Đối chiếu số tiền thực tế với số tiền mong đợi.
     * @param value giá trị cần xử lý
     * @param expected giá trị mong đợi
     */
    static void amount(String value,String expected){check(money(value).compareTo(money(expected))==0,value+" != "+expected);}
    /**
     * Kiểm tra thao tác bị từ chối như kịch bản dự kiến.
     * @param r thao tác cần thực hiện
     */
    static void reject(Runnable r){
        try {r.run();} catch(IllegalArgumentException|IllegalStateException|SecurityException expected){return;}
        throw new AssertionError("Thao tác đáng lẽ bị từ chối.");
    }
    /**
     * Đọc các số tổng cộng cần đối chiếu trong ca.
     * @return dòng tổng hợp thu chi trong ngày kiểm thử
     */
    static List<String> total(){return DieuHanh_BUS.baoCao(ql,"Thu chi",today,today).rows().getFirst();}
    /**
     * Đọc tổng tiền dịch vụ để đối chiếu kết quả thu.
     * @return số tiền
     */
    static BigDecimal serviceTotal(){
        return DieuHanh_BUS.baoCao(ql,"Theo dịch vụ",today,today).rows().stream().map(r->money(r.get(1))).reduce(BigDecimal.ZERO,BigDecimal::add);
    }
    /**
     * Chạy kịch bản kiểm thử nghiệp vụ hai ca.
     * @param args tham số dòng lệnh
     */
    public static void main(String[] args) throws Exception {
        String db=Sql.read("SELECT DB_NAME()").rows().getFirst().getFirst();
        check(db.startsWith("N15_Plan_Test_"),"Yêu cầu CSDL thử riêng.");
        check(Sql.read("""
                SELECT h.maHoaDon FROM HoaDon h JOIN SoHoaDon v ON h.maHoaDon=v.maHoaDon
                CROSS APPLY (SELECT SUM(thanhTien) tongCu FROM ChiTietHoaDon d WHERE d.maHoaDon=h.maHoaDon)t
                WHERE LEN(h.maHoaDon)=12 AND h.daThanhToan=1 AND t.tongCu IS NOT NULL AND v.daThu<>t.tongCu
                """).rows().isEmpty(),"Đối chiếu hóa đơn cũ sau nâng cấp");
        String token=UUID.randomUUID().toString().substring(0,8);
        String phone="09"+String.format("%08d",new java.security.SecureRandom().nextInt(100000000));
        var doctor=NhanVien_BUS.themNhanVien(ql,"Nha sĩ thử "+token,phone,today.minusYears(32),true,null,ChucVu.BAC_SI);
        NhanVien_BUS.taoTaiKhoan(ql,doctor,doctor.getMaNhanVien(),token);
        var bs=new SessionContext(doctor.getMaNhanVien(),doctor.getHoTen(),ChucVu.BAC_SI);
        String room=Sql.transaction(c->{
            String ma="T"+UUID.randomUUID().toString().substring(0,3);
            Sql.update(c,"INSERT PhongKham(maPhong,tenPhong,dangNhanBenh,maBacSi) VALUES(?,?,1,?)",ma,"Ghế thử "+token,bs.getMaNhanVien());
            return ma;
        });
        check(TiepNhan_BUS.bacSiTrongCa(lt).rows().stream().noneMatch(d->d.get(0).equals(bs.getMaNhanVien())),"Bác sĩ ngoài ca");
        var codeTest = LocalDate.of(2098,1,1);
        try(var conn=connectDB.ConnectDB.getInstance().openConnection()) {
            conn.setAutoCommit(false);
            try {
                check(BoDem_DAO.layMaMoi(conn,"LH",codeTest).endsWith("00001"),"Bộ đếm đầu ngày");
                check(BoDem_DAO.layMaMoi(conn,"LH",codeTest).endsWith("00002"),"Bộ đếm trong ngày");
                check(BoDem_DAO.layMaMoi(conn,"LH",codeTest.plusDays(1)).endsWith("00001"),"Đổi ngày");
            } finally {conn.rollback();}
        }
        var bn=BenhNhan_BUS.taoHoSo(lt,"Bệnh nhân thử "+token,today.minusYears(25),phone,null,"TP.HCM","Dị ứng mẫu","Nữ");
        check(bn.getMaBenhNhan().matches("BN[0-9]{6}"),"Mã BN");
        reject(()->BenhNhan_BUS.taoHoSo(lt,"Trùng",today.minusYears(20),phone,null,null,null));
        reject(()->PhieuKham_BUS.lapPhieuKham(lt,bn,bs.getMaNhanVien(),room,"",null));
        DieuHanh_BUS.xepCa(ql,bs.getMaNhanVien(),today,TiepNhan_BUS.caLuc(LocalTime.now()),token,room);
        check(TiepNhan_BUS.bacSiTrongCa(lt).rows().stream().anyMatch(d->d.get(0).equals(bs.getMaNhanVien()) && d.get(2).equals(room)),"Phòng trực bác sĩ");
        String override=TiepNhan_BUS.phong(lt).rows().stream().map(List::getFirst).filter(p->!p.equals(room) &&
                Sql.read("SELECT 1 FROM PhieuKham WHERE maPhong=? AND trangThai='DANG_KHAM'",p).rows().isEmpty()).findFirst().orElse(room);
        var preview=TiepNhan_BUS.soDuKien(lt,override);
        check(TiepNhan_BUS.hoSo(lt,"").rows().isEmpty(),"Ẩn hồ sơ");
        // Dùng khung giờ chưa có bệnh nhân để có thể chạy lại trên cùng CSDL thử.
        LocalDateTime start=LocalDateTime.now().plusMinutes(5).withSecond(0).withNano(0);
        if (start.isBefore(today.atTime(7,0))) start=today.atTime(7,0);
        var booked=DieuHanh_BUS.lichHen(lt,today).rows();
        while(true){
            LocalDateTime probe=start;
            if(booked.stream().noneMatch(r->r.get(3).equals(bs.getMaNhanVien()) &&
                    !Set.of("Đã hủy","Vắng mặt").contains(r.get(7)) && !r.get(5).isBlank() && LocalTime.parse(r.get(5)).equals(probe.toLocalTime()))) break;
            start=start.plusMinutes(30);
        }
        final var slot=start;
        DieuHanh_BUS.hen(lt,null,bn.getMaBenhNhan(),bs.getMaNhanVien(),slot,slot.plusMinutes(30),token);
        reject(()->DieuHanh_BUS.hen(lt,null,bn.getMaBenhNhan(),bs.getMaNhanVien(),slot.plusMinutes(10),slot.plusMinutes(40),token));
        String lh=DieuHanh_BUS.lichHen(lt,today).rows().stream().filter(r->r.get(8).equals(token)).findFirst().orElseThrow().getFirst();
        DieuHanh_BUS.hen(lt,lh,bn.getMaBenhNhan(),bs.getMaNhanVien(),slot,slot.plusMinutes(30),token,"Đặt lịch trước");
        check(!TiepNhan_BUS.hoSo(lt,phone).rows().getFirst().get(6).isBlank(),"Thẻ hẹn trong ngày");
        check(TiepNhan_BUS.lichCuaKhach(lt,bn.getMaBenhNhan()).rows().getFirst().get(1).equals(bs.getMaNhanVien()),"Bác sĩ đã hẹn");
        Callable<PhieuKham> nhan=()->{try{return PhieuKham_BUS.lapPhieuKham(lt,bn,bs.getMaNhanVien(),override,"",lh);}
            catch(IllegalStateException expected){return null;}};
        PhieuKham pk;
        try(var pool=Executors.newFixedThreadPool(2)){
            var a=pool.submit(nhan);var b=pool.submit(nhan);
            var mot=a.get();var hai=b.get();check((mot==null)!=(hai==null),"Chặn hai quầy cùng tiếp nhận");pk=mot!=null?mot:hai;
        }
        check(pk.getMaPhieuKham().equals(preview.get(0)) && pk.getMaPhong().equals(override),"Đổi ghế, mã phiếu");
        check(DieuHanh_BUS.lichHen(lt,today).rows().stream().anyMatch(h->h.get(0).equals(lh)&&h.get(7).equals("Đã tới quầy")&&h.get(9).equals(pk.getMaPhieuKham())),"Đồng bộ tới quầy");
        String id=pk.getMaPhieuKham();
        check(id.matches("PK[0-9]{13}"),"Mã phiếu");check(SoThu_BUS.hoaDonCuaPhieu(bs,id)==null,"Thu trước khám");
        var bsKhac=new SessionContext("NV0003","Khác",ChucVu.BAC_SI);
        reject(()->HangCho_BUS.tiepNhanVaoKham(bsKhac,id));
        HangCho_BUS.tiepNhanVaoKham(bs,id);
        reject(()->PhieuKham_BUS.lapPhieuKham(lt,bn,bs.getMaNhanVien(),room,"Trùng",null));
        var bn2=BenhNhan_BUS.taoHoSo(lt,"Khách đợi "+token,today.minusYears(22),"08"+phone.substring(2),null,null,null);
        var tiep=PhieuKham_BUS.lapPhieuKham(lt,bn2,bs.getMaNhanVien(),room,"Kiểm tra ghế",null);
        reject(()->HangCho_BUS.tiepNhanVaoKham(bs,tiep.getMaPhieuKham()));
        var dvR=DichVu_BUS.themDichVu(ql,"DV từng răng "+token,"300000","Thử",DichVu.PhamViApDung.THEO_RANG);
        Sql.transaction(c -> Sql.update(c, "UPDATE DichVu SET donViTinh=N'Gói' WHERE maDichVu=?", dvR.getMaDichVu()));
        var dvL=DichVu_BUS.themDichVu(ql,"DV một lần "+token,"150000","Thử",DichVu.PhamViApDung.TOAN_CANH);
        var r=new ChiDinhDichVu(id,dvR.getMaDichVu());r.setSoRang("11,12");r.setSoLuong(1);
        var l=new ChiDinhDichVu(id,dvL.getMaDichVu());l.setSoLuong(1);
        Sql.transaction(c->Sql.update(c,"INSERT GiaDichVuViTri(maDichVu,viTri,gia) VALUES(?,?,?)",dvR.getMaDichVu(),"12",new BigDecimal("250000")));
        for (var tooth : List.of("11","12")) {
            var line=new DieuTriRang(tooth,LieuTrinh_BUS.donGia(null,dvR,tooth));
            line.setTrangThai(tooth.equals("12") ? DieuTriRang.TrangThai.DANG : DieuTriRang.TrangThai.XONG);
            r.getChiTietRang().put(tooth,line);
        }
        var exam=KhamBenh_BUS.layPhieuCuaToi(bs,id);exam.setChanDoan("Khám kiểm thử");exam.setNgayHenTiep(today.plusWeeks(1));
        KhamBenh_BUS.luuKham(bs,exam,List.of(),List.of(r,l),List.of(),true,Map.of());
        check(DieuHanh_BUS.lichHen(lt,today.plusWeeks(1)).rows().stream().anyMatch(h->h.get(1).equals(bn.getMaBenhNhan()) && h.get(7).equals("Đặt lịch trước") && h.get(14).equals("1")),"Tự lên lịch tái khám chờ xác nhận giờ");
        reject(()->KhamBenh_BUS.hoanTat(bs,id));
        String hd=SoThu_BUS.hoaDonCuaPhieu(bs,id);
        check(SoThu_BUS.dong(lt,hd).rows().size()==3,"Phải có ba dòng điều trị");
        reject(()->SoThu_BUS.giamGia(lt,hd,money("10000")));
        SoThu_BUS.giamGia(ql,hd,money("10000"));
        SoThu_BUS.giamGia(ql,hd,BigDecimal.ZERO);
        SoThu_BUS.moLai(ql,hd,"Điều chỉnh trước thu");
        reject(()->SoThu_BUS.giamGia(ql,hd,money("100")));
        KhamBenh_BUS.luuKham(bs,KhamBenh_BUS.layPhieuCuaToi(bs,id),List.of(),List.of(r,l),List.of(),true,
            Map.of());
        check(hd.equals(SoThu_BUS.hoaDonCuaPhieu(bs,id)),"Giữ mã HD khi mở lại");
        var existing=Sql.read("SELECT maNhanVien FROM CaThuNgan WHERE trangThai='DANG_MO'").rows();
        if(!existing.isEmpty()) SoThu_BUS.chot(new SessionContext(existing.getFirst().getFirst(),"Lễ tân thử",ChucVu.LE_TAN),"NV0007");
        if(SoThu_BUS.lichNhanCa(lt).rows().isEmpty())DieuHanh_BUS.xepCa(ql,lt.getMaNhanVien(),today,TiepNhan_BUS.caLuc(LocalTime.now()),"Kiểm thử hai ca");
        var before=total();var services=serviceTotal();
        SoThu_BUS.nhanCa(lt);SoThu_BUS.thu(lt,hd,money("200000"),"TIEN_MAT");SoThu_BUS.chot(lt,"NV0007");
        reject(()->SoThu_BUS.moLai(ql,hd,"Sau thu"));
        var caA=SoThu_BUS.ca(lt).rows().getFirst();amount(caA.get(4),"200000");amount(caA.get(7),"200000");
        var partial=SoThu_BUS.danhSach(lt,hd,"Còn nợ",today,today).rows().getFirst();amount(partial.get(6),"500000");
        check(SoThu_BUS.bangKe(lt,caA.get(0)).rows().size()==1,"Bảng kê đúng ca");
        check(SoThu_BUS.conNo(lt,phone).rows().getFirst().get(0).equals(hd),"Tra công nợ theo SĐT");
        SoThu_BUS.nhanCa(lt);
        reject(()->SoThu_BUS.thu(lt,hd,money("200000"),"TIEN_MAT",money("700000")));
        SoThu_BUS.thu(lt,hd,money("350000"),"CHUYEN_KHOAN");
        reject(()->SoThu_BUS.thu(lt,hd,money("160000"),"TIEN_MAT"));
        var gate=new CountDownLatch(1);
        Callable<Boolean> last=()->{gate.await();try{SoThu_BUS.thu(lt,hd,money("150000"),"TIEN_MAT");return true;}catch(IllegalArgumentException e){return false;}};
        try(var pool=Executors.newFixedThreadPool(2)){
            var a=pool.submit(last);var b=pool.submit(last);gate.countDown();check(a.get()!=b.get(),"Thu trùng dư nợ cuối");
        }
        SoThu_BUS.chot(lt,"NV0007");var caB=SoThu_BUS.ca(lt).rows().getFirst();
        amount(caB.get(5),"350000");amount(caB.get(4),"150000");amount(caB.get(6),"0");amount(caB.get(7),"500000");
        reject(()->Sql.transaction(c->Sql.update(c,"UPDATE DotThanhToan SET soTien=1 WHERE maHoaDon=?",hd)));
        reject(()->Sql.transaction(c->Sql.update(c,"INSERT DotThanhToan(maHoaDon,soTien,hinhThuc,maNhanVien,maCa) VALUES(?,1,'THE',?,?)",hd,lt.getMaNhanVien(),caA.get(0))));
        check(SoThu_BUS.conNo(lt,phone).rows().isEmpty(),"Tất toán xóa khỏi danh sách công nợ");
        check(SoThu_BUS.bangKe(lt,caB.get(0)).rows().size()==2,"Ca B chỉ liệt kê hai đợt");
        check(SoThu_BUS.dot(lt,hd).rows().size()==3,"Số đợt thu");
        check(KhamBenh_BUS.layPhieuCuaToi(bs,id).getTrangThai()==TrangThaiPhieuKham.DA_THU_DU,"Trạng thái phiếu");
        var receipt=SoThu_BUS.phieuThu(lt,hd);
        amount(receipt.hoaDon().get(7),"700000");amount(receipt.hoaDon().get(8),"0");
        check(receipt.dotThu().rows().size()==3,"Hóa đơn in đủ lịch sử thu");
        var xlsx=java.nio.file.Files.createTempFile("kiem-tra-ca-", ".xlsx");
        try {
            util.BangKeCaExcel.luu(xlsx,caB,SoThu_BUS.bangKe(lt,caB.get(0)).rows());
            try(var zip=new java.util.zip.ZipFile(xlsx.toFile())){
                var sheet=javax.xml.parsers.DocumentBuilderFactory.newInstance().newDocumentBuilder()
                        .parse(zip.getInputStream(zip.getEntry("xl/worksheets/sheet1.xml")));
                var xpath=javax.xml.xpath.XPathFactory.newInstance().newXPath();
                amount(xpath.evaluate("//c[@r='G12']/v",sheet),"150000");
                amount(xpath.evaluate("//c[@r='H12']/v",sheet),"350000");
                amount(xpath.evaluate("//c[@r='I12']/v",sheet),"500000");
            }
        } finally {java.nio.file.Files.deleteIfExists(xlsx);}
        var item=DieuHanh_BUS.hang(ql).rows().getFirst();
        DieuHanh_BUS.nhap(ql,today,"Nhà cung cấp thử",List.of(new DieuHanh_BUS.DongNhap(item.get(0),"Dụng cụ",2,money("60000"))));
        DieuHanh_BUS.chi(ql,today,"Phiếu chi thử",money("30000"));
        for(String loai: List.of("Theo tháng","Theo ngày","Theo nha sĩ","Dịch vụ phổ biến","Bệnh nhân và lượt khám","Chứng từ chi"))
            check(!DieuHanh_BUS.baoCao(ql,loai,today,today).rows().isEmpty(),loai);
        LocalDate ngayLam=today.plusDays(50);
        while(!DieuHanh_BUS.lichLam(bs,ngayLam).rows().isEmpty()) ngayLam=ngayLam.plusWeeks(1);
        final var caLam=ngayLam;
        DieuHanh_BUS.xepCa(ql,bs.getMaNhanVien(),caLam,"Sáng",token);
        reject(()->DieuHanh_BUS.xepCa(ql,bs.getMaNhanVien(),caLam,"Sáng",token));
        check(DieuHanh_BUS.lichLam(bs,caLam).rows().size()==1,"Lịch cá nhân");
        var after=total();
        for(int i=0;i<3;i++) amount(money(after.get(i)).subtract(money(before.get(i))).toPlainString(),List.of("700000","150000","550000").get(i));
        amount(serviceTotal().subtract(services).toPlainString(),"700000");
        System.out.printf("PASS %s %s %s -- 3 dong, 3 dot; ca A 200000, ca B 500000; thu 700000, chi 150000, so du 550000%n",bn.getMaBenhNhan(),id,hd);
    }
}
