package bus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import dao.LeTanDAO;
import dao.DichVuDAO;
import entity.*;

/** Kiểm tra dữ liệu, quyền lễ tân và điều phối thu phí, lập phiếu, thanh toán, chốt ca. */
public final class LeTanBUS {
    /** Kho truy cập dữ liệu của nghiệp vụ. */
    private final LeTanDAO kho;
    /** Kho danh mục dùng để tra phí khám. */
    private final DichVuDAO khoQuanLy;
    /** Quản lý phiên để xác thực quyền trước khi thực hiện nghiệp vụ. */
    private final QuanLyPhienDangNhap phien;

    /**
     * Gắn các thành phần cần cho nghiệp vụ lễ tân.
     * @param kho kho dữ liệu nghiệp vụ
     * @param khoQuanLy kho danh mục dùng để tra phí khám
     * @param phien bộ quản lý phiên và quyền của nhân viên
     */
    public LeTanBUS(LeTanDAO kho, DichVuDAO khoQuanLy, QuanLyPhienDangNhap phien) {
        this.kho = kho;
        this.khoQuanLy = khoQuanLy;
        this.phien = phien;
    }

    /**
     * Kiểm tra quyền lễ tân và lấy phiên đang làm việc.
     * @return phiên đăng nhập
     */
    public PhienDangNhap phienLeTan() { return phien.kiemTraQuyen(ChucVu.LE_TAN); }

    /** @return mã lễ tân */
    private String maLeTan() { return phienLeTan().getMaNhanVien(); }

    /** @return danh sách bệnh nhân */
    public List<BenhNhan> danhSachBenhNhan() {
        maLeTan();
        return kho.danhSachBenhNhan();
    }

    /**
     * Tra cứu bệnh nhân.
     * @param tieuChi tiêu chí dùng để tìm hồ sơ
     * @param tuKhoa chuỗi tìm theo tiêu chí đã chọn
     * @return danh sách bệnh nhân
     */
    public List<BenhNhan> traCuuBenhNhan(String tieuChi, String tuKhoa) {
        maLeTan();
        if (tuKhoa == null || tuKhoa.isBlank()) return List.of();
        return kho.traCuuBenhNhan(tieuChi == null ? "Mã" : tieuChi, tuKhoa.trim());
    }

    /**
     * Lấy lịch sử phiếu khám.
     * @param maBenhNhan mã bệnh nhân
     * @return danh sách phiếu khám tại quầy
     */
    public List<PhieuLeTan> lichSuPhieuKham(String maBenhNhan) {
        maLeTan();
        if (maBenhNhan == null || maBenhNhan.isBlank()) return List.of();
        return kho.lichSuPhieuKham(maBenhNhan.trim());
    }

    /**
     * Tìm bệnh nhân.
     * @param tuKhoa chuỗi tìm theo tiêu chí đã chọn
     * @return danh sách bệnh nhân
     */
    public List<BenhNhan> timBenhNhan(String tuKhoa) {
        maLeTan();
        if (tuKhoa == null || tuKhoa.isBlank()) return List.of();
        return kho.timBenhNhan(tuKhoa.trim());
    }

    /**
     * Lưu bệnh nhân.
     * @param bn bệnh nhân
     * @return bệnh nhân
     */
    public BenhNhan luuBenhNhan(BenhNhan bn) {
        maLeTan();
        if (bn == null) throw new IllegalArgumentException("Chưa nhập hồ sơ bệnh nhân.");
        String ten = bn.hoTen() == null ? "" : bn.hoTen().trim();
        String sdt = bn.soDienThoai() == null ? "" : bn.soDienThoai().trim();
        String cccd = chuanHoa(bn.cccd());
        if (ten.isEmpty() || ten.length() > 100)
            throw new IllegalArgumentException("Họ tên cần từ 1 đến 100 ký tự.");
        if (!sdt.matches("0\\d{9}"))
            throw new IllegalArgumentException("Số điện thoại gồm 10 số, bắt đầu bằng 0.");
        if (cccd != null && !cccd.matches("\\d{12}"))
            throw new IllegalArgumentException("CCCD phải gồm 12 số hoặc để trống.");
        if (bn.ngaySinh() != null && bn.ngaySinh().isAfter(LocalDate.now()))
            throw new IllegalArgumentException("Ngày sinh không được ở tương lai.");
        return kho.luuBenhNhan(new BenhNhan(bn.maBenhNhan(), ten, sdt, bn.ngaySinh(),
                cccd, chuanHoa(bn.diaChi()), chuanHoa(bn.tienSuDiUng())));
    }

    /**
     * Bỏ khoảng trắng thừa và dùng null cho trường không có nội dung.
     * @param s chuỗi cần xử lý
     * @return chuỗi sau khi chuẩn hóa
     */
    private String chuanHoa(String s) { return s == null || s.isBlank() ? null : s.trim(); }

    /**
     * Lấy danh sách phòng.
     * @return danh sách phòng khám tại quầy
     */
    public List<PhongLeTan> danhSachPhong() { maLeTan(); return kho.danhSachPhong(); }

    /**
     * Lấy danh sách lượt.
     * @param maPhong mã phòng
     * @return danh sách phiếu khám tại quầy
     */
    public List<PhieuLeTan> danhSachLuot(String maPhong) {
        maLeTan();
        return kho.danhSachLuot(maPhong, LocalDate.now());
    }

    /**
     * Tra hóa đơn phí khám chưa gắn với phiếu khám.
     * @param maBenhNhan mã bệnh nhân
     * @return hóa đơn tại quầy
     */
    public HoaDonLeTan phiChuaDung(String maBenhNhan) {
        maLeTan();
        return kho.phiChuaDung(maBenhNhan);
    }

