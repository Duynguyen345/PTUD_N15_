import bus.*;
import dao.*;
import entity.*;
import java.sql.Connection;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Chuẩn bị dữ liệu bệnh nhân và lượt khám để trình diễn màn hình bác sĩ. */
public final class SeedBacSiDemo {
    /** Múi giờ dùng cho dữ liệu mẫu. */
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    /** Tên cơ sở dữ liệu dùng cho kịch bản. */
    private static final String DATABASE = "N15_PTUD_DB";
    /** Mật khẩu dùng cho tài khoản mẫu. */
    private static final String PASSWORD = "123456";
    /** Bệnh nhân names. */
    private static final String[] PATIENT_NAMES = {
        "TEST 01 - Trám răng", "TEST 02 - Điều trị tủy", "TEST 03 - Khám và đơn thuốc"
    };
    /** Reasons. */
    private static final String[] REASONS = {
        "Test sơ đồ răng 11, 12 và đơn giá riêng cho từng răng",
        "Test kế hoạch răng 48, trạng thái và tiến trình điều trị",
        "Test khám tổng quát, đơn thuốc và chuyển lễ tân"
    };
    /**
     * Dữ liệu tham chiếu dùng để chuẩn bị ca khám mẫu.
     * @param doctor bác sĩ
     * @param room phòng khám
     * @param visits các lượt khám
     */
    private record Fixture(String doctor, String room, List<String> visits) {}

    /**
     * Dừng kịch bản và báo lỗi khi điều kiện kiểm tra không đạt.
     * @param ok điều kiện cần thỏa mãn
     * @param message nội dung thông báo
     */
    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    /**
     * Tìm số điện thoại chưa có trong hồ sơ mẫu.
     * @param c kết nối JDBC đang dùng
     * @param start điểm bắt đầu
     * @return số điện thoại chưa được dùng cho hồ sơ khác
     */
    private static String unusedPhone(Connection c, int start) throws java.sql.SQLException {
        for (int n = start; n < 10000; n++) {
            String phone = "090000" + String.format(Locale.ROOT, "%04d", n);
            if (Sql.one(c, "SELECT 1 FROM BenhNhan WITH(UPDLOCK,HOLDLOCK) WHERE soDienThoai=? UNION ALL SELECT 1 FROM NhanVien WITH(UPDLOCK,HOLDLOCK) WHERE soDienThoai=?", phone, phone) == null)
                return phone;
        }
        throw new IllegalStateException("No unused demo phone available");
    }

