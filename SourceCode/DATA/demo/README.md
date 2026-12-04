# SQL sạch — test lúc 14:00 ngày 11/11/2026

**Thành viên cài trên máy mới: mở `../034_CAI_DAT_NHA_KHOA_MOT_LAN.sql` trong SSMS và bấm F5.** Xem [4 bước cài ngắn gọn](../README.md). File đã gồm schema, dữ liệu và kiểm tra; không cần chạy thêm các file bên dưới. Dữ liệu mặc định theo ngày chạy.

Phần dưới dành cho bảo trì/reset dữ liệu bằng PowerShell khi cần. **Không chạy hàng loạt các SQL cũ**: các file đó được giữ để đối chiếu lịch sử, không phải một chuỗi seed cần chạy lại.

## Bộ dữ liệu

- Schema 26 bảng, tương thích migration 030: `../schema/031_schema_day_du_may_moi.sql`.
- Seed: `../seed/033_demo_nhieu_benh_nhan.sql`; từ khóa tìm kiếm cho danh mục mới: `../seed/032_tu_khoa_may_moi.sql`.
- 40 bệnh nhân, 36 lượt, 4 phác đồ. Ngày 11/11 có 14 chờ + 2 đang khám + 4 hoàn tất. Mỗi phòng P001/P002 có đúng 1 người đang khám và 7 người chờ.
- Có phí chưa thu/đã thu, 2 phòng/bác sĩ, phác đồ ba buổi, đồng ý/từ chối, nhiều dịch vụ, đã/chưa thanh toán, lượt không dịch vụ, trẻ em/CCCD trống, 12 lượt lịch sử, toa cũ, tệp PNG, ngày hẹn và ca đã chốt.
- Kịch bản 268 ca: [Markdown](../../../TaiLieu/KICH_BAN_TEST_DAY_DU_20261111.md), [HTML để đọc/in](../../../TaiLieu/KICH_BAN_TEST_DAY_DU_20261111.html).

Tìm theo SĐT `0990000001`…`0990000040`; không dùng mã từ ảnh các ngày trước. Giá hiện tại: Đỗ Khánh Long chờ thu 900.000đ, Ngô Trí Hùng 100.000đ. Phác đồ 3 buổi chỉ có **một ngày hẹn tiếp theo trên mỗi lượt**, không tự tạo ba cuộc hẹn.

## Bệnh nhân dự phòng để test nối tiếp

- P001: Võ Thanh Mai đang khám; Lê Gia Hân và các SĐT 0990000017, 19, 21, 23, 25, 27 đang chờ (các số viết tắt cùng đầu 09900000).
- P002: Nguyễn Thảo Vy đang khám; Phạm Quốc Khánh và các SĐT 0990000018, 20, 22, 24, 26, 28 đang chờ.
- 0990000029–0990000034: đã đóng phí, chưa lập phiếu; dùng lễ tân lập phiếu rồi phụ tá nhận khám.
- 0990000035–0990000040, cùng 0990000001/11/16: chưa đóng phí, chưa có lượt; dùng test từ đầu.
- Hoàn tất người đang khám rồi phụ tá nhận người kế tiếp; không cần reset để test từng người. Tổng cộng 9 người chưa đóng phí và 7 người đã đóng phí chưa dùng.

Lịch sử mặc định hiển thị 10 lượt hoàn tất mới nhất: thời điểm hoàn tất mới hơn ở trên; cùng giây thì theo thứ tự nhật ký. Hồ sơ cũ chưa có nhật ký hoàn tất dùng ngày khám rồi mã phiếu để xếp. Bộ lọc ngày vẫn lọc theo ngày khám.

## Cách thay thế: cài bằng PowerShell

Cần SQL Server, `sqlcmd`, PowerShell; dùng tài khoản Windows có quyền tạo database trên instance đã chọn. Tại thư mục `SourceCode`:

```powershell
& ./DATA/demo/chuan_bi_demo.ps1 -Server '.\SQLEXPRESS' -Database 'N15_PTUD_DB' -NgayDemo '2026-11-11' -TaoMoi
```

Thay `Server` bằng instance thật. Database phải CHƯA TỒN TẠI. Nếu đã có `N15_PTUD_DB`, dùng tên TEST mới như `N15_DEMO_TEST_MANUAL`, không xóa DB cũ để ép cài. `-TaoMoi` từ chối tên đã có. Nếu cài bị lỗi, đọc log trước khi thử lại; script không tự xóa database vừa tạo.

Wrapper chạy schema → seed → từ khóa máy mới → kiểm tra. Các file tách chỉ chạy qua wrapper để dừng đúng khi lỗi. File gộp **034** xử lý toàn bộ trong một lần Execute ở SSMS chế độ thường, dùng transaction và dừng/rollback nếu có lỗi.

Sau cài, map tài khoản SQL ứng dụng theo cấu hình máy và cấp quyền đọc/ghi các bảng cần thiết, không bắt buộc `db_owner`/`sa`. Copy `src/db.properties.example` thành `src/db.properties`, sửa `db.url`, `db.user`, `db.password`. Không gửi file thật cho nhóm. Tài khoản **trong ứng dụng** ở máy mới dùng mật khẩu demo `123456`: NV0001 lễ tân, NV0002/NV0003 bác sĩ, NV0005/NV0006 phụ tá, NV0007 quản lý; NV0004 bị khóa.

