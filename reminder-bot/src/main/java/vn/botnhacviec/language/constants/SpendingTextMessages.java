package vn.botnhacviec.language.constants;

/** Câu trả lời của SpendingText. Chỗ %s được điền bằng formatted(). */
public final class SpendingTextMessages {

    // normalizeMoney
    public static final String HOM_QUA = "hôm qua ";

    // money
    public static final String AMOUNT_IN_DONG = "%,d đ";

    // day
    public static final String NHIEU_NGAY = "Nhiều ngày";

    // reportRange
    public static final String THIEU_MOC_THOI_GIAN = "Thiếu mốc thời gian";
    public static final String QUA_NHIEU_NGAY = "Quá nhiều ngày";
    public static final String NGAY_BAT_DAU_PHAI_TRUOC = "Ngày bắt đầu phải trước hoặc trùng ngày kết thúc. Bạn kiểm tra lại hai mốc nhé.";

    // parse
    public static final String BAN_TACH_TUNG_SO_TIEN = "Bạn tách từng số tiền bằng cách xuống dòng hoặc nối bằng “và” nhé.";
    public static final String KIEM_TRA_LAI_SO_TIEN = "Kiểm tra lại số tiền và mô tả tối đa 250 ký tự nhé.";
    public static final String NGAY_CHI_TUONG_LAI_MINH = "Ngày chi ở tương lai. Mình chưa ghi khoản này.";

    // parseAmount
    public static final String BAN_GHI_RO_SO_TIEN = "Bạn ghi rõ số tiền bằng đồng nhé.";
    public static final String GHI_SO_DONG_NGUYEN_VI = "Ghi số đồng nguyên, ví dụ 25.000đ hoặc 25k.";
    public static final String SO_TIEN_QUA_LON_BAN = "Số tiền quá lớn. Bạn kiểm tra lại nhé.";

    private SpendingTextMessages() {
    }
}
