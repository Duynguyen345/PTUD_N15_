package gui;

import java.awt.*;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.*;
import dao.NgoaiLeTruyCapDuLieu;

/** Chạy truy cập dữ liệu ở luồng nền và cập nhật điều khiển trên luồng giao diện Swing. */
public final class BoXuLyTacVuGiaoDien {
    /** Cờ ngăn gửi thêm yêu cầu trong lúc tác vụ nền còn chạy. */
    private boolean dangThucHien;

    /**
     * Kiểm tra tác vụ giao diện còn đang chạy.
     * @return true nếu tác vụ giao diện còn đang chạy
     */
    public boolean dangXuLy() {
        return dangThucHien;
    }

    /**
     * Khóa các điều khiển trong lúc chạy tác vụ nền rồi chuyển kết quả về luồng giao diện.
     * @param <T> kiểu kết quả chuyển từ tác vụ nền về giao diện
     * @param nguon thành phần giao diện khởi chạy tác vụ
     * @param tacVu công việc cần thực hiện
     * @param khiThanhCong hàm nhận kết quả trên luồng giao diện
     */
    public <T> void thucHien(Component nguon, Callable<T> tacVu, Consumer<T> khiThanhCong) {
        if (dangThucHien)
            return;
        dangThucHien = true;
        if (nguon instanceof ManHinhCoSo khung)
            khung.trangThai.setText("Đang xử lý...");
        Window cuaSo = SwingUtilities.getWindowAncestor(nguon);
        Component goc = cuaSo instanceof JFrame khungCuaSo ? khungCuaSo.getContentPane() : nguon;
        // Lưu trạng thái từng điều khiển để khôi phục đúng sau khi tác vụ nền kết thúc.
        Map<Component, Boolean> cacTrangThai = new IdentityHashMap<>();
        voHieuHoa(goc, cacTrangThai);
        goc.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<T, Void>() {
            /**
             * Thực hiện tác vụ nền bên ngoài luồng giao diện Swing.
             * @return kết quả do tác vụ cung cấp
             */
            @Override
            protected T doInBackground() throws Exception {
                return tacVu.call();
            }

            /** Tiếp nhận kết quả tác vụ nền trên luồng giao diện. */
            @Override
            protected void done() {
                cacTrangThai.forEach(Component::setEnabled);
                goc.setCursor(Cursor.getDefaultCursor());
                dangThucHien = false;
                try {
                    khiThanhCong.accept(get());
                } catch (InterruptedException loi) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException loi) {
                    hienThiLoi(nguon, loi.getCause());
                } catch (RuntimeException loi) {
                    hienThiLoi(nguon, loi);
                }
            }
        }.execute();
    }

    /**
     * Ghi nhớ trạng thái rồi khóa các thành phần trong lúc tác vụ chạy.
     * @param thanhPhan thành phần giao diện
     * @param cacTrangThai các trạng thái
     */
    private void voHieuHoa(Component thanhPhan, Map<Component, Boolean> cacTrangThai) {
        cacTrangThai.put(thanhPhan, thanhPhan.isEnabled());
        thanhPhan.setEnabled(false);
        if (thanhPhan instanceof Container vungChua)
            for (Component thanhPhanCon : vungChua.getComponents())
                voHieuHoa(thanhPhanCon, cacTrangThai);
    }

    /**
     * Hiển thị lỗi.
     * @param chuSoHuu cửa sổ hoặc thành phần mở hộp thoại
     * @param hienThiLoi hiển thị lỗi
     */
    public void hienThiLoi(Component chuSoHuu, Throwable hienThiLoi) {
        if (chuSoHuu instanceof ManHinhCoSo khung)
            khung.trangThai.setText("Thao tác chưa hoàn tất. Kiểm tra thông báo lỗi và thử lại.");
        String thongBao = hienThiLoi instanceof IllegalArgumentException
                || hienThiLoi instanceof SecurityException || hienThiLoi instanceof NgoaiLeTruyCapDuLieu
                        ? hienThiLoi.getMessage()
                        : "Không thực hiện được thao tác. Kiểm tra cấu hình hoặc quyền ghi file.";
        JOptionPane.showMessageDialog(chuSoHuu, thongBao, "Không thể thực hiện", JOptionPane.ERROR_MESSAGE);
    }
}
