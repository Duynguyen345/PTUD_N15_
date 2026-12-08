package gui;

import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;

/** Chia hóa đơn thành các danh sách chờ thu, còn nợ và đã thanh toán. */
public final class ThanhToanView extends TabPane {
    /** Khởi tạo thanh toán và gắn các điều khiển. */
    public ThanhToanView() {
        getStyleClass().add("reception-screen");
        for(int mode=0;mode<3;mode++) {
            boolean no=mode==1,history=mode==2;
            Tab tab=new Tab(history?"Đã thanh toán":no?"Còn nợ":"Chờ thu cuối lượt");
            tab.setClosable(false);
            tab.setOnSelectionChanged(e->{
                if(tab.isSelected()) {
                    if(tab.getContent()==null) tab.setContent(new SoThuView(no,history));
                    else BangNghiepVu.run(((SoThuView)tab.getContent())::load);
                }
            });
            getTabs().add(tab);
            if(mode==0 && tab.getContent()==null) tab.setContent(new SoThuView(false));
        }
        var refresh=new javafx.animation.Timeline(new javafx.animation.KeyFrame(javafx.util.Duration.seconds(20),e->{
            var tab=getSelectionModel().getSelectedItem();
            if(tab!=null && tab.getContent() instanceof SoThuView v &&
                    javafx.stage.Window.getWindows().stream().noneMatch(w->w instanceof javafx.stage.Stage st && st.getModality()!=javafx.stage.Modality.NONE && st.isShowing()))
                BangNghiepVu.run(v::load);
        }));
        refresh.setCycleCount(javafx.animation.Animation.INDEFINITE);
        sceneProperty().addListener((o,old,scene)->{if(scene==null) refresh.stop();else refresh.play();});
    }
}
