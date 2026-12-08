package entity;

/**
 * Mặt hàng trong kho cùng đơn vị tính, lượng tồn và ngưỡng cần bổ sung.
 * @param ma mã định danh cần xử lý
 * @param ten tên hiển thị
 * @param donVi đơn vị
 * @param ton tồn
 * @param toiThieu tối thiểu
 */
public record HangHoa(String ma, String ten, String donVi, int ton, int toiThieu) {
    /**
     * So sánh lượng tồn hiện tại với mức tối thiểu cần duy trì.
     * @return true nếu số lượng tồn nhỏ hơn hoặc bằng mức tối thiểu
     */
    public boolean canBoSung() {
        return ton <= toiThieu;
    }
}
