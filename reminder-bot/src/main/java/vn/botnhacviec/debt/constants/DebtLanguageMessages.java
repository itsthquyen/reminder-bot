package vn.botnhacviec.debt.constants;

/** Câu trả lời của DebtLanguage. Chỗ %s được điền bằng formatted(). */
public final class DebtLanguageMessages {

    // canonical
    public static final String DA_TRA = "đã trả ";
    public static final String TRA = "trả ";
    public static final String VAY_THEM = "vay thêm %s %s";
    public static final String CHO_VAY_THEM = "cho %s vay thêm %s";
    public static final String TRA_TOI = "%s trả tôi %s";
    public static final String TOI_NO = "tôi nợ %s %s";
    public static final String NO_TOI = "%s nợ tôi %s";
    public static final String TOI_NO_BAO_NHIEU = "tôi nợ %s bao nhiêu";
    public static final String NO_TOI_BAO_NHIEU = "%s nợ tôi bao nhiêu";
    public static final String HET_NO = "%shết nợ %s";
    public static final String TRA_TOI_HET = "%s trả tôi hết";

    // queryAlias
    public static final String TOI_NO_AI = "tôi nợ ai";
    public static final String AI_NO_TOI = "ai nợ tôi";
    public static final String CONG_NO = "công nợ";

    private DebtLanguageMessages() {
    }
}
