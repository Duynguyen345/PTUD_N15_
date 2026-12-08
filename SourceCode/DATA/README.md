# Cài dữ liệu nha khoa

**Cài trên máy thành viên: chỉ chạy [034_CAI_DAT_NHA_KHOA_MOT_LAN.sql](034_CAI_DAT_NHA_KHOA_MOT_LAN.sql).**

1. Mở SSMS, kết nối SQL Server của máy bằng tài khoản có quyền tạo database.
2. Mở file `034_CAI_DAT_NHA_KHOA_MOT_LAN.sql`, bấm **F5 / Execute toàn bộ file** (không bôi đen riêng một đoạn).
3. Chờ dòng **CÀI ĐẶT THÀNH CÔNG**. File tự tạo `N15_PTUD_DB`, lược đồ đã nâng cấp và tài khoản mẫu và 40 bệnh nhân/36 lượt. Ngày dữ liệu mặc định là ngày chạy.
4. Tạo `src/db.properties` từ `src/db.properties.example`, điền kết nối SQL Server của máy rồi chạy `run.bat` tại `SourceCode`.

Không cần bật SQLCMD Mode, không cần PowerShell/sqlcmd, không chạy thêm các file schema/seed. File này tự chứa toàn bộ SQL, có thể gửi riêng cho thành viên.

Nếu database đã có bảng, file **giữ nguyên và dừng**, không xóa dữ liệu hoặc nạp đè. Muốn cài bộ mới riêng: đổi `@TenCSDL` ở đầu file sang tên chưa dùng, rồi đặt cùng tên trong `db.properties`. Muốn dùng ngày cố định, đổi `@NgayDuLieu` ở đầu file. Nếu cài bị lỗi, đọc lỗi trong Messages; các bảng/dữ liệu của lần cài được rollback, database mới có thể còn trống để chạy lại.

CSDL đã cài bằng bộ 034 cũ cần nâng cấp trên bản sao bằng [035_NGHIEP_VU_PHONG_KHAM.sql](035_NGHIEP_VU_PHONG_KHAM.sql). Chọn tên bản sao trong SSMS trước khi chạy. Đối chiếu tổng tiền từng hóa đơn trả đủ và tổng đợt thu cũ. Khoản thu cũ thiếu ca tương ứng vẫn có trong báo cáo thực thu.

CSDL đang dùng nghiệp vụ 035 cần chạy [036_LE_TAN.sql](036_LE_TAN.sql) trên đúng CSDL trước khi dùng source mới. Bản cài 034 mới đã tích hợp 036 và lịch trực bác sĩ cho ngày demo. Quản lý xếp ca và phòng cho các ngày tiếp theo ở **Lịch làm việc**. Ca sáng trước 12 giờ, ca chiều từ 12 giờ đến trước 18 giờ và ca tối từ 18 giờ.

> **Lưu ý khi chạy bằng `sqlcmd`:** Luôn thêm cờ `-f 65001 -I` (UTF-8 + `QUOTED_IDENTIFIER ON`), ví dụ: `sqlcmd -S localhost,1433 -U sa -P <mat_khau> -d N15_PTUD_DB -C -I -f 65001 -i 035_NGHIEP_VU_PHONG_KHAM.sql` để tránh lỗi font tiếng Việt trong view `SoHoaDon` và các bảng dữ liệu.

Tài khoản demo trong ứng dụng: `NV0001` lễ tân, `NV0002`/`NV0003` bác sĩ, `NV0007` quản lý; mật khẩu `123456`. Đây không phải tài khoản/mật khẩu kết nối SQL Server; file không tạo hay đổi SQL login của máy.

Các file tách dưới đây chỉ dùng bảo trì/reset theo [hướng dẫn riêng](demo/README.md), **không phải các bước cần chạy thêm sau file 034**:

- `schema/031_schema_day_du_may_moi.sql`: schema đầy đủ 26 bảng cho database mới.
- `seed/033_demo_nhieu_benh_nhan.sql`: 40 bệnh nhân, 36 lượt, mỗi phòng tối đa một người đang khám.
- `seed/032_tu_khoa_may_moi.sql`: từ khóa danh mục trên máy mới.
- `demo/chuan_bi_demo.ps1`: cài mới hoặc backup, xác minh rồi reset theo lựa chọn rõ ràng.
- `demo/kiem_tra_demo.sql`: kiểm tra 30 nhóm ràng buộc của bộ dữ liệu ban đầu.

Khi chủ động dùng cách bảo trì/reset: chạy qua wrapper theo hướng dẫn, không chạy hàng loạt seed/migration lịch sử. Database đã có dữ liệu không bị thay khi thiếu `-ResetDemo`. Giữ nguyên tài khoản và danh mục khi reset. File cấu hình riêng, log và backup không nằm trong bộ nộp.

Cập nhật phần Thanh: bộ cài 034 đã kèm bảng giá theo vị trí răng, mẫu buổi liệu trình và số buổi trên chi tiết điều trị. Với database đã cài trước cập nhật này, chọn đúng database trong SSMS và chạy 041_THANH_DIEU_TRI_RANG.sql trước khi dùng giao diện điều trị mới. Script giữ nguyên dữ liệu hiện có. Mẫu liệu trình và giá theo vị trí cần được cấu hình trong các bảng tương ứng; chưa có mẫu thì dùng điều trị thông thường và giá niêm yết.
