# Hệ thống quản lý Phòng khám Nha khoa Sài Gòn - Nhóm 15

Ứng dụng desktop quản lý phòng khám nha khoa xây dựng bằng **Java 21**, **JavaFX 21**, **Maven** và **SQL Server**, theo kiến trúc phân lớp OOP (`gui` -> `bus` -> `dao`, dùng chung `entity`, `connectDB`, `util`).

---

## Phân công nhiệm vụ 4 thành viên

| Thành viên | Vai trò phụ trách | Phạm vi công việc chính |
|---|---|---|
| **Nguyễn Tuấn Duy** | **Quản lý** | Khung ứng dụng chính (`GD_Chinh`), xác thực đăng nhập/đăng xuất và kiểm tra phân quyền (`TaiKhoan_BUS`, `QuyenUtil`); quản lý nhân sự & tài khoản (`NhanVienView`, `NhanVien_BUS`); phân ca làm việc, thay ca bác sĩ đột xuất và nhật ký nghiệp vụ (`LichPhongKhamView`, `DieuHanh_BUS`); quản lý danh mục dịch vụ (`GD_QLDichVu`), hàng hóa/tồn kho (`GD_QLHangHoa`); duyệt giảm giá, mở lại phiếu, chốt ca thay khi cần; thu chi, thống kê và báo cáo lượt khám (`ThuChiView`, `GD_BaoCao`). |
| **Hoàng Đình Huy** | **Lễ tân & Thu ngân** | Quản lý hồ sơ bệnh nhân không load-all (`HoSoBenhNhanView`, `TiepNhan_BUS`, `BenhNhan_BUS`); tiếp nhận khám theo bác sĩ trong ca trực (tự xác định phòng theo lịch trực, cấp STT theo phòng, in phiếu tiếp nhận, hủy lượt chờ, cảnh báo công nợ cũ); quản lý lịch hẹn 3 trạng thái (`Đặt lịch trước`, `Đã tới quầy`, `Hủy lịch`), kiểm tra lịch trống/gợi ý bác sĩ và tiếp nhận trực tiếp từ lịch hẹn; thanh toán cuối lượt & theo dõi công nợ liệu trình nhiều buổi (`ThanhToanView`, `SoThuView`, `SoThu_BUS`), in hóa đơn (`HoaDonBillView`); nhận ca, đối chiếu, chốt ca bàn giao và xuất bảng kê Excel (`ChotCaView`). |
| **Huỳnh Quốc Thắng** | **Bác sĩ** | Luồng khám lâm sàng và điều trị (`GD_KhamBenh`, `KhamBenh_BUS`, `HangCho_BUS`): hàng chờ khám theo ca trực (chặn khám phiếu ngày quá khứ), chẩn đoán theo sơ đồ răng FDI (`SoDoRang`), lập kế hoạch điều trị với đơn giá riêng cho từng răng (`DieuTriView`), cập nhật tiến trình điều trị theo ngày (`Chờ thực hiện`, `Đang điều trị`, `Hoàn thành`, `Đã hủy`) và tiếp tục kế hoạch ở các buổi tái khám. |
| **Phan Chí Thanh** | **Bác sĩ** | Hỗ trợ chuyên môn luồng bác sĩ: chuẩn hóa chọn nhanh tình trạng răng/thủ thuật, kê đơn thuốc và xem/in đơn thuốc (`KeDonThuocDialog`, `DonThuocView`), đặt lịch tái khám có kiểm tra lịch trống ngay từ màn khám, tra cứu lịch sử khám theo điều kiện (`GD_LichSuKham`) và xem kết quả/tệp đính kèm. |

---

## Các tính năng chính

