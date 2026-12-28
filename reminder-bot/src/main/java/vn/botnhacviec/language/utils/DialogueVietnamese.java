package vn.botnhacviec.language.utils;

import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.language.constants.DialogueVietnameseMessages;
import vn.botnhacviec.language.constants.DialogueVietnamesePatterns;

/** Recognize a complete short turn. Capture values from NFC text so accents in names survive. */
public final class DialogueVietnamese {
    private DialogueVietnamese() {}

    public static boolean uncertain(String folded) {
        return DialogueVietnamesePatterns.SAFETY.matcher(folded).find() || DialogueVietnamesePatterns.MAC_DAT_RE_DU.matcher(folded).matches();
    }

    public static String expand(String text,String f,boolean question) {
        return Decision.firstOf(new DialogueText(text, f, question), null,
                DialogueVietnamese::askAgain, DialogueVietnamese::fixOrMove, DialogueVietnamese::receivedOrPaid);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class DialogueText {
        private final String text;
        private final String f;
        private final boolean question;

        private DialogueText(String text, String f, boolean question) {
            this.text = text;
            this.f = f;
            this.question = question;
        }
    }

    /** Giữ số cũ, hỏi tiếp về người khác, ngày khác. */
    private static Decision<String> askAgain(DialogueText turn) {
        if(DialogueVietnamesePatterns.THOI_GIU_SO_CU.matcher(turn.f).matches())
            return Decision.of(turn.question?null:DialogueVietnameseMessages.HUY);
        var named=DialogueVietnamesePatterns.VAY_THE_CON_0.matcher(turn.text);
        if(named.matches() && !DialogueVietnamesePatterns.BAO_LAI_NO.matcher(named.group(1)).matches())
            return Decision.of(DialogueVietnameseMessages.CON_THI_SAO.formatted(named.group(1)));
        if(DialogueVietnamesePatterns.THE_VAY_CON_LAI.matcher(turn.f).matches()) return Decision.of(DialogueVietnameseMessages.CON_BAO_NHIEU);
        if(DialogueVietnamesePatterns.THE_VAY_CON_BUA.matcher(turn.f).matches()) return Decision.of(DialogueVietnameseMessages.CON_HOM_QUA);
        if(DialogueVietnamesePatterns.BUA_NI_HOM_NAY.matcher(turn.f).matches())
            return Decision.of(DialogueVietnameseMessages.TONG_CHI_HOM_NAY);
        return Decision.next();
    }

    /** Dời giờ, "nhầm, …". */
    private static Decision<String> fixOrMove(DialogueText turn) {
        if(turn.question) return Decision.of(null);
        var move=DialogueVietnamesePatterns.MOVE.matcher(turn.f);
        if(move.matches()) return Decision.of(DialogueVietnameseMessages.DOI_GIO.formatted(move.group(1)));
        var fix=DialogueVietnamesePatterns.FIX.matcher(turn.f);
        if(fix.matches()) return Decision.of(DialogueVietnameseMessages.NHAM.formatted(turn.text.substring(fix.start(1),fix.end(1))));
        if(uncertain(turn.f) || ChatLanguage.negative(turn.text) || DialogueVietnamesePatterns.LAI.matcher(turn.text).matches()) return Decision.of(null);
        return Decision.next();
    }

    /** Nhận tiền, trả tiền. */
    private static Decision<String> receivedOrPaid(DialogueText turn) {
        var received=DialogueVietnamesePatterns.RECEIVED.matcher(turn.f);
        if(received.matches() && (turn.text.startsWith(DialogueVietnameseMessages.MINH)
                || !DialogueVietnamesePatterns.TOI_MINH_TUI_TO.matcher(turn.f).matches())) {
            String who=turn.text.substring(received.start(1),received.end(1));
            if(!DialogueVietnamesePatterns.EXPAND_PATTERN.matcher(who).matches()) return Decision.of(null);
            return Decision.of(DialogueVietnameseMessages.TRA_TOI.formatted(who, turn.text.substring(received.start(2),received.end(2))));
        }
        var paid=DialogueVietnamesePatterns.PAID.matcher(turn.f);
        if(!paid.matches()) paid=DialogueVietnamesePatterns.DEBT_PAYMENT.matcher(turn.f);
        if(paid.matches() && !DialogueVietnamesePatterns.TRA.matcher(turn.text).matches() &&
                (DialogueVietnamesePatterns.DA_MOI_VUA.matcher(turn.f).matches() || DialogueVietnamesePatterns.ROI_RUI_XONG_DO.matcher(turn.f).matches())) {
            String who=turn.text.substring(paid.start(1),paid.end(1));
            if(!DialogueVietnamesePatterns.THEM_HET_NOT_TIEN.matcher(ChatLanguage.fold(who)).matches())
                return Decision.of(DialogueVietnameseMessages.DA_TRA.formatted(who, turn.text.substring(paid.start(2),paid.end(2))));
        }
        return Decision.of(null);
    }
}
