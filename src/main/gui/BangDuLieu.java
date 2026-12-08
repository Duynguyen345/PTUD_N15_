package gui;

import java.awt.BorderLayout;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableRowSorter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Bảng Swing ánh xạ dòng đang hiển thị về đối tượng sau khi lọc hoặc sắp xếp.
 * @param <T> kiểu dữ liệu của một dòng trong bảng
 */
public final class BangDuLieu<T> extends JPanel {
    /** Các dòng dữ liệu hiện có của bảng. */
    private List<T> cacDong = List.of();
    /** Bảng Swing hiển thị kết quả lọc và sắp xếp. */
    private final JTable bang;
    /** Mô hình cung cấp dữ liệu từng ô cho bảng Swing. */
    private final AbstractTableModel moHinhBang;
    /** Bộ sắp xếp. */
    private final TableRowSorter<AbstractTableModel> boSapXep;

    /**
     * Khởi tạo bảng dữ liệu và gắn các điều khiển.
     * @param cacCot các cột
     * @param cacGiaTri các giá trị
     */
    public BangDuLieu(String[] cacCot, Function<T, Object[]> cacGiaTri) {
        super(new BorderLayout(0, 8));
        moHinhBang = new AbstractTableModel() {
            /** @return số dòng trong bảng */
            @Override
            public int getRowCount() {
                return cacDong.size();
            }

            /** @return số cột trong bảng */
            @Override
            public int getColumnCount() {
                return cacCot.length;
            }

            /**
             * @param chiSo chỉ số cột
             * @return tên cột
             */
            @Override
            public String getColumnName(int chiSo) {
                return cacCot[chiSo];
            }

            /**
             * @param dong dòng
             * @param cot chỉ số cột
             * @return giá trị ô theo chỉ số dòng và cột
             */
            @Override
            public Object getValueAt(int dong, int cot) {
                return cacGiaTri.apply(cacDong.get(dong))[cot];
            }

            /**
             * @param cot chỉ số cột
             * @return kiểu dữ liệu của cột
             */
            @Override
            public Class<?> getColumnClass(int cot) {
                for (T dong : cacDong) {
                    Object giaTri = cacGiaTri.apply(dong)[cot];
                    if (giaTri != null)
                        return giaTri.getClass();
                }
                return Object.class;
            }

            /**
             * Giữ bảng ở chế độ chỉ đọc.
             * @param dong dòng
             * @param cot chỉ số cột
             * @return false vì bảng chỉ dùng để xem
             */
            @Override
            public boolean isCellEditable(int dong, int cot) {
                return false;
            }
        };
        bang = new JTable(moHinhBang);
        bang.setRowHeight(32);
        bang.setFillsViewportHeight(true);
        bang.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        bang.getTableHeader().setReorderingAllowed(false);
        boSapXep = new TableRowSorter<>(moHinhBang);
        bang.setRowSorter(boSapXep);
        add(new JScrollPane(bang), BorderLayout.CENTER);
    }

    /**
     * Thay tập dòng của bảng và bỏ lựa chọn cũ.
     * @param cacGiaTri các giá trị
     */
    public void capNhatDuLieu(List<T> cacGiaTri) {
        cacDong = List.copyOf(cacGiaTri);
        moHinhBang.fireTableDataChanged();
        bang.clearSelection();
    }

    /**
     * Lấy dòng đang chọn.
     * @return đối tượng ứng với dòng đang chọn
     */
    public T layDongDangChon() {
        int chiSo = bang.getSelectedRow();
        if (chiSo < 0)
            throw new IllegalArgumentException("Chọn một dòng trong bảng trước.");
        return cacDong.get(bang.convertRowIndexToModel(chiSo));
    }

    /**
     * Gắn thao tác xử lý khi người dùng chọn dòng.
     * @param xuLyLuaChon xử lý lựa chọn
     */
    public void khiChonDong(Consumer<T> xuLyLuaChon) {
        bang.getSelectionModel().addListSelectionListener(suKien -> {
            if (!suKien.getValueIsAdjusting() && bang.getSelectedRow() >= 0)
                xuLyLuaChon.accept(layDongDangChon());
        });
    }

    /** Xóa lựa chọn hiện tại trong bảng. */
    public void boChonDong() {
        bang.clearSelection();
    }

    /** @return số dòng hiển thị */
    public int soDongHienThi() {
        return bang.getRowCount();
    }

    /**
     * Liên kết ô nhập từ khóa với bộ lọc các dòng của bảng.
     * @param oTimKiem ô nhập từ khóa
     */
    public void ganTimKiem(JTextField oTimKiem) {
        ganTimKiem(oTimKiem, null);
    }

    /**
     * Liên kết ô nhập từ khóa với bộ lọc các dòng của bảng.
     * @param oTimKiem ô nhập từ khóa
     * @param cacTruongTimKiem các trường tìm kiếm
     */
    public void ganTimKiem(JTextField oTimKiem, Function<T, String[]> cacTruongTimKiem) {
        oTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            /** Lọc các dòng hiển thị theo từ khóa người dùng nhập. */
            private void locDuLieu() {
                // Thay điều kiện tìm kiếm thì không giữ kết quả cũ trên màn hình.
                capNhatDuLieu(List.of());
                String vanBan = oTimKiem.getText().trim();
                if (vanBan.isEmpty()) {
                    boSapXep.setRowFilter(RowFilter.regexFilter("(?!)"));
                } else if (cacTruongTimKiem == null) {
                    boSapXep.setRowFilter(
                            RowFilter.regexFilter("(?iu)" + java.util.regex.Pattern.quote(vanBan)));
                } else {
                    var mau = java.util.regex.Pattern.compile(java.util.regex.Pattern.quote(vanBan),
                            java.util.regex.Pattern.CASE_INSENSITIVE | java.util.regex.Pattern.UNICODE_CASE);
                    boSapXep.setRowFilter(new RowFilter<AbstractTableModel, Integer>() {
                        /**
                         * Xác định dòng có phù hợp với bộ lọc hiện tại.
                         * @param muc giá trị hoặc mức cần xét
                         * @return true nếu dòng phù hợp với bộ lọc hiện tại
                         */
                        @Override
                        public boolean include(Entry<? extends AbstractTableModel, ? extends Integer> muc) {
                            T dong = cacDong.get(muc.getIdentifier());
                            for (String giaTri : cacTruongTimKiem.apply(dong)) {
                                if (giaTri != null && mau.matcher(giaTri).find())
                                    return true;
                            }
                            return false;
                        }
                    });
                }
            }

            /**
             * Cập nhật trạng thái sau khi thêm ký tự vào ô nhập.
             * @param e sự kiện thay đổi văn bản
             */
            @Override
            public void insertUpdate(DocumentEvent e) {
                locDuLieu();
            }

            /**
             * Cập nhật trạng thái sau khi xóa ký tự khỏi ô nhập.
             * @param e sự kiện thay đổi văn bản
             */
            @Override
            public void removeUpdate(DocumentEvent e) {
                locDuLieu();
            }

            /**
             * Xử lý thay đổi thuộc tính của văn bản trong ô nhập.
             * @param e sự kiện thay đổi văn bản
             */
            @Override
            public void changedUpdate(DocumentEvent e) {
                locDuLieu();
            }
        });
        boSapXep.setRowFilter(RowFilter.regexFilter("(?!)"));
    }
}
