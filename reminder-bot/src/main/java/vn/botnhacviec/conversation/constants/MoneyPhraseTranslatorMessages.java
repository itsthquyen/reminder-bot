package vn.botnhacviec.conversation.constants;

/** Câu trả lời của MoneyPhraseTranslator. Chỗ %s được điền bằng formatted(). */
public final class MoneyPhraseTranslatorMessages {

    // moneyEdits
    public static final String NGAY_CHI_KHONG_HOP_LE = "Ngày chi không hợp lệ hoặc ở tương lai. Chưa sửa.";
    public static final String DA_CHUYEN_KHOAN_SANG_NGAY = "Đã chuyển %s khoản sang ngày %s: %s.";
    public static final String BAN_VUA_LUU_KHOAN_CUNG = 
            "Bạn vừa lưu %s khoản cùng lúc: %s.\n• Chuyển hết: nhắn “cả %s khoản là %s”\n• Chuyển một khoản: nhắn “%s là %s”\nChưa sửa gì.";
    public static final String HOM_QUA = "hôm qua";

    // bought
    public static final String BAN_MUA_VOI_GIA_PHAI = "Bạn mua %s với giá %s phải không? Nhắn “đúng” để ghi, hoặc gửi số tiền khác. Chưa ghi.";

    // money
    public static final String TU = "tư";
    public static final String NAM = "năm";
    public static final String SAU = "sáu";
    public static final String BAY = "bảy";
    public static final String NOP = " nộp";
    public static final String NGAY_THANG_NAY_CHUA_TOI = 
            "Ngày %s tháng này chưa tới nên mình chưa ghi. Nếu đã trả tháng trước, gửi lại kèm tháng, ví dụ “%s/%s …”. Muốn được nhắc, nhắn “nhắc tôi ngày %s …”.";
    public static final String CUOI_TUAN = "cuối tuần";
    public static final String KHOAN_NAY_LA_NGAY_NAO = "Khoản này là ngày nào? Bấm chọn hoặc gửi ngày, ví dụ “12/12”. Chưa ghi.";
    public static final String LA_BAO_NHIEU_TIEN_TU = 
            "“%s” là bao nhiêu tiền? Từ này mỗi nơi hiểu một khác nên mình chưa ghi. Bạn gửi lại cả câu với số tiền, ví dụ “%s 100k”.";
    public static final String MINH_CHUA_RO_LA_AI = 
            "Mình chưa rõ “%s” là ai nên chưa ghi. Bạn nói tên giúp mình, ví dụ “Nam trả 200k” hoặc “Nam mượn 200k”.";
    public static final String BAN_MUON_NOI_DONG_HAY = "Bạn muốn nói %s đồng hay %s nghìn? Gửi lại cả câu với số tiền đầy đủ, ví dụ “%sk”. Chưa ghi.";
    public static final String CON_SO_NAY_CO_VE = "Con số này có vẻ không phải tiền nên mình chưa ghi gì.";
    public static final String MINH_HIEU_DAY_LA_CAU = "Mình hiểu đây là câu hỏi nên chưa ghi. Muốn ghi khoản này, bạn nhắn ví dụ “ăn trưa 70k”.";
    public static final String CAU_NAY_CO_VE_KHONG = 
            "Câu này có vẻ không phải khoản tiền bạn vừa thu hay chi nên mình chưa ghi. Nếu đúng là của bạn, nhắn “chi …” hoặc “thu …” kèm số tiền nhé.";
    public static final String KHOAN_NAY_LA_NGAY_NAO_2 = 
            "Khoản này là ngày nào? Bạn gửi lại kèm ngày để ghi đúng, ví dụ “15/%s nộp thuế 500k”. Chưa ghi.";
    public static final String SUA = "sửa ";

    // budgetsAndWallets
    public static final String TAT_CA = "tất cả";

    private MoneyPhraseTranslatorMessages() {
    }
}
