package vn.botnhacviec.conversation.constants;

/** Câu trả lời của DebtPhraseTranslator. Chỗ %s được điền bằng formatted(). */
public final class DebtPhraseTranslatorMessages {

    // debts
    public static final String BAN_CHI_CON_NO_SO = "Bạn chỉ còn nợ %s %s, số này vượt %s. Chưa ghi. Muốn trả hết, nhắn “đã trả hết nợ %s”.";
    public static final String BAN_TACH_TUNG_LAN_TRA = "Bạn tách từng lần trả giúp mình, mỗi người một câu, ví dụ “đã trả Huy 200k”. Chưa ghi.";

    // lend
    public static final String MUON_TOI = "%s mượn tôi %s";
    public static final String CHO_VAY_THEM = "cho %s vay thêm %s";

    // debtWithoutAmount
    public static final String CON_NO_BAN_BOT_CHUA = 
            "%s còn nợ bạn %s. Bot chưa có thao tác xóa nợ riêng. Để đóng khoản này, nhắn “%s trả tôi %sđ”. Chưa đổi gì.";

    // splits
    public static final String PHAN_CUA_MINH = "phần của mình";
    public static final String KHOAN_NAY_GOM_PHAN_CUA = 
            "Khoản này gồm phần của bạn %s và phần trả giúp %s %s. Bạn gửi hai câu giúp mình: “chi %sk %s” và “ứng hộ %s %s”. Chưa ghi.";
    public static final String TIEN_CHUNG = "tiền chung";
    public static final String MOI_NGUOI_DE_GHI_CHO = 
            "Mỗi người %s. Để ghi, cho mình biết tên những người còn lại, ví dụ “mình trả %s %s chia đều với Nam, Lan”. Chưa ghi.";
    public static final String BAN_CHIA_NGUOI_NHUNG_MINH = 
            "Bạn chia %s người nhưng mình thấy %s tên ngoài bạn. Bạn ghi lại danh sách giúp mình. Chưa ghi.";

    private DebtPhraseTranslatorMessages() {
    }
}