- **Phân quyền theo vai trò (`QUAN_LY`, `LE_TAN`, `BAC_SI`)**: kiểm tra quyền tại cả giao diện lẫn tầng BUS (`QuyenUtil.kiemTraQuyen`), mật khẩu lưu dạng băm trong bảng `TaiKhoan`. Sau khi đăng nhập, mỗi vai trò mở thẳng màn hình làm việc chính (`Quản lý` -> Thu chi & thống kê, `Lễ tân` -> Hồ sơ bệnh nhân, `Bác sĩ` -> Khám và điều trị).
- **Không load-all dữ liệu**: các màn hình tra cứu (`Hồ sơ bệnh nhân`, tab `Đã thanh toán`, `Lịch sử khám`, `Quản lý dịch vụ`, `Quản lý hàng hóa`) mặc định trống và chỉ truy vấn SQL khi nhập từ khóa hoặc chọn bộ lọc; màn `Quản lý nhân viên` có phân trang 20/50/100 dòng.
- **Lịch trực linh hoạt theo bác sĩ và phòng**: Quản lý phân ca làm việc theo ngày/ca/phòng, hỗ trợ **Thay ca đột xuất** trong 1 transaction (tự chuyển phiếu chờ/đang khám giữ nguyên STT, cập nhật lịch hẹn và ghi `NhatKyNghiepVu`).
- **Kiểm tra lịch trống thông minh**: chặn đặt lịch giờ quá khứ, trước 07:00, trùng bác sĩ hoặc trùng khung giờ của cùng bệnh nhân; tự gợi ý bác sĩ khác đang rảnh hoặc khung giờ gần nhất kèm thời gian chờ.
- **Điều trị chi tiết theo từng răng (Sơ đồ răng FDI)**: gắn từng răng với tình trạng, thủ thuật và đơn giá riêng (không gom chung số lượng), lưu lịch sử tiến trình theo ngày.
- **Thanh toán 1 lần & công nợ liệu trình nhiều buổi**:
  - Thủ thuật đã **Hoàn thành** (`XONG`) bắt buộc thanh toán đủ 100%.
  - Liệu trình nhiều buổi ở trạng thái **Đang điều trị** (`DANG`, ví dụ Niềng răng trọn gói, Implant 2 giai đoạn) phát hành 1 hóa đơn theo `maKeHoach`, cho phép đặt cọc / thu theo đợt tại tab **Còn nợ**; các buổi tái khám tiếp theo kéo lại kế hoạch cũ sẽ không lập hóa đơn trùng.
  - Tính tổng tiền bằng phương thức dẫn xuất `getTongTien()` của `entity.HoaDon` (chỉ đọc, không có setter).

---

## Cấu trúc thư mục

```text
Dev_Proj/
├── README.md
├── SourceCode/
│   ├── pom.xml                       # Cấu hình Maven (Java 21, JavaFX 21, MSSQL JDBC, ZXing)
│   ├── run.bat                       # Chạy nhanh 1 cửa sổ ứng dụng
│   ├── mo_3_dang_nhap.bat            # Mở sẵn 3 cửa sổ đăng nhập để demo song song 3 vai trò
│   ├── DATA/
│   │   ├── 034_CAI_DAT_NHA_KHOA_MOT_LAN.sql   # Tạo DB N15_PTUD_DB đầy đủ schema + dữ liệu mẫu
│   │   ├── 038_NHAT_KY_NGHIEP_VU.sql          # Bảng NhatKyNghiepVu đối soát thay ca/hủy chờ/chốt thay
│   │   ├── 039_BO_SUNG_DEMO_SACH.sql          # Bổ sung dữ liệu demo sạch cho các ca kiểm thử
│   │   └── 040_LIEU_TRINH_CONG_NO.sql         # Liên kết maKeHoach trên DongDieuTri + gói Niềng răng/Implant
│   ├── src/
│   │   ├── main/App.java             # Điểm khởi chạy ứng dụng JavaFX
│   │   ├── entity/                   # Các lớp thực thể OOP (HoaDon, ChiTietHoaDon, PhieuKham, BenhNhan...)
│   │   ├── dao/                      # Truy vấn SQL Server (JDBC)
│   │   ├── bus/                      # Nghiệp vụ & transaction (SoThu_BUS, KhamBenh_BUS, DieuHanh_BUS...)
│   │   ├── gui/                      # Giao diện JavaFX (FXML, Controller, View, ungdung.css)
│   │   ├── connectDB/                # Kết nối SQL Server đọc từ db.properties
│   │   ├── util/                     # Phân quyền, định dạng, validate, xuất Excel
│   │   └── db.properties.example     # File cấu hình kết nối mẫu
│   └── test/                         # Các lớp kiểm thử tích hợp & kiểm thử giao diện JavaFX
└── TaiLieu/                          # Tài liệu nghiệp vụ và kịch bản kiểm thử
```

