# Cài dữ liệu nha khoa

**Cài đặt hoặc nâng cấp trên máy thành viên: chỉ cần chạy duy nhất 1 file [034_CAI_DAT_NHA_KHOA_MOT_LAN.sql](034_CAI_DAT_NHA_KHOA_MOT_LAN.sql).**

1. Mở SSMS, kết nối SQL Server của máy bằng tài khoản có quyền tạo database.
2. Mở file `034_CAI_DAT_NHA_KHOA_MOT_LAN.sql`, bấm **F5 / Execute toàn bộ file** (không bôi đen riêng một đoạn).
3. Chờ dòng **CÀI ĐẶT / NÂNG CẤP THÀNH CÔNG**. File đã tích hợp trọn bộ lược đồ đến bản mới nhất (**042**): tự tạo `N15_PTUD_DB`, nhật ký nghiệp vụ (`NhatKyNghiepVu`), bảng giá theo vị trí răng (`GiaDichVuViTri`), phân bổ buổi liệu trình (`BuoiLieuTrinh`), 13 gói liệu trình mẫu, tài khoản demo, lịch phân ca, công nợ mẫu và 40 bệnh nhân/36 lượt theo ngày chạy.
4. Tạo `src/db.properties` từ `src/db.properties.example`, điền kết nối SQL Server của máy rồi chạy `run.bat` tại `SourceCode`.

Không cần bật SQLCMD Mode, không cần PowerShell/sqlcmd, không cần chạy thêm bất kỳ file SQL lẻ nào khác.

Nếu database đã có dữ liệu từ các bản cũ (035+), file **giữ nguyên toàn bộ chứng từ cũ** và chỉ tự động bổ sung các bảng/cột/danh mục liệu trình còn thiếu lên bản 042. Muốn cài bộ mới hoàn toàn riêng biệt: đổi `@TenCSDL` ở đầu file sang tên chưa dùng, rồi đặt cùng tên trong `db.properties`. Muốn dùng ngày cố định, đổi `@NgayDuLieu` ở đầu file.

> **Lưu ý khi chạy bằng `sqlcmd`:** Luôn thêm cờ `-f 65001 -I` (UTF-8 + `QUOTED_IDENTIFIER ON`), ví dụ: `sqlcmd -S localhost,1433 -U sa -P <mat_khau> -C -I -f 65001 -i 034_CAI_DAT_NHA_KHOA_MOT_LAN.sql` để tránh lỗi font tiếng Việt.

Tài khoản demo trong ứng dụng: `NV0001` lễ tân, `NV0002`/`NV0003` bác sĩ, `NV0007` quản lý; mật khẩu `123456`. Đây không phải tài khoản/mật khẩu kết nối SQL Server; file không tạo hay đổi SQL login của máy.

Các file tách dưới đây chỉ dùng bảo trì/reset theo [hướng dẫn riêng](demo/README.md), **không phải các bước cần chạy thêm sau file 034**:

- `schema/031_schema_day_du_may_moi.sql`: schema đầy đủ 26 bảng cho database mới.
- `seed/033_demo_nhieu_benh_nhan.sql`: 40 bệnh nhân, 36 lượt, mỗi phòng tối đa một người đang khám.
- `seed/032_tu_khoa_may_moi.sql`: từ khóa danh mục trên máy mới.
- `demo/chuan_bi_demo.ps1`: cài mới hoặc backup, xác minh rồi reset theo lựa chọn rõ ràng.
- `demo/kiem_tra_demo.sql`: kiểm tra 30 nhóm ràng buộc của bộ dữ liệu ban đầu.

Khi chủ động dùng cách bảo trì/reset: chạy qua wrapper theo hướng dẫn, không chạy hàng loạt seed/migration lịch sử. Database đã có dữ liệu không bị thay khi thiếu `-ResetDemo`. Giữ nguyên tài khoản và danh mục khi reset. File cấu hình riêng, log và backup không nằm trong bộ nộp.
