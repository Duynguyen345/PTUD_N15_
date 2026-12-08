package bus;

import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import dao.*;
import entity.*;
import util.*;

/** Quản lý hồ sơ và tài khoản riêng; mã nhân viên không đổi khi sửa tài khoản. */
public class NhanVien_BUS {
    /**
     * Ghép hồ sơ nhân viên với thông tin tài khoản để hiển thị trên bảng nhân sự.
     * @param nhanVien nhân viên
     * @param tenDangNhap tên đăng nhập
     * @param trangThai trạng thái nghiệp vụ
     */
    public record NhanSu(NhanVien nhanVien, String tenDangNhap, TrangThaiTaiKhoan trangThai) {}
    /**
     * Yêu cầu quyền quản lý trước khi thao tác với hồ sơ nhân viên.
     * @param c kết nối JDBC đang dùng
     * @param s phiên đăng nhập của nhân viên
     */
    private static void quyen(Connection c,SessionContext s) throws SQLException {
        QuyenUtil.kiemTraQuyen(s,ChucVu.QUAN_LY);
        if(Sql.one(c,"SELECT n.maNhanVien FROM NhanVien n JOIN TaiKhoan t ON t.maNhanVien=n.maNhanVien WHERE n.maNhanVien=? AND n.chucVu='QUAN_LY' AND n.conLamViec=1 AND t.trangThai='HOAT_DONG'",s.getMaNhanVien())==null)
            throw new SecurityException("Phiên quản lý không còn hiệu lực. Vui lòng đăng nhập lại.");
    }
    /**
     * Chạy thay đổi hồ sơ nhân sự trên một giao dịch.
     * @param <T> kiểu kết quả của tác vụ JDBC
     * @param s phiên đăng nhập của nhân viên
     * @param work tác vụ trong giao dịch
     * @return kết quả do tác vụ cung cấp
     */
    private static <T>T ghi(SessionContext s,Sql.Work<T> work) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.QUAN_LY);
        return Sql.transaction(c->{
            // Serialize personnel changes across app instances; unique account keys remain enforced by SQL Server.
            // JDBC implicit transactions start on a table read, not on EXEC alone.
            Sql.one(c,"SELECT TOP 1 maNhanVien FROM NhanVien");
            String lock=Sql.one(c,"DECLARE @r int; EXEC @r=sys.sp_getapplock @Resource=N'NhanSu.Accounts',@LockMode='Exclusive',@LockOwner='Transaction',@LockTimeout=10000; SELECT @r");
            if(Integer.parseInt(lock)<0)throw new IllegalStateException("Dữ liệu nhân sự đang được cập nhật. Vui lòng thử lại.");
            quyen(c,s);return work.run(c);
        });
    }
    /**
     * Tra danh sách nhân viên.
     * @param s phiên đăng nhập của nhân viên
     * @param keyword từ khóa tra cứu
     * @param xemNghi có đưa nhân viên đã nghỉ vào kết quả hay không
     * @return danh sách nhân sử
     */
    public static List<NhanSu> danhSach(SessionContext s,String keyword,boolean xemNghi) {
        return danhSach(s,keyword,xemNghi,null,null);
    }
    /**
     * Tra danh sách nhân viên.
     * @param s phiên đăng nhập của nhân viên
     * @param keyword từ khóa tra cứu
     * @param xemNghi có đưa nhân viên đã nghỉ vào kết quả hay không
     * @param vaiTro vai trò
     * @param trangThaiTk trạng thái tài khoản
     * @return danh sách nhân sử
     */
    public static List<NhanSu> danhSach(SessionContext s,String keyword,boolean xemNghi,ChucVu vaiTro,String trangThaiTk) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.QUAN_LY);
        String k=Objects.toString(keyword,"").trim();
        if(k.length()>100)throw new IllegalArgumentException("Từ khóa tối đa 100 ký tự.");
        String roleCode=vaiTro==null?"":vaiTro.name();
        String tkCode=Objects.toString(trangThaiTk,"").trim();
        return Sql.transaction(c->{
            quyen(c,s);
            String like="%"+util.GoiTuKhoa.chuanHoa(k).replace("!","!!").replace("%","!%").replace("_","!_").replace("[","![")+"%";
            var rows=Sql.query(c,"""
                SELECT n.maNhanVien,n.hoTen,n.soDienThoai,n.ngaySinh,n.gioiTinh,n.cccd,n.chucVu,n.conLamViec,
                    t.tenDangNhap,t.trangThai FROM NhanVien n LEFT JOIN TaiKhoan t ON t.maNhanVien=n.maNhanVien
                WHERE n.chucVu IN ('QUAN_LY','LE_TAN','BAC_SI') AND (?=1 OR n.conLamViec=1)
                  AND (?='' OR n.chucVu=?)
                  AND (?='' OR (?='CHUA_CAP' AND t.maNhanVien IS NULL) OR t.trangThai=?)
                  AND (?='' OR n.maNhanVien LIKE ? ESCAPE '!'
                  OR n.soDienThoai LIKE ? ESCAPE '!'
                  OR REPLACE(REPLACE(n.hoTen,N'Đ',N'D'),N'đ',N'd') COLLATE Latin1_General_CI_AI LIKE ? ESCAPE '!')
                ORDER BY n.hoTen,n.maNhanVien
                """,xemNghi,roleCode,roleCode,tkCode,tkCode,tkCode,k,like,like,like).rows();
            var result=new ArrayList<NhanSu>();
            for(var r:rows)result.add(new NhanSu(map(r),r.get(8),r.get(9).isEmpty()?null:TrangThaiTaiKhoan.valueOf(r.get(9))));
            return result;
        });
    }
    /**
     * Chuyển dòng kết quả hiện tại thành nhân viên.
     * @param r danh sách văn bản
     * @return nhân viên
     */
    private static NhanVien map(List<String> r) {
        return new NhanVien(r.get(0),r.get(1),r.get(2),r.get(3).isEmpty()?null:LocalDate.parse(r.get(3)),
            r.get(4).isEmpty()?null:!r.get(4).equals("0"),r.get(5),ChucVu.valueOf(r.get(6)),!r.get(7).equals("0"));
    }
    /**
     * Tra hồ sơ nhân viên theo mã trên kết nối của giao dịch.
     * @param c kết nối JDBC đang dùng
     * @param id mã định danh cần tra cứu
     * @return nhân viên
     */
    private static NhanVien doc(Connection c,String id) throws SQLException {
        var rows=Sql.query(c,"SELECT maNhanVien,hoTen,soDienThoai,ngaySinh,gioiTinh,cccd,chucVu,conLamViec FROM NhanVien WITH(UPDLOCK,HOLDLOCK) WHERE maNhanVien=? AND chucVu IN ('QUAN_LY','LE_TAN','BAC_SI')",id).rows();
        if(rows.isEmpty())throw new IllegalArgumentException("Nhân viên không còn tồn tại.");
        return map(rows.getFirst());
    }
    /**
     * @param s phiên đăng nhập của nhân viên
     * @return danh sách nhân viên
     */
    public static ArrayList<NhanVien> danhSachNhanVien(SessionContext s) {
        return new ArrayList<>(danhSach(s,"",true).stream().map(NhanSu::nhanVien).toList());
    }
    /**
     * Tra danh mục theo từ khóa và các tiêu chí lọc.
     * @param s phiên đăng nhập của nhân viên
     * @param k khóa cần xét
     * @return danh sách nhân viên
     */
    public static ArrayList<NhanVien> timDanhMuc(SessionContext s,String k) {
        return new ArrayList<>(danhSach(s,k,true).stream().map(NhanSu::nhanVien).toList());
    }
    /**
     * Lấy danh sách bác sĩ đang làm việc.
     * @param s phiên đăng nhập của nhân viên
     * @return danh sách nhân viên
     */
    public static ArrayList<NhanVien> danhSachBacSiDangLamViec(SessionContext s) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN,ChucVu.QUAN_LY);return NhanVien_DAO.layDanhSachBacSiHoatDong();
    }
    /**
     * Lấy nhân viên theo mã.
     * @param s phiên đăng nhập của nhân viên
     * @param id mã định danh cần tra cứu
     * @return nhân viên
     */
    public static NhanVien layNhanVienTheoMa(SessionContext s,String id) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN,ChucVu.QUAN_LY);return id==null?null:NhanVien_DAO.layNhanVienTheoMa(id);
    }
    /**
     * Kiểm tra dữ liệu hồ sơ trước khi tạo đối tượng nhân viên.
     * @param n nhân viên
     * @return nhân viên
     */
    private static NhanVien hopLe(NhanVien n) {
        if(n==null)throw new IllegalArgumentException("Chọn nhân viên.");
        String name=ValidateUtil.khongRong(n.getHoTen(),"Nhập họ tên nhân viên.");
        if(name.length()>100 || name.chars().anyMatch(Character::isISOControl))throw new IllegalArgumentException("Họ tên tối đa 100 ký tự, không chứa ký tự điều khiển.");
        ValidateUtil.nhanVienDu18Tuoi(n.getNgaySinh());
        if(n.getChucVu()==null)throw new IllegalArgumentException("Chọn vai trò: Bác sĩ, Lễ tân hoặc Quản lý.");
        return new NhanVien(n.getMaNhanVien(),name,ValidateUtil.sdt(n.getSoDienThoai()),n.getNgaySinh(),n.getGioiTinh(),ValidateUtil.cccd(n.getCccd()),n.getChucVu(),n.isConLamViec());
    }
    /**
     * Kiểm tra trùng thông tin định danh của nhân viên.
     * @param c kết nối JDBC đang dùng
     * @param n nhân viên
     */
    private static void trung(Connection c,NhanVien n) throws SQLException {
        if(Sql.one(c,"SELECT maNhanVien FROM NhanVien WITH(UPDLOCK,HOLDLOCK) WHERE soDienThoai=? AND maNhanVien<>?",n.getSoDienThoai(),n.getMaNhanVien())!=null)
            throw new IllegalArgumentException("Số điện thoại đã thuộc về nhân viên khác.");
        if(n.getCccd()!=null && Sql.one(c,"SELECT maNhanVien FROM NhanVien WITH(UPDLOCK,HOLDLOCK) WHERE cccd=? AND maNhanVien<>?",n.getCccd(),n.getMaNhanVien())!=null)
            throw new IllegalArgumentException("CCCD đã thuộc về nhân viên khác.");
    }
    /**
     * Thêm nhân viên.
     * @param s phiên đăng nhập của nhân viên
     * @param ten tên hiển thị
     * @param sdt số điện thoại
     * @param sinh ngày sinh
     * @param gt giới tính
     * @param cccd số căn cước công dân
     * @param cv chức vụ
     * @return nhân viên
     */
    public static NhanVien themNhanVien(SessionContext s,String ten,String sdt,LocalDate sinh,Boolean gt,String cccd,ChucVu cv) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.QUAN_LY);
        var input=hopLe(new NhanVien("",ten,sdt,sinh,gt,cccd,cv,true));
        return ghi(s,c->{
            trung(c,input);String id;
            do{id=BoDem_DAO.layMaMoi(c,"NV",LocalDate.now());}while(NhanVien_DAO.tonTaiMa(c,id));
            var n=new NhanVien(id,input.getHoTen(),input.getSoDienThoai(),sinh,gt,input.getCccd(),cv,true);
            NhanVien_DAO.themNhanVien(c,n);return n;
        });
    }
    /**
     * So sánh thông tin hai hồ sơ để phát hiện dữ liệu đã thay đổi.
     * @param a nhân viên
     * @param b nhân viên
     * @return true nếu các thông tin được so sánh trùng nhau
     */
    private static boolean giong(NhanVien a,NhanVien b) {
        return Objects.equals(a.getHoTen(),b.getHoTen())&&Objects.equals(a.getSoDienThoai(),b.getSoDienThoai())
            &&Objects.equals(a.getNgaySinh(),b.getNgaySinh())&&Objects.equals(a.getGioiTinh(),b.getGioiTinh())
            &&Objects.toString(a.getCccd(),"").equals(Objects.toString(b.getCccd(),""))&&a.getChucVu()==b.getChucVu()&&a.isConLamViec()==b.isConLamViec();
    }
    /**
     * Sửa nhân viên.
     * @param s phiên đăng nhập của nhân viên
     * @param n nhân viên
     */
    public static void suaNhanVien(SessionContext s,NhanVien n){suaNhanVien(s,null,n);}
    /**
     * Sửa nhân viên.
     * @param s phiên đăng nhập của nhân viên
     * @param expected giá trị mong đợi
     * @param input dữ liệu được nhập
     */
    public static void suaNhanVien(SessionContext s,NhanVien expected,NhanVien input) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.QUAN_LY);var n=hopLe(input);
        ghi(s,c->{
            var old=doc(c,n.getMaNhanVien());
            if(expected!=null&&!giong(old,expected))throw new IllegalArgumentException("Hồ sơ đã được thay đổi ở nơi khác. Đóng hộp thoại và tải lại.");
            boolean accessLost=old.isConLamViec()&&!n.isConLamViec() || n.getChucVu()!=old.getChucVu();
            if(accessLost) {
                baoVeQuanLy(c,s,old);
                kiemTraDangLam(c,n.getMaNhanVien());
                if(Sql.one(c,"SELECT TOP 1 maNhanVien FROM LichLam WHERE maNhanVien=? AND ngay>=CAST(GETDATE() AS date)",n.getMaNhanVien())!=null
                    ||Sql.one(c,"SELECT TOP 1 maLich FROM LichHen WHERE maBacSi=? AND trangThai IN ('DA_HEN','DA_DEN') AND ketThuc>=GETDATE()",n.getMaNhanVien())!=null)
                    throw new IllegalArgumentException("Nhân viên còn lịch làm hoặc lịch hẹn. Hãy điều chỉnh phân công trước khi đổi vai trò/ngừng làm việc.");
            }
            trung(c,n);NhanVien_DAO.suaNhanVien(c,n);
            if(!n.isConLamViec())Sql.update(c,"UPDATE TaiKhoan SET trangThai='BI_KHOA' WHERE maNhanVien=?",n.getMaNhanVien());
            return null;
        });
    }
    /**
     * Kiểm tra các ràng buộc bảo vệ tài khoản quản lý trước khi sửa hồ sơ.
     * @param c kết nối JDBC đang dùng
     * @param s phiên đăng nhập của nhân viên
     * @param old nhân viên trước khi sửa
     */
    private static void baoVeQuanLy(Connection c,SessionContext s,NhanVien old) throws SQLException {
        if(s.getMaNhanVien().equals(old.getMaNhanVien()))throw new IllegalArgumentException("Không thể tự khóa tài khoản, ngừng làm việc hoặc đổi vai trò của chính mình.");
        if(old.getChucVu()==ChucVu.QUAN_LY && Sql.one(c,"SELECT TOP 1 n.maNhanVien FROM NhanVien n JOIN TaiKhoan t ON t.maNhanVien=n.maNhanVien WHERE n.maNhanVien<>? AND n.chucVu='QUAN_LY' AND n.conLamViec=1 AND t.trangThai='HOAT_DONG'",old.getMaNhanVien())==null)
            throw new IllegalArgumentException("Phải giữ ít nhất một tài khoản quản lý đang hoạt động.");
    }
    /**
     * Kiểm tra nhân viên còn làm việc trước khi cập nhật tài khoản.
     * @param c kết nối JDBC đang dùng
     * @param id mã định danh cần tra cứu
     */
    private static void kiemTraDangLam(Connection c,String id) throws SQLException {
        if(Sql.one(c,"SELECT TOP 1 maPhieuKham FROM PhieuKham WHERE maNhanVien=? AND (trangThai='DANG_KHAM' OR (trangThai='CHO_KHAM' AND ngayKham>=CAST(GETDATE() AS date)))",id)!=null)
            throw new IllegalArgumentException("Bác sĩ còn bệnh nhân chờ hoặc đang khám. Hãy xử lý các phiếu trước.");
        if(Sql.one(c,"SELECT maCa FROM CaThuNgan WHERE maNhanVien=? AND trangThai='DANG_MO'",id)!=null)
            throw new IllegalArgumentException("Nhân viên còn ca thu ngân đang mở. Cần chốt ca trước.");
    }
    /**
     * Xóa nhân viên.
     * @param s phiên đăng nhập của nhân viên
     * @param id mã định danh cần tra cứu
     */
    public static void xoaNhanVien(SessionContext s,String id) {
        ghi(s,c->{var old=doc(c,id);baoVeQuanLy(c,s,old);
            if(docTaiKhoan(c,id)!=null)throw new IllegalArgumentException("Nhân viên đã có tài khoản. Hãy dùng Ngừng làm việc để giữ lịch sử.");
            try{NhanVien_DAO.xoaNhanVien(c,id);}catch(SQLException e){if(e.getErrorCode()==547)throw new IllegalArgumentException("Nhân viên đã có dữ liệu liên quan. Hãy dùng Ngừng làm việc.");throw e;}
            return null;});
    }
    /**
     * Kiểm tra tên đăng nhập theo mã nhân viên.
     * @param name tên dùng cho thao tác
     * @return chuỗi tên tài khoản
     */
    private static String tenTaiKhoan(String name) {
        String v=Objects.toString(name,"").trim();
        if(!v.matches("[A-Za-z0-9][A-Za-z0-9._-]{2,49}"))throw new IllegalArgumentException("Tên đăng nhập gồm 3–50 ký tự: chữ không dấu, số, dấu chấm, gạch dưới hoặc gạch ngang.");
        return v;
    }
    /**
     * Đối chiếu hai lần nhập mật khẩu trước khi lưu.
     * @param pw mật khẩu nhập
     * @param repeat mật khẩu nhập lại
     * @return mật khẩu
     */
    private static String matKhau(String pw,String repeat) {
        if(pw==null||pw.length()<8||pw.length()>128||!pw.equals(pw.strip())||pw.chars().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("Mật khẩu gồm 8–128 ký tự, không có khoảng trắng ở đầu/cuối hoặc ký tự điều khiển.");
        if(!pw.equals(repeat))throw new IllegalArgumentException("Mật khẩu nhập lại không khớp.");
        return TaiKhoan_BUS.sha256(pw);
    }
    /**
     * Tra tài khoản gắn với nhân viên trong giao dịch đang xử lý.
     * @param c kết nối JDBC đang dùng
     * @param id mã định danh cần tra cứu
     * @return tài khoản
     */
    private static TaiKhoan docTaiKhoan(Connection c,String id) throws SQLException {
        var rows=Sql.query(c,"SELECT tenDangNhap,matKhau,trangThai,maNhanVien FROM TaiKhoan WITH(UPDLOCK,HOLDLOCK) WHERE maNhanVien=?",id).rows();
        if(rows.isEmpty())return null;var r=rows.getFirst();
        return new TaiKhoan(r.get(0),r.get(1),TrangThaiTaiKhoan.valueOf(r.get(2)),r.get(3));
    }
    /**
     * @param s phiên đăng nhập của nhân viên
     * @param id mã định danh cần tra cứu
     * @return tài khoản
     */
    public static TaiKhoan layTaiKhoan(SessionContext s,String id) {
        return Sql.transaction(c->{quyen(c,s);return docTaiKhoan(c,id);});
    }
    /**
     * Tạo tài khoản.
     * @param s phiên đăng nhập của nhân viên
     * @param n nhân viên
     * @param name tên dùng cho thao tác
     * @param pw mật khẩu nhập
     */
    public static void taoTaiKhoan(SessionContext s,NhanVien n,String name,String pw) {
        if(n==null)throw new IllegalArgumentException("Chọn nhân viên.");taoTaiKhoan(s,n.getMaNhanVien(),name,pw,pw);
    }
    /**
     * Tạo tài khoản.
     * @param s phiên đăng nhập của nhân viên
     * @param id mã định danh cần tra cứu
     * @param name tên dùng cho thao tác
     * @param pw mật khẩu nhập
     */
    public static void taoTaiKhoan(SessionContext s,String id,String name,String pw){taoTaiKhoan(s,id,name,pw,pw);}
    /**
     * Tạo tài khoản.
     * @param s phiên đăng nhập của nhân viên
     * @param id mã định danh cần tra cứu
     * @param name tên dùng cho thao tác
     * @param pw mật khẩu nhập
     * @param repeat mật khẩu nhập lại
     */
    public static void taoTaiKhoan(SessionContext s,String id,String name,String pw,String repeat) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.QUAN_LY);String ten=tenTaiKhoan(name),hash=matKhau(pw,repeat);
        ghi(s,c->{var n=doc(c,id);
            if(!n.isConLamViec())throw new IllegalArgumentException("Chỉ tạo tài khoản cho nhân viên đang làm việc với vai trò hiện hành.");
            if(docTaiKhoan(c,id)!=null)throw new IllegalArgumentException("Nhân viên đã có tài khoản. Hãy chọn Sửa tài khoản.");
            tenChuaDung(c,ten,id);
            TaiKhoan_DAO.themTaiKhoan(c,new TaiKhoan(ten,hash,TrangThaiTaiKhoan.HOAT_DONG,id));return null;
        });
    }
    /**
     * Kiểm tra tên đăng nhập còn có thể cấp cho nhân viên.
     * @param c kết nối JDBC đang dùng
     * @param name tên dùng cho thao tác
     * @param id mã định danh cần tra cứu
     */
    private static void tenChuaDung(Connection c,String name,String id) throws SQLException {
        if(Sql.one(c,"SELECT maNhanVien FROM TaiKhoan WITH(UPDLOCK,HOLDLOCK) WHERE tenDangNhap=? AND maNhanVien<>?",name,id)!=null)
            throw new IllegalArgumentException("Tên đăng nhập đã được sử dụng.");
    }
    /**
     * Sửa tài khoản.
     * @param s phiên đăng nhập của nhân viên
     * @param expected giá trị mong đợi
     * @param name tên dùng cho thao tác
     * @param pw mật khẩu nhập
     * @param repeat mật khẩu nhập lại
     * @param status trạng thái được chọn
     */
    public static void suaTaiKhoan(SessionContext s,TaiKhoan expected,String name,String pw,String repeat,TrangThaiTaiKhoan status) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.QUAN_LY);
        if(expected==null||status==null)throw new IllegalArgumentException("Chọn tài khoản và trạng thái.");
        String ten=tenTaiKhoan(name);
        boolean reset=pw!=null&&!pw.isEmpty() || repeat!=null&&!repeat.isEmpty();
        String hash=reset?matKhau(pw,repeat):null;
        ghi(s,c->{
            var n=doc(c,expected.getMaNhanVien());var old=docTaiKhoan(c,n.getMaNhanVien());
            if(old==null||!old.getTenDangNhap().equals(expected.getTenDangNhap())||!old.getMatKhau().equals(expected.getMatKhau())||old.getTrangThai()!=expected.getTrangThai())
                throw new IllegalArgumentException("Tài khoản đã thay đổi ở nơi khác. Đóng hộp thoại và tải lại.");
            if(status==TrangThaiTaiKhoan.HOAT_DONG&&(!n.isConLamViec()))
                throw new IllegalArgumentException("Nhân viên phải đang làm việc với vai trò hiện hành để mở tài khoản.");
            if(status==TrangThaiTaiKhoan.BI_KHOA&&old.getTrangThai()!=status){baoVeQuanLy(c,s,n);kiemTraDangLam(c,n.getMaNhanVien());}
            tenChuaDung(c,ten,n.getMaNhanVien());
            Sql.update(c,"UPDATE TaiKhoan SET tenDangNhap=?,matKhau=?,trangThai=? WHERE maNhanVien=?",ten,hash==null?old.getMatKhau():hash,status.name(),n.getMaNhanVien());return null;
        });
    }
    /**
     * Đổi trạng thái khóa của tài khoản nhân viên.
     * @param s phiên đăng nhập của nhân viên
     * @param name tên dùng cho thao tác
     */
    public static void khoaMoTaiKhoan(SessionContext s,String name) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.QUAN_LY);
        var tk=TaiKhoan_DAO.getTaiKhoanTheoTenDangNhap(name);
        if(tk==null)throw new IllegalArgumentException("Nhân viên chưa có tài khoản.");
        suaTaiKhoan(s,tk,tk.getTenDangNhap(),"","",tk.getTrangThai()==TrangThaiTaiKhoan.HOAT_DONG?TrangThaiTaiKhoan.BI_KHOA:TrangThaiTaiKhoan.HOAT_DONG);
    }
    /**
     * Khóa hoặc mở tài khoản theo hồ sơ nhân viên.
     * @param s phiên đăng nhập của nhân viên
     * @param n nhân viên
     */
    public static void khoaMoTaiKhoanCuaNhanVien(SessionContext s,NhanVien n) {
        if(n==null)throw new IllegalArgumentException("Chọn nhân viên.");
        var tk=layTaiKhoan(s,n.getMaNhanVien());if(tk==null)throw new IllegalArgumentException("Nhân viên chưa có tài khoản.");
        suaTaiKhoan(s,tk,tk.getTenDangNhap(),"","",tk.getTrangThai()==TrangThaiTaiKhoan.HOAT_DONG?TrangThaiTaiKhoan.BI_KHOA:TrangThaiTaiKhoan.HOAT_DONG);
    }
    /** Dùng lớp qua các thành viên tĩnh. */
    private NhanVien_BUS() {}
}