---

## Hướng dẫn cài đặt và chạy

### Yêu cầu môi trường
- **JDK 21**
- **Apache Maven 3.9+**
- **Microsoft SQL Server** (2019 / 2022 Express hoặc Developer, bật TCP/IP cổng `1433`)

### Các bước thiết lập
1. **Khởi tạo cơ sở dữ liệu**:
   - Mở SQL Server Management Studio (SSMS) và chạy toàn bộ file `SourceCode/DATA/034_CAI_DAT_NHA_KHOA_MOT_LAN.sql` để tạo database `N15_PTUD_DB` cùng dữ liệu mẫu.
   - Chạy bổ sung (nếu cài từ bản 034 cũ): `038_NHAT_KY_NGHIEP_VU.sql`, `039_BO_SUNG_DEMO_SACH.sql`, `040_LIEU_TRINH_CONG_NO.sql` trên database `N15_PTUD_DB`.
2. **Cấu hình kết nối DB**:
   - Copy `SourceCode/src/db.properties.example` thành `SourceCode/src/db.properties`.
   - Điền đúng chuỗi kết nối `db.url`, `db.user`, `db.password` của máy local.
3. **Biên dịch và chạy ứng dụng**:
   ```bash
   cd SourceCode
   mvn compile
   mvn javafx:run
   ```
   Hoặc chạy trực tiếp `SourceCode/run.bat` (1 cửa sổ) / `SourceCode/mo_3_dang_nhap.bat` (mở 3 cửa sổ đăng nhập riêng biệt để demo đồng thời Quản lý, Lễ tân và Bác sĩ).

---

## Tài khoản demo

Mật khẩu mặc định của các tài khoản demo trong `N15_PTUD_DB`: `123456`

| Vai trò | Tên đăng nhập | Họ tên |
|---|---|---|
| Quản lý | `NV0007` | Nguyễn Tuấn Duy |
| Lễ tân | `NV0001` | Hoàng Đình Huy |
| Lễ tân | `NV0004` | Phạm Thu Hà |
| Bác sĩ | `NV0002` | Huỳnh Quốc Thắng |
| Bác sĩ | `NV0003` | Lê Minh Châu |
| Bác sĩ | `NV0009` | Nguyễn Thị Minh Anh |
| Bác sĩ | `NV0010` | Trần Quang Khải |

---

## Kiểm thử

Thư mục `SourceCode/test/` chứa các bộ kiểm thử tích hợp và kiểm thử giao diện JavaFX (luôn chạy trên database tạm cô lập có tiền tố `N15_Plan_Test_037_`, không ghi vào database chính):
- `NangCapNghiepVuIT`: kiểm thử tiếp nhận tự xác định phòng, thay ca 1 transaction, chặn khám quá khứ, khóa thu 100% thủ thuật hoàn thành, thu theo đợt liệu trình 3 buổi không lập trùng hóa đơn, hủy lượt chờ, chặn trùng lịch bệnh nhân và quản lý chốt ca thay.
- `DieuTriLienThongIT`: kiểm thử đơn giá riêng từng răng, lưu nháp, tiến trình append-only, đơn thuốc, kế hoạch nhiều lượt và gợi ý lịch trống.
- `NghiepVuHaiCaIT`: kiểm thử thu tiền nhiều đợt qua 2 ca thu ngân và đối chiếu thu chi.
- `NhanSuTimKiemIT`: kiểm thử quản lý nhân sự/tài khoản, phân quyền và tra cứu không load-all.
- `gui.LeTanGiaoDienIT`, `gui.DieuTriGiaoDienIT`, `gui.NhanSuGiaoDienIT`: kiểm thử luồng giao diện JavaFX thực tế cho 3 vai trò.
