package util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Danh mục địa chỉ hai cấp đóng gói cùng ứng dụng, dùng được khi mất mạng. */
public final class DanhMucDiaChi {
    public static final class DonVi {
        private final String ma;
        private final String ten;
        private final String maTinh;

        private DonVi(String ma, String ten, String maTinh) {
            this.ma = ma;
            this.ten = ten;
            this.maTinh = maTinh;
        }

        public String getMa() { return ma; }
        public String getTen() { return ten; }
        public String getMaTinh() { return maTinh; }
        @Override public String toString() { return ten; }
    }

    private final List<DonVi> danhSach;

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

    public List<DonVi> timTinh(String tuKhoa) { return tim("", tuKhoa); }

    public List<DonVi> timXa(String maTinh, String tuKhoa) {
        return maTinh == null || maTinh.isBlank() ? List.of() : tim(maTinh, tuKhoa);
    }

    private List<DonVi> tim(String maTinh, String tuKhoa) {
        String tu = GoiTuKhoa.chuanHoa(tuKhoa);
        return danhSach.stream().filter(dv -> dv.getMaTinh().equals(maTinh))
                .filter(dv -> dv.getMa().contains(tu) || GoiTuKhoa.chuanHoa(dv.getTen()).contains(tu))
                .toList();
    }
}
