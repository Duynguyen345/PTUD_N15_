# SQL của nhánh feat-thanh-phu-ta và phần bác sĩ

> **Cài bản hiện tại:** chỉ mở [034_CAI_DAT_NHA_KHOA_MOT_LAN.sql](034_CAI_DAT_NHA_KHOA_MOT_LAN.sql) trong SSMS và bấm F5 toàn bộ file; xem [hướng dẫn ngắn](README.md). File có đủ 26 bảng, tài khoản và 40 bệnh nhân. Nội dung bên dưới là lịch sử các bản cũ, không phải các bước phải chạy thêm. Database đã có bảng được giữ nguyên; file 034 không reset dữ liệu.

## Trên máy đã thiết lập

N15_PTUD_DB đã chạy SQL chung của nhóm và được nâng cấp 021–028 ngày 10/11/2026 lúc 13:05. Có 25 bảng; 8 bệnh nhân, 6 phiếu và 6 hóa đơn mẫu gốc vẫn giữ nguyên. **Không chạy lại sqlchung.sql/seed gộp/reset vào DB này.** File seed gộp gốc có xóa dữ liệu mẫu; chỉ dùng khi thiết lập database mới trống.

Backup trước nâng cấp: `C:/Program Files/Microsoft SQL Server/MSSQL16.SQLEXPRESS2022/MSSQL/Backup/N15_PTUD_DB_before_doctor_20261110_130548.bak`. RESTORE VERIFYONLY và DBCC CHECKCONSTRAINTS đạt. Hash dữ liệu các cột gốc của 15 bảng trước/sau giống nhau; kiểm chứng này không đồng nghĩa đã thử RESTORE thực tế.

Database cũ `N15_PTUD_DB_LUU_TRU_20261110_111944` vẫn giữ riêng theo lựa chọn trước của người dùng. Không trộn vào database hiện tại.

## Máy khác, chưa có database

1. Cài SQL Server 2022/JDK 21/Maven. Xác định đúng instance và kết nối SSMS.
2. Chỉ trên database mới trống: chạy `schema/sqlchung.sql`, rồi `seed/seed_gop_n15_ptud_db.sql` của chính ZIP này. Không đồng thời chạy lại các file schema/seed rời đã được gộp.
3. Chọn database N15_PTUD_DB rồi chạy các migration ở bảng dưới theo thứ tự. Không sửa các SQL gốc.
4. Tạo login/user cho ứng dụng theo chính sách máy; cần quyền đọc/ghi dữ liệu, không cần sysadmin để chạy app. Cấp quyền tạo/alter schema chỉ cho người triển khai migration.
5. Sao chép `src/db.properties.example` thành `src/db.properties`, nhập JDBC/SQL login của máy đó. Không đưa file thật lên Git. Tài khoản mẫu NV0002 là đăng nhập ứng dụng, không phải SQL login.
6. Build lại sau khi sửa cấu hình vì resource được chép vào target/classes. Thử đăng nhập và đọc dữ liệu trước khi ghi.

## Nâng cấp database đang có dữ liệu

Backup COPY_ONLY,CHECKSUM và VERIFYONLY trước. Kiểm tra đúng schema nhóm feat-thanh-phu-ta; không dùng script này để tự trộn database từ bản bác sĩ cũ.

| Thứ tự | Script | Nội dung |
| --- | --- | --- |
| 1 | schema/021_bac_si_ghi_nhan.sql | Ghi nhận, sức khỏe tại lượt, phiên bản, nhật ký, snapshot/số lượng dịch vụ |
| 2 | schema/022_thuoc_snapshot.sql | Snapshot tên/đơn vị thuốc |
| 3 | schema/023_nhom_dich_vu.sql | Nhóm, đơn vị, từ khóa của danh mục có sẵn; không thay giá/tên |
| 4 | schema/024_ke_hoach_dieu_tri.sql | Kế hoạch/hạng mục/nhật ký và liên kết phí nhiều buổi |
| 5 | schema/025_toa_thuoc_chi_tiet.sql | Thuộc tính toa thuốc có cấu trúc |
| 6 | schema/026_mau_chuyen_mon.sql | Bảng lịch sử mẫu đã triển khai; V2 không còn dùng giao diện/lớp mẫu, giữ bảng để không mất dữ liệu |
| 7 | schema/027_ket_qua_khao_sat.sql | Nhận xét và tệp kết quả |
| 8 | schema/028_dich_vu_ghi_nhan.sql | Nhiều ghi nhận liên kết một dòng phí |
| 9 | seed/029_dich_vu_theo_anh.sql | Bổ sung Chốt kim loại/Chốt sợi theo ảnh người dùng; có guard, không đổi giá dòng gốc |

Trong SSMS mở từng file, chọn đúng database rồi Execute theo thứ tự. Hoặc dùng sqlcmd từ thư mục SourceCode/DATA:

