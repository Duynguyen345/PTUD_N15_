# Phòng khám nha khoa — JavaFX

Đây là project JavaFX 21 được lấy từ gói `feat-thanh-phu-ta`, đã thay thế phần bác sĩ cũ trong thư mục `SourceCode`.

## Build và chạy

Yêu cầu JDK 21, Maven và SQL Server. Tại thư mục `SourceCode`:

```powershell
mvn clean compile
mvn javafx:run
```

Hoặc chạy `run.bat` trên Windows.

Ứng dụng cần SQL Server trước khi mở. Sao chép `src/db.properties.example` thành `src/db.properties`, điền cấu hình kết nối của máy. File `src/db.properties` bị Git bỏ qua, không đưa thông tin đăng nhập SQL lên repository.

Nếu là database mới, mở `DATA/034_CAI_DAT_NHA_KHOA_MOT_LAN.sql` trong SSMS và đọc `DATA/README.md` trước khi thực thi. Với database đã có dữ liệu, không chạy script cài mới hoặc migration khi chưa kiểm tra đúng phiên bản schema và có bản sao lưu.

## Cấu trúc

- `src/gui`: JavaFX/FXML và các view
- `src/bus`: nghiệp vụ
- `src/dao`: truy cập SQL Server
- `src/entity`: entity và trạng thái
- `src/connectDB`: kết nối cơ sở dữ liệu
- `src/util`: tiện ích
- `src/pic`: biểu tượng và sơ đồ răng
- `DATA`: script cài đặt/migration và hướng dẫn

Không commit `target/`, `.tools/`, `src/db.properties`, log, PID hoặc backup cục bộ.
