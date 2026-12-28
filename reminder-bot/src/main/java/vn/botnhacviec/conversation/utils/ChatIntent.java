package vn.botnhacviec.conversation.utils;

import vn.botnhacviec.conversation.constants.ChatIntentPatterns;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.NoteLanguage;
import vn.botnhacviec.language.utils.PlainTalkDetector;
import vn.botnhacviec.language.utils.TextNormalizer;

/** Phân loại chat riêng. Chỉ lưu tự động nếu có dấu hiệu khai báo cụ thể. */
public enum ChatIntent {
    SAVE, ASK, NOTES, SCHEDULE, TRY_TIME, REMIND, IGNORE;

    /** "X là Y" chỉ là điều cần lưu khi đúng chữ "là", không phải "lá", "la", và không phải câu hỏi hay câu chỉ trỏ. */
    private static boolean states(String text, String f) {
        String low = TextNormalizer.lower(TextNormalizer.nfc(text));
        boolean accented = !low.equals(TextNormalizer.fold(low));
        if (accented && !ChatIntentPatterns.LA.matcher(low).matches()) return false;
        if (PlainTalkDetector.isStory(text)) return false;
        // Có từ để hỏi thì là câu hỏi, dù không có dấu "?"
        if (accented && ChatIntentPatterns.NAO_GI_BAO_LAU.matcher(low).matches()) return false;
        return !ChatIntentPatterns.AI_DAU_CAI_GI.matcher(f).matches();
    }

    public static ChatIntent detect(String text) {
        String f = ChatLanguage.terms(text);
        if (ChatIntentPatterns.DUNG_KHOI_KHONG_KO.matcher(f).matches()) return IGNORE;
        if (ChatIntentPatterns.XEM_LIET_KE_DS.matcher(f).matches()) return NOTES;
        if (NoteLanguage.recall(text)) return ASK;
        if (ChatIntentPatterns.XEM_DS_DANH_SACH.matcher(f).matches()) return SCHEDULE;
        if (f.startsWith(ConversationWords.NHAC_LAI_) && (ChatIntentPatterns.FIELD_START.matcher(f.substring("nhac lai ".length())).find() || f.startsWith(ConversationWords.NHAC_LAI_CHO_))
                && !ChatIntentPatterns.MAI_HOM_NAY_NGAY.matcher(f).matches()) return ASK;
        if (ChatIntentPatterns.DUNG_KHOI_KHONG_KO_2.matcher(f).matches()) return IGNORE;
        if (ChatIntentPatterns.REQUEST.matcher(text).find()
                && !ChatIntentPatterns.LOI_NHAC_LICH_DUOC.matcher(f).matches()
                && !ChatIntentPatterns.NHAC_TOI_MINH_LUC.matcher(f).matches()) return REMIND;
        if (ChatIntentPatterns.NHO_MAI_HOM_NAY.matcher(f).matches()) return TRY_TIME;
        if (ChatIntentPatterns.LICH_XEM_MAI_NGAY.matcher(f).matches()) return ASK;
        boolean field = ChatIntentPatterns.FIELD_START.matcher(f).find();
        boolean assignment = ChatIntentPatterns.ASSIGN.matcher(f).find();
        if (ChatIntentPatterns.PASS_WIFI_LA.matcher(f).matches()
                && !ChatIntentPatterns.QUESTION.matcher(f.substring(0, f.length() - 1)).find()) return SAVE;
        if (text.endsWith("?") || ChatIntentPatterns.QUESTION.matcher(f).find()) return ASK;
        if(ChatIntentPatterns.DE_CHO_NAO_CAT.matcher(f).matches()) return ASK;
        if(ChatIntentPatterns.MINH_TOI_TUI_EM.matcher(f).matches()
                && !ChatIntentPatterns.SE_SAP_MAI_NGAY.matcher(f).matches()) return SAVE;
        if (field && !assignment && ChatIntentPatterns.NHAC_LUC.matcher(f).matches()) return TRY_TIME;
        if (field && (assignment || ChatIntentPatterns.HTTPS.matcher(f).matches()
                || ChatIntentPatterns.DIACHI_SINHNHAT_NGAY_SINH.matcher(f).matches())) return SAVE;
        boolean story = PlainTalkDetector.isStory(text) && !ChatIntentPatterns.MINH_TOI_TUI_EM_2.matcher(f).matches();
        if (!story && ChatIntentPatterns.MINH_TOI_TUI_EM_3.matcher(f).matches()
                || ChatIntentPatterns.TEN_NHA_CONG_TY.matcher(f).matches()
                || ChatIntentPatterns.DETECT_PATTERN_1_40_CO_SDT.matcher(f).matches()) return SAVE;
        if (!story && ChatIntentPatterns.PLACE.matcher(f).find() && !ChatIntentPatterns.MAI_HOM_NAY_NGAY_2.matcher(f).matches()) return SAVE;
        if (ChatIntentPatterns.DETECT_PATTERN_1_32_CUA_MINH.matcher(f).matches()
                || ChatIntentPatterns.MINH_TOI_TUI_EM_4.matcher(f).matches()) return SAVE;
        if (field) return ASK;
        if (ChatIntentPatterns.DETECT_PATTERN_1_48_LA.matcher(f).matches() && states(text, f)
                && !ChatIntentPatterns.MAI_HOM_NAY_NGAY_3.matcher(f).matches()) return SAVE;
        return TRY_TIME;
    }
}
