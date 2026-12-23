package vn.botnhacviec.conversation.constants;

/** Câu lệnh chuẩn mà DebtPhraseTranslator chuyển câu đời thường thành. */
public final class DebtPhraseTranslatorCommands {

    // debts
    public static final String TOI_NO = "tôi nợ %s %s";
    public static final String VAY_CUA = "vay của %s %s";
    public static final String TRA_TOI = "%s trả tôi %s";

    // debtWithoutAmount
    public static final String DA_TRA_HET_NO = "đã trả hết nợ %s";
    public static final String TRA_TOI_2 = "%s trả tôi %sđ";
    public static final String DA_TRA = "đã trả %s %sđ";

    // splits
    public static final String UNG_HO = "ứng hộ %s %s";
    public static final String TOI_TRA_CHIA_DEU = "tôi trả %s %s chia đều tôi, %s";

    private DebtPhraseTranslatorCommands() {
    }
}
