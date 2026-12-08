import bus.*;
import dao.*;
import entity.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

/** Kiểm thử liên thông tiếp nhận, thay ca, thu tiền và bàn giao ca. */
public class NangCapNghiepVuIT {
    /** Phiên quản lý dùng trong kiểm thử. */
    static final SessionContext ql = new SessionContext("NV0007", "Quản lý", ChucVu.QUAN_LY);
    /** Phiên lễ tân dùng trong kiểm thử. */
    static final SessionContext lt = new SessionContext("NV0001", "Lễ tân", ChucVu.LE_TAN);
    /** Ngày hiện tại. */
    static final LocalDate today = LocalDate.now();

    /**
     * Dừng kịch bản và báo lỗi khi điều kiện kiểm tra không đạt.
     * @param ok điều kiện cần thỏa mãn
     * @param msg nội dung báo lỗi nếu kiểm thử thất bại
     */
    static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError("FAIL: " + msg);
    }

    /**
     * Kiểm tra thao tác bị từ chối như kịch bản dự kiến.
     * @param r thao tác cần thực hiện
     * @param msg nội dung báo lỗi nếu kiểm thử thất bại
     */
    static void reject(Runnable r, String msg) {
        try {
            r.run();
            throw new AssertionError("Expected rejection: " + msg);
        } catch (IllegalArgumentException | IllegalStateException | SecurityException expected) {
            // pass
        }
    }

    /**
     * Tạo số điện thoại cho hồ sơ kiểm thử.
     * @return số điện thoại mẫu cho lần kiểm thử
     */
    static String phone() {
        return "09" + String.format("%08d", new java.security.SecureRandom().nextInt(100000000));
    }

    /**
     * Chạy kịch bản kiểm thử nang cấp nghiệp vụ.
     * @param args tham số dòng lệnh
     */
    public static void main(String[] args) {
        String db = Sql.read("SELECT DB_NAME()").rows().getFirst().getFirst();
        check(db.startsWith("N15_Plan_Test_037_"), "Isolated test DB only: " + db);

        String token = UUID.randomUUID().toString().substring(0, 6);
        String ca = TiepNhan_BUS.caLuc(LocalTime.now());

        // Tạo 2 bác sĩ + 1 phòng trực
        var bs1Nv = NhanVien_BUS.themNhanVien(ql, "BS Cu " + token, phone(), today.minusYears(32), true, null, ChucVu.BAC_SI);
        NhanVien_BUS.taoTaiKhoan(ql, bs1Nv, bs1Nv.getMaNhanVien(), "TestPass2026");
        var bs1 = new SessionContext(bs1Nv.getMaNhanVien(), bs1Nv.getHoTen(), ChucVu.BAC_SI);

        var bs2Nv = NhanVien_BUS.themNhanVien(ql, "BS Thay " + token, phone(), today.minusYears(30), false, null, ChucVu.BAC_SI);
        NhanVien_BUS.taoTaiKhoan(ql, bs2Nv, bs2Nv.getMaNhanVien(), "TestPass2026");
        var bs2 = new SessionContext(bs2Nv.getMaNhanVien(), bs2Nv.getHoTen(), ChucVu.BAC_SI);

        String room = Sql.transaction(c -> {
            String r = "Q" + token.substring(0, 3);
            Sql.update(c, "INSERT PhongKham(maPhong,tenPhong,dangNhanBenh,maBacSi) VALUES(?,?,1,?)", r, "Phòng Test " + token, bs1.getMaNhanVien());
            return r;
        });

        // 1. Xếp ca + chặn trùng phòng
        DieuHanh_BUS.xepCa(ql, bs1.getMaNhanVien(), today, ca, "Ca goc", room);
        reject(() -> DieuHanh_BUS.xepCa(ql, bs2.getMaNhanVien(), today, ca, "Trung phong", room), "Duplicate room in same shift");

        // 2. bacSiTrongCa trả đủ phòng, tên phòng, ca, đang khám, chờ
        var bsList = TiepNhan_BUS.bacSiTrongCa(lt).rows();
        var found = bsList.stream().filter(r -> r.get(0).equals(bs1.getMaNhanVien())).findFirst().orElseThrow();
        check(room.equals(found.get(2)), "Room matches shift");
        check(("Phòng Test " + token).equals(found.get(5)), "Room name returned");
        check(ca.equals(found.get(6)), "Shift name returned");

        // 3. Tiếp nhận khám tự xác định phòng khi truyền maPhong=null
        var bn1 = BenhNhan_BUS.taoHoSo(lt, "BN Dang Kham " + token, today.minusYears(24), phone(), null, null, null);
        var bn2 = BenhNhan_BUS.taoHoSo(lt, "BN Cho Kham " + token, today.minusYears(26), phone(), null, null, null);
        var bn3 = BenhNhan_BUS.taoHoSo(lt, "BN Lich Hen " + token, today.minusYears(28), phone(), null, null, null);
        var pk1 = PhieuKham_BUS.lapPhieuKham(lt, bn1, bs1.getMaNhanVien(), null, "Đau răng", null);
        var pk2 = PhieuKham_BUS.lapPhieuKham(lt, bn2, bs1.getMaNhanVien(), null, "Trám răng", null);
        check(room.equals(pk1.getMaPhong()) && room.equals(pk2.getMaPhong()), "Auto-resolved room from shift");
        int stt1 = pk1.getSoThuTu(), stt2 = pk2.getSoThuTu();

        // Đưa bn1 vào DANG_KHAM, bn2 vẫn CHO_KHAM
        HangCho_BUS.tiepNhanVaoKham(bs1, pk1.getMaPhieuKham());

        // Kiểm tra cột Trạng thái trên TiepNhan_BUS.hoSo
        var hoSoBn1 = TiepNhan_BUS.hoSo(lt, TiepNhan_BUS.TieuChiHoSo.MA_BENH_NHAN, bn1.getMaBenhNhan());
        check("Trạng thái".equals(hoSoBn1.columns().get(5)), "Column 5 renamed to Trạng thái");
        check("Đang khám".equals(hoSoBn1.rows().getFirst().get(5)), "BN1 shows Đang khám");
        var hoSoBn2 = TiepNhan_BUS.hoSo(lt, TiepNhan_BUS.TieuChiHoSo.MA_BENH_NHAN, bn2.getMaBenhNhan());
        check("Chờ khám".equals(hoSoBn2.rows().getFirst().get(5)), "BN2 shows Chờ khám");

        // Tạo 1 lịch hẹn trong khung ca hiện tại cho bs1
        LocalDateTime henStart = switch (ca) {
            case "Sáng" -> today.atTime(10, 0);
            case "Chiều" -> today.atTime(15, 0);
            default -> today.atTime(20, 0);
        };
        String maHen = Sql.transaction(c -> {
            String id = BoDem_DAO.layMaMoi(c, "LH", today);
            Sql.update(c, "INSERT LichHen(maLich,maBenhNhan,maBacSi,batDau,ketThuc,ghiChu,trangThai,choGio) VALUES(?,?,?,?,?,N'Hẹn test thay ca','DA_HEN',0)",
                    id, bn3.getMaBenhNhan(), bs1.getMaNhanVien(), henStart, henStart.plusMinutes(30));
            return id;
        });

        // 4. Kiểm tra xemTruocThayCa & thayCa 1 transaction
        var preview = DieuHanh_BUS.xemTruocThayCa(ql, bs1.getMaNhanVien(), today, ca);
        check(preview.soPhieuCho() == 1 && preview.soPhieuDangKham() == 1 && preview.soLichHen() == 1,
                "Preview counts: cho=" + preview.soPhieuCho() + ", dang=" + preview.soPhieuDangKham() + ", hen=" + preview.soLichHen());

        reject(() -> DieuHanh_BUS.thayCa(ql, bs1.getMaNhanVien(), bs2.getMaNhanVien(), today, ca, "   "), "Blank reason rejected");
        reject(() -> DieuHanh_BUS.thayCa(ql, bs1.getMaNhanVien(), bs1.getMaNhanVien(), today, ca, "Same"), "Same doctor rejected");

        var kq = DieuHanh_BUS.thayCa(ql, bs1.getMaNhanVien(), bs2.getMaNhanVien(), today, ca, "Nghỉ đột xuất vì sức khỏe");
        check(kq.soPhieuCho() == 1 && kq.soPhieuDangKham() == 1 && kq.soLichHenChuyen() == 1, "Swap transferred all records");
        check(kq.lichHenCanXacNhan().size() == 1 && kq.lichHenCanXacNhan().getFirst().contains(bn3.getHoTen()), "Swap reports patient to call");

        // Xác minh DB: LichLam đổi sang bs2 (giữ phòng), PhieuKham đổi sang bs2 (giữ nguyên STT!), LichHen đổi sang bs2, NhatKyNghiepVu đã ghi
        var pk1After = KhamBenh_BUS.layPhieuCuaToi(bs2, pk1.getMaPhieuKham());
        var pk2After = KhamBenh_BUS.layPhieuCuaToi(bs2, pk2.getMaPhieuKham());
        check(pk1After.getSoThuTu() == stt1 && pk2After.getSoThuTu() == stt2, "STT preserved after swap");
        check(pk1After.getTrangThai() == TrangThaiPhieuKham.DANG_KHAM && pk2After.getTrangThai() == TrangThaiPhieuKham.CHO_KHAM, "States preserved");
        check(bs2.getMaNhanVien().equals(Sql.read("SELECT maBacSi FROM LichHen WHERE maLich=?", maHen).rows().getFirst().getFirst()), "LichHen transferred");
        var logs = DieuHanh_BUS.nhatKyNghiepVu(ql).rows();
        check(!logs.isEmpty() && logs.getFirst().get(4).equals("Nghỉ đột xuất vì sức khỏe"), "Audit logged in NhatKyNghiepVu");

        // 5. Chặn bác sĩ khám bệnh nhân ngày quá khứ (cả CHO_KHAM và DANG_KHAM quá khứ)
        LocalDate yesterday = today.minusDays(1);
        String pkQuaKhuCho = Sql.transaction(c -> {
            String id = BoDem_DAO.layMaMoi(c, "PK", yesterday);
            Sql.update(c, "INSERT PhieuKham(maPhieuKham,ngayKham,soThuTu,lyDoKham,trangThai,maBenhNhan,maNhanVien,maPhong) VALUES(?,?,91,N'Test quá khứ','CHO_KHAM',?,?,?)",
                    id, yesterday, bn3.getMaBenhNhan(), bs2.getMaNhanVien(), room);
            return id;
        });
        reject(() -> HangCho_BUS.tiepNhanVaoKham(bs2, pkQuaKhuCho), "Past CHO_KHAM cannot be started");

        String pkQuaKhuDang = Sql.transaction(c -> {
            String id = BoDem_DAO.layMaMoi(c, "PK", yesterday);
            Sql.update(c, "INSERT PhieuKham(maPhieuKham,ngayKham,soThuTu,lyDoKham,trangThai,maBenhNhan,maNhanVien,maPhong) VALUES(?,?,92,N'Test dang kham quá khứ','DANG_KHAM',?,?,?)",
                    id, yesterday, bn3.getMaBenhNhan(), bs2.getMaNhanVien(), room);
            return id;
        });
        var oldDang = KhamBenh_BUS.layPhieuCuaToi(bs2, pkQuaKhuDang);
        oldDang.setChanDoan("Cố sửa phiếu quá khứ");
        reject(() -> KhamBenh_BUS.luuKham(bs2, oldDang, List.of(), List.of(), List.of(), false), "Past DANG_KHAM cannot be edited/saved");
        reject(() -> KhamBenh_BUS.luuKham(bs2, oldDang, List.of(), List.of(), List.of(), true), "Past DANG_KHAM cannot be completed");

        // 6. Kiểm tra hóa đơn Bill metadata (14 cột) + nghiệp vụ công nợ chuẩn:
        //    - Thủ thuật đã HOÀN THÀNH (XONG) kể cả Bọc mão sứ 2tr -> BẮT BUỘC thu đủ 100% (không cho nợ).
        //    - Liệu trình ĐANG ĐIỀU TRỊ (DANG) vd Niềng răng 30tr (3 tháng / 3 buổi):
        //      + Buổi 1 (DANG): lập 1 hóa đơn 30tr, cho phép cọc 10tr -> chuyển tab Còn nợ (còn 20tr).
        //      + Buổi 2 (tiếp tục kế hoạch, vẫn DANG): KHÔNG lập hóa đơn trùng (0đ), lễ tân thu tiếp 10tr trên HĐ gốc -> còn 10tr.
        //      + Buổi 3 (tiếp tục kế hoạch, đánh dấu XONG): KHÔNG lập hóa đơn trùng, lễ tân tất toán 10tr -> Đã thanh toán.
        var dvSu = DichVu_BUS.themDichVu(ql, "Đội mão răng sứ test " + token, "2000000", "Phục hình", DichVu.PhamViApDung.THEO_RANG);
        var cdSu = new ChiDinhDichVu(pk1.getMaPhieuKham(), dvSu.getMaDichVu());
        cdSu.setDichVu(dvSu); cdSu.setSoRang("16"); cdSu.setSoLuong(1);
        var rSu = new DieuTriRang("16", new BigDecimal("2000000"));
        rSu.setTinhTrang("Mẻ răng"); rSu.setTrangThai(DieuTriRang.TrangThai.XONG);
        rSu.getTienTrinh().add(new DieuTriRang.TienTrinh(UUID.randomUUID().toString(), today, bs2.getMaNhanVien(), bs2.getMaNhanVien(), "Gắn mão hoàn tất", DieuTriRang.TrangThai.XONG));
        cdSu.getChiTietRang().put("16", rSu);
        rSu.setTrangThai(DieuTriRang.TrangThai.DANG);
        check(SoThu_BUS.tachDong(List.of(cdSu)).isEmpty(), "An unfinished single procedure is not billable");
        rSu.setTrangThai(DieuTriRang.TrangThai.XONG);
        pk1After.setChanDoan("Mẻ răng 16 - đã gắn mão");
        KhamBenh_BUS.luuKham(bs2, pk1After, List.of(), List.of(cdSu), List.of(), true, Map.of());
        String hdSu = SoThu_BUS.hoaDonCuaPhieu(bs2, pk1.getMaPhieuKham());
        var bill = SoThu_BUS.phieuThu(lt, hdSu);
        check(bill.hoaDon().size() >= 14, "Bill header includes full metadata for Group 11-style layout");
        check(bs2.getHoTen().equals(bill.hoaDon().get(11)), "Bill shows treating doctor name");
        check(!SoThu_BUS.choPhepTraTheoDot(lt, hdSu), "Completed procedure (XONG), even porcelain crown, MUST require 100% payment");

        for (var r : SoThu_BUS.quayDangMo(lt).rows()) SoThu_BUS.chot(new SessionContext(r.get(1), "LT", ChucVu.LE_TAN), "NV0007");
        if (SoThu_BUS.lichNhanCa(lt).rows().isEmpty()) DieuHanh_BUS.xepCa(ql, lt.getMaNhanVien(), today, ca, "Test");
        SoThu_BUS.nhanCa(lt);
        reject(() -> SoThu_BUS.thu(lt, hdSu, new BigDecimal("1000000"), "TIEN_MAT"), "Completed crown rejects 1M partial payment");
        SoThu_BUS.thu(lt, hdSu, new BigDecimal("2000000"), "TIEN_MAT");

        // Buổi 1: Niềng răng trọn gói 30tr ở trạng thái DANG
        HangCho_BUS.tiepNhanVaoKham(bs2, pk2.getMaPhieuKham());
        var pk2Live = KhamBenh_BUS.layPhieuCuaToi(bs2, pk2.getMaPhieuKham());
        var dvNieng = DichVu_BUS.themDichVu(ql, "Niềng răng trọn gói " + token, "30000000", "Chỉnh nha", DichVu.PhamViApDung.TOAN_CANH);
        Sql.transaction(c -> Sql.update(c, "UPDATE DichVu SET donViTinh=N'Gói' WHERE maDichVu=?", dvNieng.getMaDichVu()));
        var cdNieng = new ChiDinhDichVu(pk2.getMaPhieuKham(), dvNieng.getMaDichVu());
        dvNieng.setDonViTinh("Gói");
        cdNieng.setDichVu(dvNieng); cdNieng.setSoRang(""); cdNieng.setSoLuong(1);
        var rNieng = new DieuTriRang("", new BigDecimal("30000000"));
        rNieng.setTinhTrang("Răng khấp khểnh"); rNieng.setTrangThai(DieuTriRang.TrangThai.DANG);
        rNieng.getTienTrinh().add(new DieuTriRang.TienTrinh(UUID.randomUUID().toString(), today, bs2.getMaNhanVien(), bs2.getMaNhanVien(), "Tháng 1: gắn mắc cài", DieuTriRang.TrangThai.DANG));
        cdNieng.getChiTietRang().put("", rNieng);
        pk2Live.setChanDoan("Chỉnh nha mắc cài 3 tháng");
        KhamBenh_BUS.luuKham(bs2, pk2Live, List.of(), List.of(cdNieng), List.of(), true, Map.of(), new BigDecimal("30000000"));
        String hdNieng = SoThu_BUS.hoaDonCuaPhieu(bs2, pk2.getMaPhieuKham());
        check(hdNieng != null, "In-progress (DANG) braces course issues 1 master invoice at visit 1");
        check(SoThu_BUS.choPhepTraTheoDot(lt, hdNieng), "In-progress (DANG) braces course allows deposit / installment");
        SoThu_BUS.thu(lt, hdNieng, new BigDecimal("10000000"), "TIEN_MAT");
        check(new BigDecimal(SoThu_BUS.phieuThu(lt, hdNieng).hoaDon().get(8)).compareTo(new BigDecimal("20000000")) == 0, "Remaining debt 20M after 10M deposit");
        check(SoThu_BUS.conNo(lt, hdNieng).rows().size() == 1, "Master invoice moves to Con no tab");

        // Buổi 2: Tiếp tục kế hoạch cũ, vẫn DANG -> KHÔNG lập hóa đơn trùng, đóng tiếp 10tr trên HĐ gốc
        var pk2Lan2 = PhieuKham_BUS.lapPhieuKham(lt, bn2, bs2.getMaNhanVien(), null, "Tái khám siết dây cung tháng 2", null);
        HangCho_BUS.tiepNhanVaoKham(bs2, pk2Lan2.getMaPhieuKham());
        var pk2Lan2Live = KhamBenh_BUS.layPhieuCuaToi(bs2, pk2Lan2.getMaPhieuKham());
        var keHoach2 = KhamBenh_BUS.keHoachConLai(bs2, pk2Lan2.getMaPhieuKham());
        check(keHoach2.size() == 1, "Visit 2 pulls in-progress braces plan");
        var rLan2 = keHoach2.getFirst().getChiTietRang().get("");
        rLan2.getTienTrinh().add(new DieuTriRang.TienTrinh(UUID.randomUUID().toString(), today, bs2.getMaNhanVien(), bs2.getMaNhanVien(), "Tháng 2: thay dây cung", DieuTriRang.TrangThai.DANG));
        rLan2.setTrangThai(DieuTriRang.TrangThai.DANG);
        check(SoThu_BUS.tachDongChuaLapHoaDon(bs2, pk2Lan2Live, keHoach2).isEmpty(), "Visit 2 sees 0 unbilled lines");
        pk2Lan2Live.setChanDoan("Tái khám chỉnh nha tháng 2");
        KhamBenh_BUS.luuKham(bs2, pk2Lan2Live, List.of(), keHoach2, List.of(), true, Map.of(), BigDecimal.ZERO);
        check(SoThu_BUS.hoaDonCuaPhieu(bs2, pk2Lan2.getMaPhieuKham()) == null, "Visit 2 MUST NOT issue duplicate invoice");
        SoThu_BUS.thu(lt, hdNieng, new BigDecimal("10000000"), "CHUYEN_KHOAN");
        check(new BigDecimal(SoThu_BUS.phieuThu(lt, hdNieng).hoaDon().get(8)).compareTo(new BigDecimal("10000000")) == 0, "Remaining debt 10M after visit 2 installment");

        // Buổi 3: Tiếp tục kế hoạch cũ, đánh dấu XONG -> KHÔNG lập hóa đơn trùng, tất toán 10tr còn lại
        var pk2Lan3 = PhieuKham_BUS.lapPhieuKham(lt, bn2, bs2.getMaNhanVien(), null, "Tháo niềng tháng 3", null);
        HangCho_BUS.tiepNhanVaoKham(bs2, pk2Lan3.getMaPhieuKham());
        var pk2Lan3Live = KhamBenh_BUS.layPhieuCuaToi(bs2, pk2Lan3.getMaPhieuKham());
        var keHoach3 = KhamBenh_BUS.keHoachConLai(bs2, pk2Lan3.getMaPhieuKham());
        check(keHoach3.size() == 1, "Visit 3 pulls in-progress braces plan");
        var rLan3 = keHoach3.getFirst().getChiTietRang().get("");
        rLan3.getTienTrinh().add(new DieuTriRang.TienTrinh(UUID.randomUUID().toString(), today, bs2.getMaNhanVien(), bs2.getMaNhanVien(), "Tháng 3: tháo mắc cài hoàn tất", DieuTriRang.TrangThai.XONG));
        rLan3.setTrangThai(DieuTriRang.TrangThai.XONG);
        pk2Lan3Live.setChanDoan("Hoàn tất chỉnh nha");
        KhamBenh_BUS.luuKham(bs2, pk2Lan3Live, List.of(), keHoach3, List.of(), true, Map.of(), BigDecimal.ZERO);
        check(SoThu_BUS.hoaDonCuaPhieu(bs2, pk2Lan3.getMaPhieuKham()) == null, "Visit 3 completion MUST NOT issue duplicate invoice");
        SoThu_BUS.thu(lt, hdNieng, new BigDecimal("10000000"), "TIEN_MAT");
        check(new BigDecimal(SoThu_BUS.phieuThu(lt, hdNieng).hoaDon().get(8)).signum() == 0, "Final payoff clears remaining debt");
        check(SoThu_BUS.conNo(lt, hdNieng).rows().isEmpty(), "Paid invoice leaves Con no tab");
        SoThu_BUS.chot(lt, "NV0007");

        // 7. Các vá lỗi nghiệp vụ lễ tân:
        //    - hoSoHomNay hiển thị bệnh nhân chờ khám/hẹn hôm nay (hoSo("") vẫn trả rỗng theo chuẩn bảo mật).
        //    - Hủy lượt chờ CHO_KHAM: xóa phiếu chờ, mở khóa tiếp nhận lại, ghi NhatKyNghiepVu.
        //    - Đặt lịch hẹn chặn trùng khung giờ của CÙNG bệnh nhân (dù khác bác sĩ) và chặn giờ 02:00 sáng.
        //    - Quản lý chốt ca thay khi lễ tân quên chốt.
        var pkHuy = PhieuKham_BUS.lapPhieuKham(lt, bn3, bs2.getMaNhanVien(), null, "Test hủy lượt chờ", null);
        check(TiepNhan_BUS.hoSoHomNay(lt).rows().stream().anyMatch(r -> r.get(0).equals(bn3.getMaBenhNhan())), "hoSoHomNay lists waiting patient");
        check(TiepNhan_BUS.hoSo(lt, "").rows().isEmpty(), "hoSo blank stays empty");
        PhieuKham_BUS.huyChoKhamCuaBenhNhan(lt, bn3.getMaBenhNhan(), "Khách bận về trước");
        check(Sql.read("SELECT COUNT(*) FROM PhieuKham WHERE maPhieuKham=?", pkHuy.getMaPhieuKham()).rows().getFirst().getFirst().equals("0"), "Cancelled CHO_KHAM removed");
        var pkLai = PhieuKham_BUS.lapPhieuKham(lt, bn3, bs2.getMaNhanVien(), null, "Tiếp nhận lại sau hủy", null);
        check(pkLai != null, "Can re-check-in after cancelling CHO_KHAM");
        PhieuKham_BUS.huyChoKham(lt, pkLai.getMaPhieuKham(), "Dọn test");

        // Chặn đặt lịch 02:00 sáng & chặn trùng giờ cùng bệnh nhân khác bác sĩ
        LocalDate tomorrow = today.plusDays(1);
        DieuHanh_BUS.xepCa(ql, bs1.getMaNhanVien(), tomorrow, "Sáng", "Test");
        DieuHanh_BUS.xepCa(ql, bs2.getMaNhanVien(), tomorrow, "Sáng", "Test");
        reject(() -> DieuHanh_BUS.hen(lt, null, bn3.getMaBenhNhan(), bs1.getMaNhanVien(), tomorrow.atTime(2, 0), tomorrow.atTime(2, 30), "Nửa đêm"), "Reject 02:00 AM appointment");
        DieuHanh_BUS.hen(lt, null, bn3.getMaBenhNhan(), bs1.getMaNhanVien(), tomorrow.atTime(9, 0), tomorrow.atTime(9, 30), "Hẹn BS1");
        reject(() -> DieuHanh_BUS.hen(lt, null, bn3.getMaBenhNhan(), bs2.getMaNhanVien(), tomorrow.atTime(9, 15), tomorrow.atTime(9, 45), "Trùng BN khác BS"), "Reject overlapping appointment for same patient");

        // Quản lý chốt ca thay khi lễ tân quên chốt
        SoThu_BUS.nhanCa(lt);
        String caQuenChot = SoThu_BUS.quayDangMo(ql).rows().getFirst().getFirst();
        SoThu_BUS.chotCaThay(ql, caQuenChot, "Lễ tân ca trước quên chốt");
        check(SoThu_BUS.quayDangMo(ql).rows().isEmpty(), "Manager force-close frees cashier counter");
        var auditAll = DieuHanh_BUS.nhatKyNghiepVu(ql).rows();
        check(auditAll.stream().anyMatch(r -> "Hủy lượt chờ khám".equals(r.get(2))), "Audit logs HUY_PHIEU_CHO");
        check(auditAll.stream().anyMatch(r -> "Quản lý chốt ca thay".equals(r.get(2))), "Audit logs CHOT_CA_THAY");

        System.out.println("PASS NangCapNghiepVuIT: all upgrades + receptionist hardening (cancel waiting, patient overlap/hours guard, manager force-close shift, today queue, debt warning)!");
    }
}
