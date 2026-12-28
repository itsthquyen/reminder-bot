package vn.botnhacviec.conversation.constants;

/** Câu trả lời của DebtFollowUpResolver. Chỗ %s được điền bằng formatted(). */
public final class DebtFollowUpResolverMessages {

    // shared
    public static final String NO_HAN_ONG_CO_ANH = 
            "nó hắn ổng cổ ảnh chỉ họ ấy trả đưa gửi chuyển ck khoản nhận thu được trước bớt rồi đã thanh toán tiền hoàn";
    public static final String NO_HAN_ONG_CO_HO = "nó hắn ổng cổ họ ấy vay mượn thêm tiếp lấy";

    // debt
    public static final String CUNG_NUA_VAY_MUON_CA = "cũng nữa vay mượn cả thêm";
    public static final String NO_HAN_ONG_CO_HO_2 = "nó hắn ổng cổ họ ấy trả đưa gửi chuyển ck khoản nhận hết đủ xong rồi nợ đã thanh toán tiền thu được bank gòi ròi rùi";
    public static final String NO_HAN_ONG_CO_HO_3 = "nó hắn ổng cổ họ ấy nợ thiếu bao nhiêu mấy bn bnh phải trả tiền tổng nhiu";

    public static final String GUESSING = "hình như chắc phải có lẽ";

    // whose
    public static final String WHOSE_DEBT = "Bạn muốn sửa khoản nợ của ai thành %s?";
    public static final int MOST_NAMES = 6;

    private DebtFollowUpResolverMessages() {
    }
}
