package vn.botnhacviec.debt.utils;

import vn.botnhacviec.debt.constants.DebtConversationPatterns;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;

public final class DebtText {

    private DebtText() {
    }

    /** Bỏ dấu nhưng không nhầm người tên Minh với “mình”. Người gõ không dấu thì vẫn hiểu là “mình”. Độ dài không đổi. */
    public static String folded(String text) {
        boolean accented = !ChatLanguage.fold(text).equals(TextNormalizer.lower(text).strip());
        return ChatLanguage.fold(accented || text.equals(DebtConversationPatterns.NAME_LIKE_ME)
                ? DebtConversationPatterns.PERSON_MINH.matcher(text).replaceAll(DebtConversationPatterns.PERSON_MINH_MASK) : text);
    }
}