Chạy JDK 21 + Maven: `mvn clean compile`, `mvn javafx:run`, hoặc `run.bat`. Entry point `main.App`. Maven lần đầu cần tải dependencies; bản ZIP chứa full source, không kèm JDK/Maven/cache.

## Database hiện tại và reset để test lại

Máy hiện tại dùng `N15_PTUD_DB` trên `DESKTOP-U2K64B8\SQLEXPRESS2022`. **Việc tạo file SQL không đồng nghĩa database đã được reset.** Bản source dùng seed 033; chỉ sau khi chạy thành công wrapper thì database mới có bộ dữ liệu này.

Lưu công việc, đóng app trên các máy đang dùng DB. Khi quyết định thay dữ liệu giao dịch thử bằng bộ sạch, tại `SourceCode` chạy:

```powershell
& ./DATA/demo/chuan_bi_demo.ps1 -Server 'DESKTOP-U2K64B8\SQLEXPRESS2022' -Database 'N15_PTUD_DB' -NgayDemo '2026-11-11' -ResetDemo
```

`-ResetDemo` **xóa và nạp lại** bệnh nhân/hồ sơ, lượt khám, hóa đơn, chỉ định/thuốc, ghi nhận/răng/kết quả, phác đồ/dự toán/nhật ký và ca thu ngân thử. Chỉ dùng cho dữ liệu giả lập. Tài khoản/mật khẩu, nhân viên, dịch vụ/giá, thuốc, hàng hóa, phòng/phân công, mẫu chuyên môn được giữ nguyên và kiểm tra hash trong transaction. File backup trước reset giữ dữ liệu cũ.

Script chỉ cho reset `N15_PTUD_DB` hoặc tên có `_TEST_`. Không có `-ResetDemo` thì dữ liệu đang có giữ nguyên. Đổi `-NgayDemo` mà không reset không dời ngày các lượt cũ.

Wrapper kiểm tra app trên máy đã đóng; tạo backup `COPY_ONLY,CHECKSUM` tên riêng và `RESTORE VERIFYONLY` trước khi reset. Backup ở thư mục SQL Server, không đưa vào ZIP. Có thể truyền `-BackupDirectory 'D:\SQLBackup'` nếu SQL Server có quyền ghi; đây là đường dẫn trên **máy SQL Server**. Dừng ngay nếu backup/kiểm tra thất bại.

Seed, kiểm tra dữ liệu và so sánh danh mục ở cùng transaction; lỗi giữa chừng thì rollback. P001/P002 phải đang nhận bệnh và đúng cặp NV0002/NV0005, NV0003/NV0006, nếu khác script dừng thay vì tự sửa phân công. Reset không tự trả giá/tên danh mục bạn đã sửa về mặc định; muốn danh mục mặc định hoàn toàn thì cài database mới.

Log được ghi vào TEMP hoặc `-EvidenceDirectory` chỉ định. Không có reset tự động khi mở app, không cần chạy lại SQL mỗi lần test.

## Kiểm tra trạng thái đầu buổi

Chạy ngay sau seed/reset, trước các bài thêm/sửa/thu tiền:

```powershell
sqlcmd -S 'DESKTOP-U2K64B8\SQLEXPRESS2022' -E -C -b -f 65001 -d N15_PTUD_DB -i ./DATA/demo/kiem_tra_demo.sql
```

Mặc định kiểm tra theo ngày hệ thống. Nếu seed ngày khác, đặt `SESSION_CONTEXT(N'NgayDemo')` đúng ngày đã seed trước khi chạy kiểm tra. Sau khi bạn thao tác, số lượng đổi là bình thường, không yêu cầu validator fixture ban đầu vẫn PASS.

Bộ này được chuẩn bị cho **11/11/2026 từ 14:00**. Giờ hóa đơn mẫu trong ngày là 07:00–10:00, không tự thuộc ca mở lúc 14:00. Mở ca mới trước khi thu tiền trong bài test.

## Khôi phục và giới hạn

Giữ đường dẫn `.bak` wrapper in ra. Khi cần quay lại, đóng các phiên, sao lưu trạng thái mới nếu cần giữ, rồi dùng Restore Database trong SSMS với đúng database/file backup. Không có lệnh `RESTORE WITH REPLACE` tự động trong bộ demo. Khôi phục sẽ thay thế những thao tác phát sinh sau thời điểm backup.

Tự chuẩn bị một PNG hợp lệ và một TXT cho bài kiểm tra định dạng; bộ nộp không kèm tệp kiểm thử. Giao diện lịch sử hiện tại đọc tệp cũ, không thêm luồng nhập kết quả mới.

Các harness ghi dữ liệu bắt buộc DB `_TEST_`. Constraint `TEST_CT_777`/`TEST_DT_777` chỉ dùng trong TEST; không cài chúng vào `N15_PTUD_DB`. Kịch bản tay, máy in thật và hai máy được người dùng ghi kết quả riêng; không coi test tự động là đã nghiệm thu hết thao tác.
