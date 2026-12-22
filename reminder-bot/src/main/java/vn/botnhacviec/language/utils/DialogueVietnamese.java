package vn.botnhacviec.language.utils;

import vn.botnhacviec.language.constants.DialogueVietnameseMessages;
import vn.botnhacviec.language.constants.DialogueVietnamesePatterns;

/** Recognize a complete short turn. Capture values from NFC text so accents in names survive. */
public final class DialogueVietnamese {
    private DialogueVietnamese() {}

    public static boolean uncertain(String folded) {
        return DialogueVietnamesePatterns.SAFETY.matcher(folded).find() || DialogueVietnamesePatterns.MAC_DAT_RE_DU.matcher(folded).matches();
    }

    public static String expand(String text,String f,boolean question) {
        if(DialogueVietnamesePatterns.THOI_GIU_SO_CU.matcher(f).matches())
            return question?null:DialogueVietnameseMessages.HUY;
        var named=DialogueVietnamesePatterns.VAY_THE_CON_0.matcher(text);
        if(named.matches() && !DialogueVietnamesePatterns.BAO_LAI_NO.matcher(named.group(1)).matches())
            return DialogueVietnameseMessages.CON_THI_SAO.formatted(named.group(1));
        if(DialogueVietnamesePatterns.THE_VAY_CON_LAI.matcher(f).matches()) return DialogueVietnameseMessages.CON_BAO_NHIEU;
        if(DialogueVietnamesePatterns.THE_VAY_CON_BUA.matcher(f).matches()) return DialogueVietnameseMessages.CON_HOM_QUA;
        if(DialogueVietnamesePatterns.BUA_NI_HOM_NAY.matcher(f).matches())
            return DialogueVietnameseMessages.TONG_CHI_HOM_NAY;
        if(question) return null;
        var move=DialogueVietnamesePatterns.MOVE.matcher(f);
        if(move.matches()) return DialogueVietnameseMessages.DOI_GIO.formatted(move.group(1));
        var fix=DialogueVietnamesePatterns.FIX.matcher(f);
        if(fix.matches()) return DialogueVietnameseMessages.NHAM.formatted(text.substring(fix.start(1),fix.end(1)));
        if(uncertain(f) || ChatLanguage.negative(text) || DialogueVietnamesePatterns.LAI.matcher(text).matches()) return null;
        var received=DialogueVietnamesePatterns.RECEIVED.matcher(f);
        if(received.matches() && (text.startsWith(DialogueVietnameseMessages.MINH) || !DialogueVietnamesePatterns.TOI_MINH_TUI_TO.matcher(f).matches())) {
            String who=text.substring(received.start(1),received.end(1));
            if(!DialogueVietnamesePatterns.EXPAND_PATTERN.matcher(who).matches()) return null;
            return DialogueVietnameseMessages.TRA_TOI.formatted(who, text.substring(received.start(2),received.end(2)));
        }
        var paid=DialogueVietnamesePatterns.PAID.matcher(f);
        if(!paid.matches()) paid=DialogueVietnamesePatterns.DEBT_PAYMENT.matcher(f);
        if(paid.matches() && !DialogueVietnamesePatterns.TRA.matcher(text).matches() &&
                (DialogueVietnamesePatterns.DA_MOI_VUA.matcher(f).matches() || DialogueVietnamesePatterns.ROI_RUI_XONG_DO.matcher(f).matches())) {
            String who=text.substring(paid.start(1),paid.end(1));
            if(!DialogueVietnamesePatterns.THEM_HET_NOT_TIEN.matcher(ChatLanguage.fold(who)).matches())
                return DialogueVietnameseMessages.DA_TRA.formatted(who, text.substring(paid.start(2),paid.end(2)));
        }
        return null;
    }
}