```powershell
sqlcmd -S 'DESKTOP-U2K64B8\SQLEXPRESS2022' -E -d N15_PTUD_DB -b -i upgrade_bac_si.sql
```

upgrade_bac_si.sql là bộ gọi các file theo thứ tự, cần SQLCMD mode nếu mở bằng SSMS; lệnh `:r` tính từ thư mục làm việc DATA. Script không backup tự động, không xóa database và chỉ chạy seed bổ sung 029 có guard; không chạy lại seed gộp của nhóm. Các migration đã thử chạy lại trên TEST, dữ liệu 25 bảng giữ nguyên. Mỗi script dùng guard riêng; nếu lỗi thì dừng, giữ backup, xử lý lỗi trước khi tiếp tục; không có transaction chung bao toàn bộ tám file.

Sau nâng cấp: DBCC CHECKCONSTRAINTS WITH ALL_CONSTRAINTS; kiểm số bảng, dữ liệu cũ và đọc qua ứng dụng. Snapshot đơn giá lịch sử lấy hóa đơn cũ nếu có; trường hợp không có giá lịch sử thì UI ghi rõ là giá danh mục tham khảo, không nhận đó là giá tại thời điểm khám cũ.

Khôi phục: giữ lại database hiện tại; restore bản backup sang **tên khác** để đối chiếu bằng SSMS Restore Database → Files → Relocate all files. Không dùng WITH REPLACE hoặc xóa database đang chạy nếu chưa được chủ dữ liệu cho phép.

## Kiểm thử

Tất cả kiểm thử ghi dữ liệu chạy trên database có `_TEST_` trong tên. `TaiLieu/docs/evidence/thang/kiemthu/create-test-sql.ps1` tạo SQL thiết lập một database TEST mới; `run-tests.ps1` chạy hai bộ kiểm thử bằng cấu hình TEST riêng. Constraint TEST_CT_777 chỉ tồn tại ở TEST để gây lỗi giữa transaction; không áp dụng vào DB thật.

## Kiểm chứng V2

Ngày 10/11/2026 đã tạo mới N15_BACSI_TEST_V2_20261110_1716 bằng generator bàn giao: SQL chung + seed nhóm + 021–028 + 029. Có 16 dịch vụ; DBCC CHECKCONSTRAINTS hợp lệ; chạy lại 029 giữ nguyên hash danh mục. Bản live đã có 029 từ lần triển khai trước; không chạy lại SQL gộp hoặc reset ở đợt dọn UI này.

Giá 150.000đ/500.000đ của hai dịch vụ bổ sung lấy từ ảnh tham khảo người dùng, là dữ liệu danh mục demo, không phải bảng giá được xác nhận của một phòng khám thực tế. Backup trước 029: N15_PTUD_DB_before_catalog_20261110_141616.bak tại thư mục Backup của SQL instance.

## Bổ sung 030 — Nhiều dịch vụ trong một hạng mục phác đồ

Bản mới cần `schema/030_hang_muc_nhieu_dich_vu.sql` sau 024/028. File này thêm bảng `DuToanDichVu` và chuyển dự toán một dịch vụ cũ sang dòng con. Không sửa migration cũ, không xóa bảng/cột/nhật ký. Bản cũ không lưu số lượng dự toán nên chuyển với SL=1 và giữ đúng thành tiền cũ; chỉ dịch vụ mới mới có số lượng chi tiết.

Khi nâng cấp database đang dùng, lưu việc đang nhập và đóng các bản app cũ. Chạy từ `SourceCode/DATA`:

```powershell
sqlcmd -S 'DESKTOP-U2K64B8\SQLEXPRESS2022' -E -d N15_PTUD_DB -b -i upgrade_phacdo_030.sql
```

Wrapper tạo backup COPY_ONLY,CHECKSUM, RESTORE VERIFYONLY, chạy 030 rồi so SHA-256 dữ liệu kế hoạch/hạng mục/nhật ký trước-sau. Không chạy lại SQL chung hoặc seed gộp. Ứng dụng mới vẫn đọc được phác đồ trước 030 nhưng chặn lưu bằng thông báo BS31; không tự chạy DDL. Không chạy app cũ để sửa phác đồ sau khi nâng cấp.

Dự toán là tham khảo, không tạo phí cuối lượt. Dịch vụ thực tế và chống thu trùng theo hạng mục vẫn thuộc luồng khám. Trạng thái/đồng ý của bệnh nhân vẫn được BUS kiểm tra. TEST dùng thêm `setup-phacdo-test.sql` để gây lỗi rollback; **không chạy fixture TEST trên live**.

Máy hiện tại: 030 đã triển khai vào N15_PTUD_DB ngày 10/11/2026 lúc 22:12 sau khi người dùng đồng ý, 2 dự toán cũ được giữ. Xem bằng chứng phacdo-multi-20261110/live-upgrade.log.
