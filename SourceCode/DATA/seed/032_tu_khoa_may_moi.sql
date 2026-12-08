-- Bổ sung từ đồng nghĩa khi cài danh mục MỚI bằng wrapper demo.
-- Không đổi danh mục đang dùng; không sửa migration 023/seed 031 đã chạy.
IF COALESCE(TRY_CONVERT(bit,SESSION_CONTEXT(N'DanhMucMoi')),0)=1
BEGIN
    UPDATE d SET tuKhoa=s.tuKhoa,donViTinh=s.donViTinh FROM dbo.DichVu d JOIN (VALUES
    ('DV0001',N'Phí khám ban đầu',N'khám',N'Lần'),
    ('DV0002',N'Cạo vôi răng',N'lấy cao răng',N'Lần'),
    ('DV0003',N'Hàn răng composite',N'trám răng composite',N'Răng'),
    ('DV0004',N'Nhổ răng thường',N'nhổ răng',N'Răng'),
    ('DV0005',N'Tẩy trắng răng',N'tẩy trắng',N'Lần'),
    ('DV0006',N'Chụp phim Panorama',N'panorex toàn cảnh',N'Phim'),
    ('DV0007',N'Trát răng sâu',N'trám răng hàn răng',N'Răng'),
    ('DV0008',N'Lấy tủy răng',N'chữa tủy điều trị nội nha',N'Răng'),
    ('DV0009',N'Đội mão răng sứ',N'bọc răng mão răng',N'Răng'),
    ('DV0012',N'Tẩy trắng tại nhà (kèm máng)',N'tẩy trắng',N'Gói'),
    ('DV0013',N'Chỉnh nha - tái khám niềng',N'niềng răng',N'Lần'),
    ('DV0014',N'Chụp phim răng vùng',N'x quang tại chỗ',N'Phim'),
    ('DV0015',N'Chốt kim loại',N'cùi giả chốt kim loại',N'Răng'),
    ('DV0016',N'Chốt sợi',N'cùi giả chốt sợi fiber',N'Răng')
    )s(ma,ten,tuKhoa,donViTinh) ON d.maDichVu=s.ma AND d.tenDichVu=s.ten
    WHERE d.tuKhoa IS NULL;
END;
