package vn.botnhacviec.conversation.constants;

/** Câu lệnh chuẩn mà MoneyPhraseTranslator chuyển câu đời thường thành. */
public final class MoneyPhraseTranslatorCommands {

    // moneyEdits
    public static final String HUY = "hủy";
    public static final String NO_TOI = "%s nợ tôi ";
    public static final String TOI_NO = "tôi nợ %s ";
    public static final String SUA_KHOAN = "sửa khoản #%s %s";
    public static final String XOA_KHOAN = "xóa khoản #%s";
    public static final String SUA_THANH = "sửa thành %s";
    public static final String SUA_KHOAN_2 = "sửa khoản %s %s";
    public static final String SUA_THANH_2 = "sửa thành ";
    public static final String SUA_KHOAN_3 = "sửa khoản %s ";
    public static final String KHOAN_NAY_LA = "khoản này là %s";
    public static final String SUA_KHOAN_THANH = "sửa khoản %s thành %s";
    public static final String XOA_KHOAN_2 = "xóa khoản %s";

    // budgetsAndWallets
    public static final String DAT_NGAN_SACH = "đặt ngân sách %s %s";
    public static final String CHUYEN_TU_VI_SANG = "chuyển %s từ ví %s sang ví %s";
    public static final String TU_VI = "%s từ ví %s";

    // income
    public static final String THU_TIEN = "thu %s tiền %s";
    public static final String THU_HOAN_TIEN = "thu %s hoàn tiền %s";

    // items
    public static final String TONG_GOM = "tổng %s gồm %s";

    private MoneyPhraseTranslatorCommands() {
    }
}
