import bus.*;
import dao.*;
import entity.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import static bus.TiepNhan_BUS.TieuChiHoSo.*;

/** Kiểm tra truy vấn nhân sự, cập nhật tài khoản và xử lý cập nhật đồng thời. */
public class NhanSuTimKiemIT {
    /** Phiên quản lý dùng trong kiểm thử và phiên lễ tân dùng trong kiểm thử. */
    static final SessionContext ql=new SessionContext("NV0007","QL",ChucVu.QUAN_LY),lt=new SessionContext("NV0001","LT",ChucVu.LE_TAN);
    /** Ngày hiện tại. */
    static final LocalDate today=LocalDate.now();
    /** Mật khẩu của tài khoản kiểm thử. */
    static final String pw="TestStaff2026";
    /**
     * Dừng kịch bản và báo lỗi khi điều kiện kiểm tra không đạt.
     * @param b điều kiện
     * @param why mô tả điều kiện cần kiểm thử
     */
    static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    /**
     * Kiểm tra thao tác bị từ chối như kịch bản dự kiến.
     * @param r thao tác cần thực hiện
     * @param expected giá trị mong đợi
     */
    static void reject(Runnable r,String expected){
        try{r.run();throw new AssertionError("Should reject: "+expected);}catch(IllegalArgumentException|SecurityException e){
            check(e.getMessage().toLowerCase().contains(expected.toLowerCase()),"Wrong rejection: "+e.getMessage()+" / "+expected);
        }
    }
    /**
     * Tạo số điện thoại cho hồ sơ kiểm thử.
     * @return số điện thoại mẫu cho lần kiểm thử
     */
    static String phone(){return "09"+String.format("%08d",new java.security.SecureRandom().nextInt(100000000));}
    /**
     * Tạo bác sĩ kiểm thử với tên và số điện thoại được chỉ định.
     * @param name tên dùng cho thao tác
     * @param phone số điện thoại dùng trong kịch bản
     * @return nhân viên
     */
    static NhanVien add(String name,String phone){return NhanVien_BUS.themNhanVien(ql,name,phone,today.minusYears(30),true,null,ChucVu.BAC_SI);}
    /**
     * Tạo bản nhân viên với số điện thoại, vai trò và trạng thái thử nghiệm.
     * @param n nhân viên
     * @param phone số điện thoại dùng trong kịch bản
     * @param active trạng thái làm việc
     * @param role vai trò
     * @return nhân viên
     */
    static NhanVien copy(NhanVien n,String phone,boolean active,ChucVu role){
        return new NhanVien(n.getMaNhanVien(),n.getHoTen(),phone,n.getNgaySinh(),n.getGioiTinh(),n.getCccd(),role,active);
    }
    /**
     * Kiểm tra bảng kết quả có dòng mang mã nhân viên cần tìm.
     * @param rows các dòng dữ liệu
     * @param id mã định danh cần tra cứu
     * @return true nếu có dòng mang mã cần tìm
     */
    static boolean has(Sql.Grid rows,String id){return rows.rows().stream().anyMatch(r->r.getFirst().equals(id));}
    /**
     * Chạy các thao tác đồng thời để kiểm tra xung đột.
     * @param a thao tác cần thực hiện
     * @param b thao tác cần thực hiện
     */
    static void race(Runnable a,Runnable b)throws Exception {
        var pool=Executors.newFixedThreadPool(2);var start=new CountDownLatch(1);
        try{
            List<Future<Boolean>> results=new ArrayList<>();
            for(var work:List.of(a,b))results.add(pool.submit(()->{start.await();try{work.run();return true;}catch(IllegalArgumentException e){System.out.println("Concurrent rejection: "+e.getMessage());return false;}}));
            start.countDown();int ok=0;for(var f:results)if(f.get(30,TimeUnit.SECONDS))ok++;
            check(ok==1,"Exactly one concurrent operation succeeds; actual="+ok);
        }finally{pool.shutdownNow();}
    }
    /**
     * Chạy kịch bản kiểm thử nhân sử tìm kiếm.
     * @param args tham số dòng lệnh
     */
    public static void main(String[] args)throws Exception {
        check(Sql.read("SELECT DB_NAME()").rows().getFirst().getFirst().startsWith("N15_Plan_Test_037_"),"Isolated DB only");
        String token=UUID.randomUUID().toString().substring(0,8);
        reject(()->NhanVien_BUS.themNhanVien(lt,"A",phone(),today.minusYears(30),true,null,ChucVu.BAC_SI),"quyền");
        reject(()->add(" ",phone()),"họ tên");
        reject(()->add("Invalid phone","abc"),"điện thoại");
        reject(()->NhanVien_BUS.themNhanVien(ql,"Underage",phone(),today.minusYears(17),true,null,ChucVu.BAC_SI),"18");
        reject(()->NhanVien_BUS.themNhanVien(ql,"CCCD",phone(),today.minusYears(30),true,"123",ChucVu.BAC_SI),"CCCD");
        reject(()->NhanVien_BUS.themNhanVien(ql,"Role",phone(),today.minusYears(30),true,null,null),"vai trò");
        String shared=phone();
        race(()->add("Concurrent A "+token,shared),()->add("Concurrent B "+token,shared));
        String cccd="1111"+shared.substring(2);
        var n=NhanVien_BUS.themNhanVien(ql,"Đặng Nhân Sự "+token,phone(),today.minusYears(25),false,cccd,ChucVu.BAC_SI);
        reject(()->add("Duplicate phone",n.getSoDienThoai()),"điện thoại");
        reject(()->NhanVien_BUS.themNhanVien(ql,"Duplicate CCCD",phone(),today.minusYears(30),true,cccd,ChucVu.LE_TAN),"CCCD");
        check(NhanVien_BUS.danhSach(ql,"dang nhan su "+token,false).stream().anyMatch(r->r.nhanVien().getMaNhanVien().equals(n.getMaNhanVien())),"Accent insensitive staff search");
        check(NhanVien_BUS.danhSach(ql,"%",true).isEmpty(),"Staff LIKE escaping");
        reject(()->NhanVien_BUS.taoTaiKhoan(ql,n.getMaNhanVien(),"x x",pw,pw),"Tên đăng nhập");
        reject(()->NhanVien_BUS.taoTaiKhoan(ql,n.getMaNhanVien(),"valid"+token,"123456","123456"),"8–128");
        reject(()->NhanVien_BUS.taoTaiKhoan(ql,n.getMaNhanVien(),"valid"+token,pw,"other123"),"không khớp");
        race(()->NhanVien_BUS.taoTaiKhoan(ql,n.getMaNhanVien(),"staff"+token,pw,pw),
             ()->NhanVien_BUS.taoTaiKhoan(ql,n.getMaNhanVien(),"staff"+token,pw,pw));
        var tk=NhanVien_BUS.layTaiKhoan(ql,n.getMaNhanVien());
        var doctor=TaiKhoan_BUS.dangNhap(tk.getTenDangNhap(),pw);
        check(doctor.getMaNhanVien().equals(n.getMaNhanVien())&&doctor.getChucVu()==ChucVu.BAC_SI,"Account maps to stable employee and role");
        check(!tk.getMatKhau().equals(pw),"Password is hashed");
        var other=add("Other "+token,phone());
        reject(()->NhanVien_BUS.taoTaiKhoan(ql,other.getMaNhanVien(),tk.getTenDangNhap().toUpperCase(),pw,pw),"đã được sử dụng");
        reject(()->NhanVien_BUS.suaNhanVien(ql,copy(other,n.getSoDienThoai(),true,ChucVu.BAC_SI)),"điện thoại");
        NhanVien_BUS.suaTaiKhoan(ql,tk,"new"+token,"","",TrangThaiTaiKhoan.HOAT_DONG);
        check(TaiKhoan_BUS.dangNhap("new"+token,pw).getMaNhanVien().equals(n.getMaNhanVien()),"Rename preserves identity and password");
        reject(()->NhanVien_BUS.suaTaiKhoan(ql,tk,"old"+token,"","",TrangThaiTaiKhoan.HOAT_DONG),"thay đổi");
        var current=NhanVien_BUS.layTaiKhoan(ql,n.getMaNhanVien());
        NhanVien_BUS.suaTaiKhoan(ql,current,current.getTenDangNhap(),"NewPassword2026","NewPassword2026",TrangThaiTaiKhoan.BI_KHOA);
        reject(()->TaiKhoan_BUS.dangNhap(current.getTenDangNhap(),"NewPassword2026"),"khóa");
        reject(()->util.QuyenUtil.kiemTraQuyen(doctor,ChucVu.BAC_SI),"hiệu lực");
        NhanVien_BUS.khoaMoTaiKhoanCuaNhanVien(ql,n);
        check(TaiKhoan_BUS.dangNhap(current.getTenDangNhap(),"NewPassword2026").getChucVu()==ChucVu.BAC_SI,"Unlock with new password");
        var mgr=NhanVien_BUS.layTaiKhoan(ql,ql.getMaNhanVien());
        reject(()->NhanVien_BUS.suaTaiKhoan(ql,mgr,mgr.getTenDangNhap(),"","",TrangThaiTaiKhoan.BI_KHOA),"chính mình");
        var mine=NhanVien_BUS.layNhanVienTheoMa(ql,ql.getMaNhanVien());
        reject(()->NhanVien_BUS.suaNhanVien(ql,copy(mine,mine.getSoDienThoai(),false,ChucVu.QUAN_LY)),"chính mình");
        NhanVien_BUS.suaNhanVien(ql,n,copy(n,n.getSoDienThoai(),false,ChucVu.BAC_SI));
        check(NhanVien_BUS.layTaiKhoan(ql,n.getMaNhanVien()).getTrangThai()==TrangThaiTaiKhoan.BI_KHOA,"Leaving employee locks account");
        reject(()->NhanVien_BUS.suaNhanVien(ql,n,copy(n,phone(),true,ChucVu.BAC_SI)),"thay đổi");
        check(NhanVien_BUS.danhSach(ql,n.getMaNhanVien(),false).isEmpty(),"Default hides inactive");
        check(NhanVien_BUS.danhSach(ql,n.getMaNhanVien(),true).size()==1,"Inactive filter");
        reject(()->NhanVien_BUS.khoaMoTaiKhoanCuaNhanVien(ql,n),"đang làm việc");
        NhanVien_BUS.suaNhanVien(ql,copy(other,other.getSoDienThoai(),false,ChucVu.BAC_SI));
        reject(()->NhanVien_BUS.taoTaiKhoan(ql,other,"inactive"+token,pw),"đang làm việc");
        NhanVien_BUS.suaNhanVien(ql,copy(n,n.getSoDienThoai(),true,ChucVu.LE_TAN));
        NhanVien_BUS.khoaMoTaiKhoanCuaNhanVien(ql,n);
        check(TaiKhoan_BUS.dangNhap("new"+token,"NewPassword2026").getChucVu()==ChucVu.LE_TAN,"Role sourced from DB");
        reject(()->util.QuyenUtil.kiemTraQuyen(doctor,ChucVu.BAC_SI),"hiệu lực");
        var scheduled=add("Scheduled "+token,phone());NhanVien_BUS.taoTaiKhoan(ql,scheduled,scheduled.getMaNhanVien(),pw);
        DieuHanh_BUS.xepCa(ql,scheduled.getMaNhanVien(),today.plusDays(1),"Sáng","test");
        reject(()->NhanVien_BUS.suaNhanVien(ql,copy(scheduled,scheduled.getSoDienThoai(),false,ChucVu.BAC_SI)),"lịch");
        var patient=BenhNhan_BUS.taoHoSo(lt,"Đỗ Ánh Hồ Sơ "+token,today.minusYears(22),phone(),null,null,null);
        String id=patient.getMaBenhNhan(),p=patient.getSoDienThoai();
        check(has(TiepNhan_BUS.hoSo(lt,HO_TEN,"do anh ho so "+token),id),"Accent insensitive patient name incl Đ");
        check(has(TiepNhan_BUS.hoSo(lt,SDT,p),id)&&has(TiepNhan_BUS.hoSo(lt,SDT,p.substring(5)),id),"Phone full and partial");
        check(has(TiepNhan_BUS.hoSo(lt,MA_BENH_NHAN,id.toLowerCase()),id),"Patient ID criteria");
        check(TiepNhan_BUS.hoSo(lt,HO_TEN,p).rows().isEmpty(),"Name criteria does not also search phone");
        check(TiepNhan_BUS.hoSo(lt,"").rows().isEmpty(),"Blank does not expose all records");
        check(TiepNhan_BUS.hoSo(lt,"%").rows().isEmpty()&&TiepNhan_BUS.hoSo(lt,"' OR 1=1 --").rows().isEmpty(),"Wildcards and SQL literals safe");
        reject(()->TiepNhan_BUS.hoSo(lt,SDT,"abc"),"chữ số");
        reject(()->TiepNhan_BUS.hoSo(lt,MA_BENH_NHAN,"BN%"),"Mã bệnh nhân");
        reject(()->TiepNhan_BUS.hoSo(lt,"a".repeat(101)),"100");
        reject(()->TiepNhan_BUS.hoSo(ql,p),"quyền");
        System.out.println("PASS staff/search: input validation; duplicate phones/CCCD/usernames; concurrent add/account; role authorization and stale sessions; stable IDs; account rename/password/reset/status; self-protection; inactivity/schedules; optimistic editing; filtered accent/phone/ID searches; escaped SQL.");
    }
}
