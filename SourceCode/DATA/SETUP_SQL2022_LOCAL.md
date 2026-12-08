> Biên bản thiết lập ban đầu lúc 11:19; số liệu 15 bảng/81 Java bên dưới là trước nâng cấp bác sĩ. Hiện tại xem [README_BAC_SI.md](README_BAC_SI.md) và hồ sơ evidence/thang: đã thêm migration 021–028, 25 bảng.

# Thiết lập SQL Server 2022 — nhánh feat-thanh-phu-ta

Ngày thực hiện: 10/11/2026.

## Source và SQL sử dụng

- Source thật: G:/Dev_Prj_PhongKhamNhaKhoa-feat-thanh-phu-ta.
- ZIP gốc SHA-256: fa6650de0e570b13d3e8e8f50480fd8bb7b3f88e93e853935024b8ec84c24f26.
- Trước khi thiết lập, tất cả file trong thư mục source khớp ZIP gốc.
- Chạy nguyên bản SourceCode/DATA/schema/sqlchung.sql, rồi
  SourceCode/DATA/seed/seed_gop_n15_ptud_db.sql trên database mới, còn trống.
- Không chỉnh sửa file Java, FXML, pom.xml, entity, BUS, DAO hoặc SQL gốc.
- Không chạy script reset/seed trên database cũ.

## Kết nối trên máy hiện tại

- SQL Server: DESKTOP-U2K64B8\SQLEXPRESS2022 (SQL Server 2022, 16.0.1210.3).
- JDBC: localhost:1433; databaseName=N15_PTUD_DB.
- Source đọc cấu hình tại SourceCode/src/db.properties.
- Tài khoản SQL riêng: nhom15_thanh_local; chỉ db_datareader và db_datawriter.
  Không dùng sa, không có quyền sysadmin. Mật khẩu sinh ngẫu nhiên chỉ lưu trong
  cấu hình cục bộ; không đưa file cấu hình hoặc target vào Git.

## Dữ liệu cũ được giữ ở đâu

Người dùng đã chọn đổi tên database cũ thành bản lưu trữ, rồi tạo N15_PTUD_DB mới.

- Database lưu trữ: N15_PTUD_DB_LUU_TRU_20261110_111944.
- Full backup COPY_ONLY, CHECKSUM: C:/Program Files/Microsoft SQL Server/MSSQL16.SQLEXPRESS2022/MSSQL/Backup/N15_PTUD_DB_before_thanh_20261110_111944.bak.
- RESTORE VERIFYONLY xác nhận backup hợp lệ.
- Đối chiếu toàn bộ bản ghi của 21 bảng bằng SHA-256, sắp theo khóa chính:
  trước và sau đổi tên giống nhau. 11 bệnh nhân, 20 phiếu khám, 4 hóa đơn cũ
  vẫn nằm trong database lưu trữ; không chuyển/trộn chúng vào database mới.
- Cả database mới và bản lưu trữ đều ONLINE.

## Dữ liệu mới

Database N15_PTUD_DB có đúng 15 bảng của SQL nhóm. Dữ liệu bên dưới là
**dữ liệu mẫu do nhóm cung cấp**, không phải hồ sơ khám phát sinh thực tế.

| Bảng | Số dòng sau seed |
| --- | ---: |
| BenhNhan | 8 |
| NhanVien | 8 |
| TaiKhoan | 7 |
| PhongKham | 4 |
| DichVu | 14 |
| Thuoc | 10 |
| PhieuKham | 6 |
| HoaDon | 6 |
| HoSoBenhAn | 4 |

Đã chạy DBCC CHECKCONSTRAINTS: không ghi nhận vi phạm.

## File thay đổi

- .gitignore: bỏ qua SourceCode/src/db.properties, output build và backup .bak.
- SourceCode/run.bat: tự tìm JDK trên PATH khi JAVA_HOME cũ không hợp lệ;
  dùng đường dẫn đầy đủ đến mvn.cmd. Máy hiện tại có JAVA_HOME=D:/Java/ đã mất.
- SourceCode/src/db.properties: cấu hình cục bộ mới (Git bỏ qua).
- SourceCode/DATA/SETUP_SQL2022_LOCAL.md: báo cáo này.

## Kết quả kiểm chứng

- Maven clean package, Java 21: thành công, biên dịch 81 file Java gốc.
  Có cảnh báo deprecated/unchecked sẵn có trong source.
- main.TestRunner nguyên bản trên database kiểm chứng của nhánh mới:
  **51 PASS / 0 FAIL**, kiểm tra cả JDBC Windows Authentication và tài khoản
  SQL đọc/ghi dùng cho cấu hình thật. Test ghi dữ liệu chỉ chạy trong database
  kiểm chứng; database đó đã được dọn sau khi lưu log.
- run.bat --check trong chính source trên ổ G: exit code 0.
- JDBC từ SourceCode/target/classes xác nhận đúng N15_PTUD_DB và 15 bảng.
- Đăng nhập BUS chỉ đọc trên database mới: NV0001, NV0002, NV0005, NV0007 đều đạt.
- Git check-ignore trong repo kiểm chứng: cấu hình thật và target được bỏ qua;
  db.properties.example vẫn có thể đưa lên Git.
- Đã mở app từ run.bat của source này: cửa sổ DentistClinic phản hồi,
  log khởi động chưa ghi lỗi. SSMS cũng đã mở.
- Chưa kiểm chứng thủ công đầy đủ các màn hình trên UI. Đây là kết quả thiết lập
  database/kết nối, không phải báo cáo hoàn tất cải tiến chức năng bác sĩ.

Log và đối chiếu chi tiết trên máy: C:/Users/ADMIN/Documents/Codex/2026-11-09/ti-p-t-c/thanh-sql-setup.

## Cách mở lại

1. Mở SourceCode/run.bat trong source feat-thanh-phu-ta.
2. Bác sĩ: NV0002 / 123456. Phụ tá: NV0005 / 123456.
   Lễ tân: NV0001 / 123456. Quản lý: NV0007 / 123456.
   Đây là tài khoản mẫu của nhóm.
3. Trong SSMS, kết nối DESKTOP-U2K64B8\SQLEXPRESS2022 bằng Windows Authentication;
   mở Databases → N15_PTUD_DB → Tables. Database có hậu tố LUU_TRU giữ dữ liệu cũ.
4. Không chạy lại sqlchung.sql hoặc seed gộp lên database đang có dữ liệu:
   schema tạo bảng từ đầu, seed gộp chứa bước thay dữ liệu mẫu.

Chưa tạo commit hoặc push Git. Chưa đóng gói bản hoàn thiện chức năng bác sĩ.
