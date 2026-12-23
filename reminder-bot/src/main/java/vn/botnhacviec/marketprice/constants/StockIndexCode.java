package vn.botnhacviec.marketprice.constants;

/** Các chỉ số trong bản tin, theo thứ tự hiện. Tên hằng trùng mã của VNDirect. */
public enum StockIndexCode {
    VNINDEX("VN-Index"), VN30("VN30"), HNX("HNX-Index"), UPCOM("UPCoM");

    private final String label;

    StockIndexCode(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