    /**
     * Lấy giá niêm yết của dịch vụ phí khám đang phục vụ.
     * @return số tiền
     */
    public BigDecimal mucPhiKham() {
        maLeTan();
        return khoQuanLy.danhSachDichVu().stream().filter(d -> d.getMaDichVu().equals("DV0001")
                && d.getTrangThai() == TrangThaiDichVu.DANG_PHUC_VU)
                .map(DichVu::getDonGiaNiemYet).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Chưa có phí khám DV0001 đang phục vụ."));
    }

    /**
     * Đọc tiền khách đưa và kiểm tra số dương có tối đa hai chữ số thập phân.
     * @param vanBan chuỗi văn bản đầu vào
     * @return số tiền
     */
    private BigDecimal tien(String vanBan) {
        try {
            BigDecimal so = new BigDecimal(vanBan == null ? "" : vanBan.trim());
            if (so.signum() <= 0 || so.scale() > 2) throw new NumberFormatException();
            return so;
        } catch (NumberFormatException loi) {
            throw new IllegalArgumentException("Tiền khách đưa phải là số dương, tối đa 2 chữ số thập phân.");
        }
    }

    /**
     * Ghi nhận khoản phí khám ban đầu tại quầy.
     * @param maBenhNhan mã bệnh nhân
     * @param hinhThuc hình thức thanh toán
     * @param tienKhachDua số tiền khách đã đưa
     * @return hóa đơn tại quầy
     */
    public HoaDonLeTan thuPhi(String maBenhNhan, HinhThucThanhToan hinhThuc, String tienKhachDua) {
        String nguoiThu = maLeTan();
        if (maBenhNhan == null || maBenhNhan.isBlank())
            throw new IllegalArgumentException("Chọn bệnh nhân trước khi thu phí.");
        if (hinhThuc == null) throw new IllegalArgumentException("Chọn hình thức thanh toán.");
        return kho.thuPhi(maBenhNhan, hinhThuc, tien(tienKhachDua), nguoiThu);
    }

    /**
     * Lập phiếu khám cho bệnh nhân tại phòng đã chọn.
     * @param maBenhNhan mã bệnh nhân
     * @param maPhong mã phòng
     * @param lyDoKham lý do khám
     * @return phiếu khám tại quầy
     */
    public PhieuLeTan lapPhieu(String maBenhNhan, String maPhong, String lyDoKham) {
        maLeTan();
        if (maBenhNhan == null || maBenhNhan.isBlank() || maPhong == null || maPhong.isBlank())
            throw new IllegalArgumentException("Chọn bệnh nhân và phòng khám.");
        String lyDo = lyDoKham == null ? "" : lyDoKham.trim();
        if (lyDo.isEmpty() || lyDo.length() > 300)
            throw new IllegalArgumentException("Lý do khám cần từ 1 đến 300 ký tự.");
        return kho.lapPhieu(maBenhNhan, maPhong, lyDo);
    }

    /**
     * Liệt kê phiếu đã khám xong còn chờ thanh toán.
     * @return danh sách phiếu khám tại quầy
     */
    public List<PhieuLeTan> phieuChoThanhToan() { maLeTan(); return kho.phieuChoThanhToan(); }
    /**
     * Tra các dòng dịch vụ thuộc phiếu khám.
     * @param maPhieu mã phiếu khám
     * @return danh sách dịch vụ thanh toán
     */
    public List<DichVuThanhToan> dichVuTheoPhieu(String maPhieu) {
        maLeTan(); return kho.dichVuTheoPhieu(maPhieu);
    }

    /**
     * Ghi hóa đơn dịch vụ và cập nhật trạng thái thanh toán của lượt khám.
     * @param maPhieu mã phiếu khám
     * @param hinhThuc hình thức thanh toán
     * @param tienKhachDua số tiền khách đưa để thanh toán dịch vụ
     * @return hóa đơn tại quầy
     */
    public HoaDonLeTan thanhToanDichVu(String maPhieu, HinhThucThanhToan hinhThuc,
            String tienKhachDua) {
        String nguoiThu = maLeTan();
        if (maPhieu == null || maPhieu.isBlank())
            throw new IllegalArgumentException("Chọn lượt khám đã hoàn tất.");
        if (hinhThuc == null) throw new IllegalArgumentException("Chọn hình thức thanh toán.");
        return kho.thanhToanDichVu(maPhieu, hinhThuc, tien(tienKhachDua), nguoiThu);
    }

    /**
     * Tra ca làm việc chưa chốt của thu ngân.
     * @return ca thu ngân
     */
    public CaThuNgan caDangMo() { maLeTan(); return kho.caDangMo(); }
    /**
     * Mở ca.
     * @return ca thu ngân
     */
    public CaThuNgan moCa() { return kho.moCa(maLeTan()); }
    /**
     * Đối chiếu các khoản thu và ghi nhận kết thúc ca thu ngân.
     * @param maCa mã ca
     * @return ca thu ngân
     */
    public CaThuNgan chotCa(String maCa) {
        maLeTan();
        if (maCa == null || maCa.isBlank()) throw new IllegalArgumentException("Chưa có ca đang mở.");
        return kho.chotCa(maCa);
    }
    /**
     * Liệt kê hóa đơn thuộc ca thu ngân đang xét.
     * @param ca ca thu ngân cần xử lý
     * @return danh sách hóa đơn tại quầy
     */
    public List<HoaDonLeTan> hoaDonTrongCa(CaThuNgan ca) {
        maLeTan(); return ca == null ? List.of() : kho.hoaDonTrongCa(ca);
    }
    /**
     * Tra các ca thu ngân đã ghi nhận.
     * @return danh sách ca thu ngân
     */
    public List<CaThuNgan> lichSuCa() { maLeTan(); return kho.lichSuCa(); }
}
