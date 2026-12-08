package util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Danh mục địa chỉ hai cấp đóng gói cùng ứng dụng, dùng được khi mất mạng. */
public final class DanhMucDiaChi {
    /** Đơn vị hành chính dùng trong danh mục địa chỉ. */
    public static final class DonVi {
        /** Mã định danh của mục. */
        private final String ma;
        /** Tên đơn vị hành chính. */
        private final String ten;
        /** Mã tỉnh của xã, rỗng đối với đơn vị cấp tỉnh. */
        private final String maTinh;

        /**
         * Gắn đơn vị hành chính với mã tỉnh tương ứng.
         * @param ma mã định danh cần xử lý
         * @param ten tên hiển thị
         * @param maTinh mã tỉnh hoặc thành phố
         */
        private DonVi(String ma, String ten, String maTinh) {
            this.ma = ma;
            this.ten = ten;
            this.maTinh = maTinh;
        }

        /** @return mã */
        public String getMa() { return ma; }
        /** @return tên */
        public String getTen() { return ten; }
        /** @return mã tỉnh của xã, rỗng đối với đơn vị cấp tỉnh */
        public String getMaTinh() { return maTinh; }
        /**
         * Tạo chuỗi hiển thị cho đơn vị.
         * @return chuỗi biểu diễn dùng để hiển thị
         */
        @Override public String toString() { return ten; }
    }

    /** Các tỉnh và xã đọc từ danh mục địa chỉ. */
    private final List<DonVi> danhSach;

    /** Nạp danh mục tỉnh và xã từ tài nguyên đi kèm ứng dụng. */
    public DanhMucDiaChi() {
        List<DonVi> ds = new ArrayList<>();
        var nguon = DanhMucDiaChi.class.getResourceAsStream("/util/dia-chi.tsv");
        if (nguon == null) throw new IllegalStateException(MaThongBao.LT01);
        try (var doc = new BufferedReader(new InputStreamReader(nguon, StandardCharsets.UTF_8))) {
            String dong;
            while ((dong = doc.readLine()) != null) {
                if (dong.startsWith("#") || dong.isBlank()) continue;
                String[] cot = dong.split("\t", -1);
                if (cot.length != 3) throw new IOException("Sai định dạng danh mục địa chỉ");
                ds.add(new DonVi(cot[0], cot[1], cot[2]));
            }
        } catch (IOException ex) {
            throw new IllegalStateException(MaThongBao.LT01, ex);
        }
        danhSach = List.copyOf(ds);
    }

    /**
     * Tìm tỉnh hoặc thành phố phù hợp với từ khóa.
     * @param tuKhoa chuỗi tìm theo tiêu chí đã chọn
     * @return danh sách đơn vị hành chính
     */
    public List<DonVi> timTinh(String tuKhoa) { return tim("", tuKhoa); }

    /**
     * Tìm phường, xã thuộc tỉnh đã chọn theo từ khóa.
     * @param maTinh mã tỉnh hoặc thành phố
     * @param tuKhoa chuỗi tìm theo tiêu chí đã chọn
     * @return danh sách đơn vị hành chính
     */
    public List<DonVi> timXa(String maTinh, String tuKhoa) {
        return maTinh == null || maTinh.isBlank() ? List.of() : tim(maTinh, tuKhoa);
    }

    /**
     * Tìm danh mục địa chỉ.
     * @param maTinh mã tỉnh hoặc thành phố
     * @param tuKhoa chuỗi tìm theo tiêu chí đã chọn
     * @return danh sách đơn vị hành chính
     */
    private List<DonVi> tim(String maTinh, String tuKhoa) {
        String tu = GoiTuKhoa.chuanHoa(tuKhoa);
        return danhSach.stream().filter(dv -> dv.getMaTinh().equals(maTinh))
                .filter(dv -> dv.getMa().contains(tu) || GoiTuKhoa.chuanHoa(dv.getTen()).contains(tu))
                .toList();
    }
}