    /**
     * Chuẩn bị dữ liệu dùng để trình diễn luồng bác sĩ.
     * @param args tham số dòng lệnh
     */
    public static void main(String[] args) {
        LocalDate today = LocalDate.now(ZONE);
        require(args.length == 3 && args[0].equals("--apply") && args[1].equals(DATABASE)
                && args[2].equals(today.toString()),
                "Usage: SeedBacSiDemo --apply N15_PTUD_DB <today yyyy-MM-dd>; authorized manual fixtures only");
        require(LocalDate.now().equals(today), "Application date differs from Asia/Ho_Chi_Minh");
        String tag = "DEMO_BACSI_" + today.format(DateTimeFormatter.BASIC_ISO_DATE);
        String doctorName = "TEST - Bác sĩ demo " + today.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        Fixture fixture = Sql.transaction(c -> {
            require(DATABASE.equals(Sql.one(c, "SELECT DB_NAME()")), "Refuse to seed unexpected database");
            require(today.toString().equals(Sql.one(c, "SELECT CONVERT(char(10),GETDATE(),23)")), "SQL Server date differs");
            require(Sql.one(c, "SELECT n.maNhanVien FROM NhanVien n JOIN TaiKhoan t ON t.maNhanVien=n.maNhanVien WHERE n.maNhanVien='NV0001' AND n.chucVu='LE_TAN' AND n.conLamViec=1 AND t.trangThai='HOAT_DONG'") != null,
                    "Reception account NV0001 is not available");

            // Range lock also serializes concurrent/repeated seeding of this dated fixture.
            var doctors = Sql.query(c, "SELECT maNhanVien FROM NhanVien WITH(UPDLOCK,HOLDLOCK) WHERE hoTen=?", doctorName).rows();
            require(doctors.size() <= 1, "Ambiguous demo doctor");
            String doctor;
            if (doctors.isEmpty()) {
                do { doctor = BoDem_DAO.layMaMoi(c, "NV", today); }
                while (Sql.one(c, "SELECT 1 FROM NhanVien WHERE maNhanVien=? UNION ALL SELECT 1 FROM TaiKhoan WHERE tenDangNhap=?", doctor, doctor) != null);
                var nv = new NhanVien(doctor, doctorName, unusedPhone(c, 9000), LocalDate.of(1990,1,1), true, null, ChucVu.BAC_SI, true);
                NhanVien_DAO.themNhanVien(c, nv);
                TaiKhoan_DAO.themTaiKhoan(c, new TaiKhoan(doctor, TaiKhoan_BUS.sha256(PASSWORD), TrangThaiTaiKhoan.HOAT_DONG, doctor));
            } else {
                doctor = doctors.getFirst().getFirst();
                require(Sql.one(c, "SELECT 1 FROM NhanVien n JOIN TaiKhoan t ON t.maNhanVien=n.maNhanVien WHERE n.maNhanVien=? AND n.chucVu='BAC_SI' AND n.conLamViec=1 AND t.tenDangNhap=? AND t.trangThai='HOAT_DONG'", doctor, doctor) != null,
                        "Existing demo account has changed; no reset performed");
            }

            String roomName = "Phòng TEST bác sĩ " + today;
            String room = Sql.one(c, "SELECT maPhong FROM PhongKham WITH(UPDLOCK,HOLDLOCK) WHERE tenPhong=? AND maBacSi=?", roomName, doctor);
            if (room == null) {
                for (int n = 1; n <= 999; n++) {
                    String candidate = "T" + String.format(Locale.ROOT, "%03d", n);
                    if (Sql.one(c, "SELECT 1 FROM PhongKham WITH(UPDLOCK,HOLDLOCK) WHERE maPhong=?", candidate) == null) { room = candidate; break; }
                }
                require(room != null, "No demo room code available");
                Sql.update(c, "INSERT PhongKham(maPhong,tenPhong,dangNhanBenh,maBacSi) VALUES(?,?,1,?)", room, roomName, doctor);
            }
            require(Sql.one(c,"SELECT 1 FROM PhongKham WHERE maPhong=? AND dangNhanBenh=1",room)!=null,"Existing demo room is closed; no reset performed");
            for (String shift : List.of("Sáng", "Chiều", "Tối")) {
                if (Sql.one(c, "SELECT 1 FROM LichLam WITH(UPDLOCK,HOLDLOCK) WHERE maNhanVien=? AND ngay=? AND ca=?", doctor, today, shift) == null)
                    Sql.update(c, "INSERT LichLam(maNhanVien,ngay,ca,maPhong,ghiChu) VALUES(?,?,?,?,?)", doctor,today,shift,room,tag+" - Lịch phục vụ kiểm thử trực tiếp");
            }

            List<String> visits = new ArrayList<>();
            for (int i=0; i<PATIENT_NAMES.length; i++) {
                String patient = Sql.one(c, "SELECT maBenhNhan FROM BenhNhan WITH(UPDLOCK,HOLDLOCK) WHERE hoTen=? AND diaChi=?", PATIENT_NAMES[i],tag);
                if (patient == null) {
                    do { patient = BoDem_DAO.layMaMoi(c,"BN",today); }
                    while (BenhNhan_DAO.tonTaiMa(c,patient));
                    var bn = new BenhNhan(patient,PATIENT_NAMES[i],unusedPhone(c,9100+i),null,LocalDate.of(2000+i,1,1),tag,"Dữ liệu giả lập kiểm thử");
                    bn.setGioiTinh(i==1?"Nữ":"Nam");
                    BenhNhan_DAO.themBenhNhan(c,bn);
                }
                String reason = tag+" - "+REASONS[i];
                String visit = Sql.one(c,"SELECT maPhieuKham FROM PhieuKham WITH(UPDLOCK,HOLDLOCK) WHERE maBenhNhan=? AND maNhanVien=? AND ngayKham=? AND lyDoKham=?",patient,doctor,today,reason);
                if (visit==null) {
                    require(Sql.one(c,"SELECT 1 FROM PhieuKham WHERE maBenhNhan=? AND (trangThai='DANG_KHAM' OR (ngayKham=? AND trangThai='CHO_KHAM'))",patient,today)==null,"Demo patient already has an active visit");
                    do { visit=BoDem_DAO.layMaMoi(c,"PK",today); }
                    while(PhieuKham_DAO.tonTaiMa(c,visit));
                    int number;
                    do { number=BoDem_DAO.laySoThuTuTiepTheo(c,today,room); }
                    while(PhieuKham_DAO.tonTaiSoThuTu(c,today,room,number));
                    var pk=new PhieuKham();
                    pk.setMaPhieuKham(visit); pk.setNgayKham(today); pk.setSoThuTu(number);
                    pk.setLyDoKham(reason); pk.setTrangThai(TrangThaiPhieuKham.CHO_KHAM);
                    pk.setBenhNhan(new BenhNhan(patient)); pk.setNhanVien(new NhanVien(doctor)); pk.setPhong(new PhongKham(room));
                    PhieuKham_DAO.themPhieuKham(c,pk);
                    Sql.update(c,"UPDATE PhieuKham SET maLeTan='NV0001' WHERE maPhieuKham=?",visit);
                }
                visits.add(visit);
            }
            return new Fixture(doctor,room,List.copyOf(visits));
        });

        // Read-only checks through the application's actual login and queue APIs.
        var session=TaiKhoan_BUS.dangNhap(fixture.doctor(),PASSWORD);
        require(session.getChucVu()==ChucVu.BAC_SI,"Wrong login role");
        var queue=KhamBenh_BUS.danhSachKhamCuaToi(session,today);
        var reception=new SessionContext("NV0001","Lễ tân",ChucVu.LE_TAN);
        require(TiepNhan_BUS.bacSiTrongCa(reception).rows().stream().anyMatch(r->r.getFirst().equals(fixture.doctor())),"Doctor missing from current shift");
        require(Sql.read("SELECT 1 FROM PhieuKham WHERE trangThai='DANG_KHAM' AND (maNhanVien=? OR maPhong=?)",fixture.doctor(),fixture.room()).rows().isEmpty(),"Demo doctor or room has an active visit; do not reset it");
        require(queue.size()==3 && queue.stream().allMatch(p->p.getTrangThai()==TrangThaiPhieuKham.CHO_KHAM),"Demo queue has been used or changed; no reset performed");
        require(queue.stream().map(PhieuKham::getMaPhieuKham).toList().equals(fixture.visits()),"Unexpected FIFO order");
        for (var visit:queue) {
            var loaded=KhamBenh_BUS.layPhieuCuaToi(session,visit.getMaPhieuKham());
            KhamBenh_BUS.layBenhNhan(session,loaded.getMaBenhNhan());
            KhamBenh_BUS.layChiDinhCuaToi(session,loaded.getMaPhieuKham());
            KhamBenh_BUS.layThuocCapCuaToi(session,loaded.getMaPhieuKham());
        }
        require(!KhamBenh_BUS.timDichVu(session,"","",0).isEmpty(),"No procedure catalog");
        require(!KhamBenh_BUS.danhSachThuoc(session).isEmpty(),"No prescription catalog");
        System.out.println("READY | database="+DATABASE+" | date="+today+" | login="+fixture.doctor()+" | password="+PASSWORD+" | room="+fixture.room());
        System.out.println("Shifts: Sáng, Chiều, Tối. Account authenticated; 3 waiting visits loaded; doctor/room free; service and medication catalogs available.");
        for(var p:queue) System.out.println(p.getSoThuTu()+" | "+p.getMaBenhNhan()+" | "+p.getTenBenhNhan()+" | "+p.getMaPhieuKham()+" | "+p.getTrangThai());
    }
}
