import bus.*;
import dao.*;
import entity.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;

/** Kiểm thử sự liên thông giữa hồ sơ, lịch hẹn và các nghiệp vụ tại quầy. */
public class LeTanLienThongIT {
    /** Phiên quản lý dùng trong kiểm thử. */
    static final SessionContext manager=new SessionContext("NV0007","Quản lý",ChucVu.QUAN_LY);
    /** Ngày hiện tại. */
    static final LocalDate today=LocalDate.now();
    /**
     * Dừng kịch bản và báo lỗi khi điều kiện kiểm tra không đạt.
     * @param ok điều kiện cần thỏa mãn
     * @param why mô tả điều kiện cần kiểm thử
     */
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    /**
     * Kiểm tra thao tác bị từ chối như kịch bản dự kiến.
     * @param r thao tác cần thực hiện
     */
    static void reject(Runnable r){boolean rejected=false;try{r.run();}catch(IllegalArgumentException|IllegalStateException|SecurityException ex){rejected=true;}check(rejected,"Expected rejection");}
    /**
     * Đọc số tiền dạng thập phân dùng để đối chiếu kết quả.
     * @param n giá trị cần xét
     * @return số tiền
     */
    static BigDecimal money(String n){return new BigDecimal(n);}
    /**
     * Tạo số điện thoại cho hồ sơ kiểm thử.
     * @return số điện thoại mẫu cho lần kiểm thử
     */
    static String phone(){return "09"+String.format("%08d",new java.security.SecureRandom().nextInt(100000000));}
    /**
     * Tạo nhân viên kiểm thử và phiên làm việc theo chức vụ đã chọn.
     * @param token chuỗi phân biệt dữ liệu của lần kiểm thử
     * @param role vai trò
     * @return phiên đăng nhập của nhân viên
     */
    static SessionContext employee(String token,ChucVu role) {
        var n=NhanVien_BUS.themNhanVien(manager,"LTIT "+role+" "+token,phone(),today.minusYears(30),true,null,role);
        NhanVien_BUS.taoTaiKhoan(manager,n,n.getMaNhanVien(),token);return new SessionContext(n.getMaNhanVien(),n.getHoTen(),role);
    }
    /**
     * Tạo lịch hẹn mẫu và trả mã để kiểm tra bước tiếp nhận.
     * @param bs phiên đăng nhập của nhân viên
     * @param bn bệnh nhân
     * @param start điểm bắt đầu
     * @param placeholder nội dung gợi ý khi trống
     * @return mã lịch hẹn vừa tạo
     */
    static String appointment(SessionContext bs,BenhNhan bn,LocalDateTime start,boolean placeholder) {
        return Sql.transaction(c->{var id=BoDem_DAO.layMaMoi(c,"LH",today);
            Sql.update(c,"INSERT LichHen(maLich,maBenhNhan,maBacSi,batDau,ketThuc,choGio) VALUES(?,?,?,?,?,?)",id,bn.getMaBenhNhan(),bs.getMaNhanVien(),start,start.plusMinutes(15),placeholder);return id;});
    }
    /**
     * Kiểm tra dữ liệu có chứa giá trị mà kịch bản yêu cầu.
     * @param data dữ liệu cần xử lý
     * @param id mã định danh cần tra cứu
     * @return true nếu tìm thấy mã cần xét
     */
    static boolean contains(Sql.Grid data,String id){return data.rows().stream().anyMatch(r->r.getFirst().equals(id));}
    /**
     * Chốt các ca đang mở trong dữ liệu kiểm thử để chuẩn bị kịch bản thu ngân.
     * @param receptionist phiên đăng nhập của nhân viên
     */
    static void closeOthers(SessionContext receptionist) {
        for(var row:SoThu_BUS.quayDangMo(receptionist).rows())SoThu_BUS.chot(new SessionContext(row.get(1),"Test",ChucVu.LE_TAN),manager.getMaNhanVien());
    }
    /**
     * Chạy kịch bản kiểm thử lễ tân liên thông.
     * @param args tham số dòng lệnh
     */
    public static void main(String[] args)throws Exception {
        check(Sql.read("SELECT DB_NAME()").rows().getFirst().getFirst().startsWith("N15_Plan_Test_037_"),"Isolated DB only");
        String token=UUID.randomUUID().toString().substring(0,8);String shift=TiepNhan_BUS.caLuc(LocalTime.now());
        var lt=employee(token,ChucVu.LE_TAN);var bs=employee(token,ChucVu.BAC_SI);var other=employee(token+"2",ChucVu.BAC_SI);
        String room=Sql.transaction(c->{String id="R"+token.substring(0,3);Sql.update(c,"INSERT PhongKham(maPhong,tenPhong,dangNhanBenh,maBacSi) VALUES(?,?,1,?)",id,"Reception test "+token,bs.getMaNhanVien());return id;});
        closeOthers(lt);
        reject(()->SoThu_BUS.nhanCa(lt));
        reject(()->DieuHanh_BUS.xepCa(lt,lt.getMaNhanVien(),today,shift,"Unauthorized"));
        DieuHanh_BUS.xepCa(manager,lt.getMaNhanVien(),today,shift,"LTIT");
        for(String s:List.of("Sáng","Chiều","Tối"))DieuHanh_BUS.xepCa(manager,bs.getMaNhanVien(),today,s,"LTIT",room);
        DieuHanh_BUS.xepCa(manager,other.getMaNhanVien(),today,shift,"LTIT");
        DieuHanh_BUS.xepCa(manager,bs.getMaNhanVien(),today.plusDays(1),"Sáng","LTIT",room);
        var week=DieuHanh_BUS.lichLam(lt,today).rows();check(week.size()==1&&week.getFirst().get(2).equals(lt.getHoTen()),"Private work timetable");
        reject(()->SoThu_BUS.nhanCa(lt,today.plusDays(1),shift));
        var patient=BenhNhan_BUS.taoHoSo(lt,"LTIT bệnh nhân "+token,today.minusYears(25),phone(),null,null,null);
        var tomorrow=today.plusDays(1).atTime(9,0);
        DieuHanh_BUS.hen(lt,null,patient.getMaBenhNhan(),bs.getMaNhanVien(),tomorrow,tomorrow.plusMinutes(30),token,"Đặt lịch trước");
        var scheduled=DieuHanh_BUS.lichHen(lt,today.plusDays(1)).rows().stream().filter(r->r.get(8).equals(token)).findFirst().orElseThrow();String future=scheduled.get(0);
        check(scheduled.get(7).equals("Đặt lịch trước"),"Only public booking status");
        reject(()->DieuHanh_BUS.doiTrangThaiHen(lt,future,"Đã tới quầy","DA_HEN"));
        DieuHanh_BUS.doiTrangThaiHen(lt,future,"Hủy lịch","DA_HEN");
        reject(()->DieuHanh_BUS.doiTrangThaiHen(lt,future,"Đặt lịch trước","DA_HEN"));
        DieuHanh_BUS.hen(lt,null,patient.getMaBenhNhan(),bs.getMaNhanVien(),tomorrow,tomorrow.plusMinutes(30),token+" conflict");
        reject(()->DieuHanh_BUS.doiTrangThaiHen(lt,future,"Đặt lịch trước","DA_HUY"));
        var conflict=DieuHanh_BUS.lichHen(lt,tomorrow.toLocalDate()).rows().stream().filter(r->r.get(8).equals(token+" conflict")).findFirst().orElseThrow().get(0);
        DieuHanh_BUS.doiTrangThaiHen(lt,conflict,"Hủy lịch","DA_HEN");DieuHanh_BUS.doiTrangThaiHen(lt,future,"Đặt lịch trước","DA_HUY");
        check(contains(DieuHanh_BUS.lichHen(lt,today,today.plusDays(6)),future),"Week/range includes future appointments");
        String placeholder=appointment(bs,patient,today.atStartOfDay(),true);
        reject(()->DieuHanh_BUS.doiTrangThaiHen(lt,placeholder,"Đã tới quầy","DA_HEN"));
        reject(()->PhieuKham_BUS.lapPhieuKham(lt,patient,bs.getMaNhanVien(),room,"",placeholder));
        DieuHanh_BUS.doiTrangThaiHen(lt,placeholder,"Hủy lịch","DA_HEN");
        String arrived=appointment(bs,patient,LocalDateTime.now().minusMinutes(1),false);
        DieuHanh_BUS.doiTrangThaiHen(lt,arrived,"Đã tới quầy","DA_HEN");
        reject(()->PhieuKham_BUS.lapPhieuKham(lt,patient,other.getMaNhanVien(),room,"",arrived));
        var visit=PhieuKham_BUS.lapPhieuKham(lt,patient,bs.getMaNhanVien(),room,"LTIT",arrived);
        reject(()->DieuHanh_BUS.doiTrangThaiHen(lt,arrived,"Hủy lịch","DA_DEN"));
        reject(()->PhieuKham_BUS.lapPhieuKham(lt,patient,bs.getMaNhanVien(),room,"",arrived));
        HangCho_BUS.tiepNhanVaoKham(bs,visit.getMaPhieuKham());
        var service=DichVu_BUS.themDichVu(manager,"LTIT răng "+token,"300000","Test",DichVu.PhamViApDung.THEO_RANG);
        Sql.transaction(c -> Sql.update(c, "UPDATE DichVu SET donViTinh=N'Gói' WHERE maDichVu=?", service.getMaDichVu()));
        var treatment=new ChiDinhDichVu(visit.getMaPhieuKham(),service.getMaDichVu());treatment.setSoRang("11,48");treatment.setSoLuong(1);
        Sql.transaction(c->Sql.update(c,"INSERT GiaDichVuViTri(maDichVu,viTri,gia) VALUES(?,?,?)",service.getMaDichVu(),"48",new BigDecimal("850000")));
        for (var tooth : List.of("11","48")) {
            var line=new DieuTriRang(tooth,LieuTrinh_BUS.donGia(null,service,tooth));
            line.setTrangThai(tooth.equals("48") ? DieuTriRang.TrangThai.DANG : DieuTriRang.TrangThai.XONG);
            treatment.getChiTietRang().put(tooth,line);
        }
        var exam=KhamBenh_BUS.layPhieuCuaToi(bs,visit.getMaPhieuKham());exam.setChanDoan("Chẩn đoán kiểm thử");
        KhamBenh_BUS.luuKham(bs,exam,List.of(),List.of(treatment),List.of(),true,Map.of());
        String hd=SoThu_BUS.hoaDonCuaPhieu(bs,visit.getMaPhieuKham());
        check(SoThu_BUS.dong(lt,hd).rows().size()==2,"Doctor handoff retains two tooth prices");
        check(contains(SoThu_BUS.choThu(lt,hd),hd)&&!contains(SoThu_BUS.conNo(lt,hd),hd),"Unpaid only in initial collection");
        check(!contains(SoThu_BUS.danhSach(lt,hd,"Đã thanh toán",null,null),hd),"Unpaid not in paid history");
        reject(()->SoThu_BUS.thu(lt,hd,money("100000"),"TIEN_MAT"));
        SoThu_BUS.nhanCa(lt);reject(()->SoThu_BUS.nhanCa(lt));
        String old=SoThu_BUS.ca(lt).rows().getFirst().getFirst();
        Sql.transaction(c->Sql.update(c,"UPDATE CaThuNgan SET thoiGianMo=DATEADD(day,-1,thoiGianMo) WHERE maCa=?",old));
        reject(()->SoThu_BUS.thu(lt,hd,money("100000"),"TIEN_MAT"));
        SoThu_BUS.chot(lt,manager.getMaNhanVien(),old,BigDecimal.ZERO);
        SoThu_BUS.nhanCa(lt);String active=SoThu_BUS.ca(lt).rows().getFirst().getFirst();
        Sql.transaction(c->Sql.update(c,"DELETE LichLam WHERE maNhanVien=? AND ngay=? AND ca=?",lt.getMaNhanVien(),today,shift));
        reject(()->SoThu_BUS.thu(lt,hd,money("100000"),"TIEN_MAT"));
        DieuHanh_BUS.xepCa(manager,lt.getMaNhanVien(),today,shift,"LTIT");
        SoThu_BUS.thu(lt,hd,money("200000"),"TIEN_MAT",money("1150000"));
        check(!contains(SoThu_BUS.choThu(lt,hd),hd)&&contains(SoThu_BUS.conNo(lt,hd),hd),"Partial moves exclusively to debt");
        reject(()->SoThu_BUS.chot(lt,lt.getMaNhanVien(),active,money("200000")));
        reject(()->SoThu_BUS.chot(lt,bs.getMaNhanVien(),active,money("200000")));
        reject(()->SoThu_BUS.chot(lt,"Nhập tên tùy ý",active,money("200000")));
        reject(()->SoThu_BUS.chot(lt,manager.getMaNhanVien(),active,money("0")));
        reject(()->SoThu_BUS.thu(new SessionContext("NV0001","Other",ChucVu.LE_TAN),hd,money("1"),"TIEN_MAT"));
        var gate=new CountDownLatch(1);
        try(var pool=Executors.newFixedThreadPool(2)) {
            var paid=pool.submit(()->{gate.await();try{SoThu_BUS.thu(lt,hd,money("50000"),"CHUYEN_KHOAN");return true;}catch(IllegalStateException e){return false;}});
            var closed=pool.submit(()->{gate.await();try{SoThu_BUS.chot(lt,manager.getMaNhanVien(),active,money("200000"));return true;}catch(IllegalStateException e){return false;}});
            gate.countDown();check(paid.get()!=closed.get(),"Payment and close serialized; stale totals cannot close");
        }
        if(SoThu_BUS.quayDangMo(lt).rows().isEmpty())SoThu_BUS.nhanCa(lt);
        var remaining=new BigDecimal(SoThu_BUS.phieuThu(lt,hd).hoaDon().get(8));SoThu_BUS.thu(lt,hd,remaining,"CHUYEN_KHOAN",remaining);
        check(!contains(SoThu_BUS.choThu(lt,hd),hd)&&!contains(SoThu_BUS.conNo(lt,hd),hd)&&contains(SoThu_BUS.danhSach(lt,hd,"Đã thanh toán",null,null),hd),"Fully paid only in paid history");
        reject(()->SoThu_BUS.thu(lt,hd,money("1"),"TIEN_MAT"));
        var ca=SoThu_BUS.ca(lt).rows().stream().filter(r->r.get(3).isBlank()).findFirst().orElseThrow();
        var lines=SoThu_BUS.bangKe(lt,ca.get(0)).rows();var total=lines.stream().map(r->money(r.get(4))).reduce(BigDecimal.ZERO,BigDecimal::add);
        SoThu_BUS.chotChoNhanVien(lt,manager.getMaNhanVien(),ca.get(0),total);
        var saved=SoThu_BUS.ca(lt).rows().stream().filter(r->r.get(0).equals(ca.get(0))).findFirst().orElseThrow();
        check(!saved.get(3).isBlank()&&saved.get(8).startsWith(manager.getMaNhanVien()),"Close saves receiver ID and name");
        check(money(saved.get(7)).compareTo(total)==0,"History totals equal installments");
        check(SoThu_BUS.phieuThu(lt,hd).hoaDon().get(3).equals(patient.getMaBenhNhan()),"Stable patient ID from exam through receipt");
        check(Sql.read("SELECT maHoaDon FROM HoaDon WHERE maPhieuKham=?",visit.getMaPhieuKham()).rows().size()==1,"Single handoff invoice");
        System.out.println("PASS reception: 3 statuses, ranges, arrival, linked visit lock, placeholders, doctor match, own calendar, assigned shift, old shift, owner/receiver checks, unpaid/partial/paid exclusivity, concurrent payment/close, ledger totals and stable patient ID");
    }
}
