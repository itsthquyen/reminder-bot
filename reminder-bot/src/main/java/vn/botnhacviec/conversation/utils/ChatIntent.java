package vn.botnhacviec.conversation.utils;

import vn.botnhacviec.common.dto.Decision;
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
        return Decision.firstOf(new IntentTurn(text), null,
                ChatIntent::commands, ChatIntent::timeOrAsk, ChatIntent::questions, ChatIntent::facts, ChatIntent::lastGuess);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class IntentTurn {
        private final String text;
        private String f;
        private boolean field;
        private boolean assignment;

        private IntentTurn(String text) {
            this.text = text;
        }
    }

    /** Câu phủ định, xem danh sách, xem lịch. */
    private static Decision<ChatIntent> commands(IntentTurn turn) {
        turn.f = ChatLanguage.terms(turn.text);
        if (ChatIntentPatterns.DUNG_KHOI_KHONG_KO.matcher(turn.f).matches()) return Decision.of(IGNORE);
        if (ChatIntentPatterns.XEM_LIET_KE_DS.matcher(turn.f).matches()) return Decision.of(NOTES);
        if (NoteLanguage.recall(turn.text)) return Decision.of(ASK);
        if (ChatIntentPatterns.XEM_DS_DANH_SACH.matcher(turn.f).matches()) return Decision.of(SCHEDULE);
        if (turn.f.startsWith(ConversationWords.NHAC_LAI_)
                && (ChatIntentPatterns.FIELD_START.matcher(turn.f.substring("nhac lai ".length())).find()
                || turn.f.startsWith(ConversationWords.NHAC_LAI_CHO_))
                && !ChatIntentPatterns.MAI_HOM_NAY_NGAY.matcher(turn.f).matches()) return Decision.of(ASK);
        return Decision.next();
    }

    /** Có ngày giờ, hoặc hỏi về lịch. */
    private static Decision<ChatIntent> timeOrAsk(IntentTurn turn) {
        if (ChatIntentPatterns.DUNG_KHOI_KHONG_KO_2.matcher(turn.f).matches()) return Decision.of(IGNORE);
        if (ChatIntentPatterns.REQUEST.matcher(turn.text).find()
                && !ChatIntentPatterns.LOI_NHAC_LICH_DUOC.matcher(turn.f).matches()
                && !ChatIntentPatterns.NHAC_TOI_MINH_LUC.matcher(turn.f).matches()) return Decision.of(REMIND);
        if (ChatIntentPatterns.NHO_MAI_HOM_NAY.matcher(turn.f).matches()) return Decision.of(TRY_TIME);
        if (ChatIntentPatterns.LICH_XEM_MAI_NGAY.matcher(turn.f).matches()) return Decision.of(ASK);
        return Decision.next();
    }

    /** Hỏi lại điều đã lưu. */
    private static Decision<ChatIntent> questions(IntentTurn turn) {
        turn.field = ChatIntentPatterns.FIELD_START.matcher(turn.f).find();
        turn.assignment = ChatIntentPatterns.ASSIGN.matcher(turn.f).find();
        if (ChatIntentPatterns.PASS_WIFI_LA.matcher(turn.f).matches()
                && !ChatIntentPatterns.QUESTION.matcher(turn.f.substring(0, turn.f.length() - 1)).find()) return Decision.of(SAVE);
        if (turn.text.endsWith("?") || ChatIntentPatterns.QUESTION.matcher(turn.f).find()) return Decision.of(ASK);
        if(ChatIntentPatterns.DE_CHO_NAO_CAT.matcher(turn.f).matches()) return Decision.of(ASK);
        if(ChatIntentPatterns.MINH_TOI_TUI_EM.matcher(turn.f).matches()
                && !ChatIntentPatterns.SE_SAP_MAI_NGAY.matcher(turn.f).matches()) return Decision.of(SAVE);
        return Decision.next();
    }

    /** Thông tin cần nhớ: mật khẩu, địa chỉ, chỗ để đồ. */
    private static Decision<ChatIntent> facts(IntentTurn turn) {
        if (turn.field && !turn.assignment && ChatIntentPatterns.NHAC_LUC.matcher(turn.f).matches()) return Decision.of(TRY_TIME);
        if (turn.field && (turn.assignment || ChatIntentPatterns.HTTPS.matcher(turn.f).matches()
                || ChatIntentPatterns.DIACHI_SINHNHAT_NGAY_SINH.matcher(turn.f).matches())) return Decision.of(SAVE);
        boolean story = PlainTalkDetector.isStory(turn.text) && !ChatIntentPatterns.MINH_TOI_TUI_EM_2.matcher(turn.f).matches();
        if (!story && ChatIntentPatterns.MINH_TOI_TUI_EM_3.matcher(turn.f).matches()
                || ChatIntentPatterns.TEN_NHA_CONG_TY.matcher(turn.f).matches()
                || ChatIntentPatterns.DETECT_PATTERN_1_40_CO_SDT.matcher(turn.f).matches()) return Decision.of(SAVE);
        if (!story && ChatIntentPatterns.PLACE.matcher(turn.f).find()
                && !ChatIntentPatterns.MAI_HOM_NAY_NGAY_2.matcher(turn.f).matches()) return Decision.of(SAVE);
        return Decision.next();
    }

    /** Các dạng còn lại. */
    private static Decision<ChatIntent> lastGuess(IntentTurn turn) {
        if (ChatIntentPatterns.DETECT_PATTERN_1_32_CUA_MINH.matcher(turn.f).matches()
                || ChatIntentPatterns.MINH_TOI_TUI_EM_4.matcher(turn.f).matches()) return Decision.of(SAVE);
        if (turn.field) return Decision.of(ASK);
        if (ChatIntentPatterns.DETECT_PATTERN_1_48_LA.matcher(turn.f).matches() && states(turn.text, turn.f)
                && !ChatIntentPatterns.MAI_HOM_NAY_NGAY_3.matcher(turn.f).matches()) return Decision.of(SAVE);
        return Decision.of(TRY_TIME);
    }
}
