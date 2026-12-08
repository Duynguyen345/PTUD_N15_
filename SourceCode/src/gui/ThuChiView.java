package gui;

import bus.DieuHanh_BUS;
import dao.Sql;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import main.App;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

/** Hiển thị thu chi và ghi nhận nhập hàng hoặc chi phí của phòng khám. */
final class ThuChiView extends BangNghiepVu {
    /** Ô chọn ngày từ và ô chọn ngày đến. */
    private final DatePicker tu=new DatePicker(LocalDate.now().withDayOfMonth(1)),den=new DatePicker(LocalDate.now());
    /** Hộp chọn loại. */
    private final ComboBox<String> loai=choice("Thu chi","Chứng từ chi","Theo ngày","Theo tháng","Theo nha sĩ","Theo dịch vụ","Dịch vụ phổ biến","Bệnh nhân và lượt khám");
    /** Biểu đồ. */
    private final BarChart<String,Number> chart=new BarChart<>(new CategoryAxis(),new NumberAxis());
    /** Khởi tạo thu chi và gắn các điều khiển. */
    ThuChiView() {
        super("Thu chi và thống kê");
        getStyleClass().add("reception-screen");
        BacSiDialog.dinhDangNgay(tu);BacSiDialog.dinhDangNgay(den);
        LeTanUI.table(table,"Chưa có dữ liệu trong khoảng thời gian đang chọn.");
        actions.getChildren().addAll(new Label("Từ"),tu,new Label("đến"),den,loai);
        action("Hôm nay",()->{tu.setValue(LocalDate.now());den.setValue(LocalDate.now());load();});
        action("Tháng này",()->{var n=LocalDate.now();tu.setValue(n.withDayOfMonth(1));den.setValue(n.withDayOfMonth(n.lengthOfMonth()));load();});
        var xemBtn = button("Xem", this::load); xemBtn.getStyleClass().add("btn-primary");
        actions.getChildren().add(xemBtn);
        action("Lập phiếu chi",this::chi);action("Nhập hàng",this::nhap);
        action("Xem tồn kho",()->App.moManHinh("GD_QLHangHoa",null));
        loai.setOnAction(e->run(this::load));
        chart.setAnimated(false);chart.setPrefHeight(245);getChildren().add(chart);load();
    }
    /** Nạp các khoản thu chi để cập nhật bảng và biểu đồ. */
    private void load() {
        Sql.Grid g=DieuHanh_BUS.baoCao(App.session,loai.getValue(),date(tu),date(den));show(g);
        Set<String> cotTien=Set.of("Thực thu","Tổng chi","Số dư","Số tiền");
        for(int i=0;i<g.columns().size();i++){
            if(cotTien.contains(g.columns().get(i))){
                @SuppressWarnings("unchecked") var col=(TableColumn<List<String>,String>)table.getColumns().get(i);
                LeTanUI.money(col,false);
            }
        }
        boolean ve=!Set.of("Thu chi","Chứng từ chi").contains(loai.getValue());
        chart.setVisible(ve);chart.setManaged(ve);chart.getData().clear();
        if(ve) for(int i=1;i<g.columns().size();i++){
            XYChart.Series<String,Number> series=new XYChart.Series<>();series.setName(g.columns().get(i));
            for(var row:g.rows()) series.getData().add(new XYChart.Data<>(row.get(0),new BigDecimal(row.get(i))));
            chart.getData().add(series);
        }
    }
    /** Mở biểu mẫu nhập khoản chi của phòng khám. */
    private void chi() {
        var ngay=new DatePicker(LocalDate.now());var nd=field("Nội dung");var tien=field("Số tiền");
        form("Phiếu chi",()->{DieuHanh_BUS.chi(App.session,date(ngay),nd.getText(),new BigDecimal(tien.getText().trim()));load();},
             "Ngày chi",ngay,"Nội dung",nd,"Số tiền",tien);
    }
    /** Mở biểu mẫu nhập hàng từ nhà cung cấp. */
    private void nhap() {
        var kho=DieuHanh_BUS.hang(App.session);var hang=choices(kho);var nhom=choice("Thuốc","Dụng cụ");
        var ngay=new DatePicker(LocalDate.now());var ncc=field("Nhà cung cấp");var sl=new TextField("1");var gia=field("Giá nhập");
        List<DieuHanh_BUS.DongNhap> ds=new ArrayList<>();var list=new ListView<String>();list.setPrefHeight(120);
        Button them=button("Thêm dòng",()->{
            var line=new DieuHanh_BUS.DongNhap(ma(hang),nhom.getValue(),Integer.parseInt(sl.getText()),new BigDecimal(gia.getText()));
            if(line.sl()<=0 || line.gia().signum()<0 || ds.stream().anyMatch(d->d.hang().equals(line.hang())))
                throw new IllegalArgumentException("Kiểm tra số lượng, đơn giá và mặt hàng trùng.");
            ds.add(line);list.getItems().add(hang.getValue()+" · "+line.sl()+" × "+line.gia());
        });
        Button xoa=button("Bỏ dòng",()->{int i=list.getSelectionModel().getSelectedIndex();if(i>=0){ds.remove(i);list.getItems().remove(i);}});
        form("Phiếu nhập hàng",()->{DieuHanh_BUS.nhap(App.session,date(ngay),ncc.getText(),ds);load();},
           "Ngày nhập",ngay,"Nhà cung cấp",ncc,"Hàng hóa",hang,"Loại",nhom,"Số lượng",sl,"Đơn giá",gia,
           "",new HBox(8,them,xoa),"Chi tiết phiếu",list);
    }
}
