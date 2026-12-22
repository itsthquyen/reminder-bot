package vn.botnhacviec.language.utils;

import java.util.regex.Pattern;

/** Recognize a complete short turn. Capture values from NFC text so accents in names survive. */
public final class DialogueVietnamese {
    private DialogueVietnamese() {}
    private static final String AMOUNT="(\\d[\\d.,]* *(?:k|tr(?:\\d{1,3}k?)?|trieu|nghin|ngan|cu|d|dong|vnd|₫))";
    private static final String NAME="([a-z]+(?: [a-z]+){0,4}?)";
    private static final String ME="(?:(?:toi|minh|tui|em|t|to) )?";
    private static final String DONE="(?:(?:da|vua|moi|vua moi|moi vua) )?";
    private static final String FINISHED="(?: (?:roi|rui|r|xong|roi do|xong roi))?";
    private static final Pattern PAID=Pattern.compile("^"+ME+DONE+
            "(?:gui tra|chuyen tra|ck tra|tra bot|tra lai|tra no|tra)(?: cho)? "+NAME+"(?: duoc)? "+AMOUNT+FINISHED+"$");
    private static final Pattern DEBT_PAYMENT=Pattern.compile("^"+ME+DONE+
            "(?:thanh toan|gui lai|chuyen|gui)(?: cho)? "+NAME+" "+AMOUNT+" tien no"+FINISHED+"$");
    private static final Pattern RECEIVED=Pattern.compile("^"+NAME+" "+DONE+
            "(?:gui tra|chuyen tra|dua lai|gui lai|hoan no|tra bot|tra lai|tra no|tra)(?: cho)? (?:toi|minh|tui|to) "+
            AMOUNT+"(?: tien no)?"+FINISHED+"$");
    private static final Pattern FIX=Pattern.compile("^(?:a khong,? phai la|(?:i |ui |a |ua )?(?:ghi |nhap |go )?(?:nham|lon)(?: roi| mat)?(?:,)?(?: sua thanh| la| phai la)?"
            +"|sua so tien thanh|doi gia thanh|gia dung la|cai vua nay la|khoan hoi nay chi|y minh la|dinh chinh lai|doi khoan vua roi thanh|sua cai moi ghi thanh|chinh so tien con) "
            +AMOUNT+"(?: moi dung| thoi| co)?$");
    private static final Pattern MOVE=Pattern.compile("^(?:doi qua|doi gio sang|chuyen gio sang|lui gio thanh|doi lich nay sang|doi sang|doi qua luc|doi gio thanh|doi lich sang|doi thanh|doi lich nay qua|doi lich nay thanh|doi lich nay toi|chuyen qua luc) (\\d{1,2}(?:h|g|:)[0-9]{0,2})$");
    private static final Pattern SAFETY=Pattern.compile("\\b(?:dang phan van|phan van|du tru|suyt|khoi ghi|khoi tinh|hinh nhu|uoc chung|uoc tinh|tinh chi|tinh mua|hoi gia|chac la|bao gia|quen chua|du doan|lieu co|khong nho|du kien|co ve|chua chac|chac mai|mai chac|dung tinh|chua mua|chua xai|chua thanh toan|tinh se|dang can nhac|du dinh|co nen|thu tinh|tinh thu|gia ma)\\b");

    public static boolean uncertain(String folded) {
        return SAFETY.matcher(folded).find() || folded.matches(".*\\b(?:mac|dat|re|du|dang|hop ly|dung|phai|duoc) (?:ko|khong|hong|khum|k)(?: nhi| vay| ta)?[?!.]*$");
    }

    public static String expand(String text,String f,boolean question) {
        if(f.matches("thoi giu so cu|khoi sua nua|bo qua lan nay|dung doi nua|khong sua dau|thoi thoi|giu y nhu cu|huy|huy di|thoi khoi ghi|huy lan nay|huy thao tac|thoi giu nguyen"))
            return question?null:"hủy";
        var named=Pattern.compile("(?iuU)^(?:vậy |thế )?còn (\\p{L}+(?: \\p{L}+){0,3}?) (?:nhiêu|bao nhiêu) (?:vậy|thế|ta)$").matcher(text);
        if(named.matches() && !named.group(1).matches("(?iuU)bao|lại|lại bao|nợ|nợ bao"))
            return "còn "+named.group(1)+" thì sao?";
        if(f.matches("(?:the |vay )?con (?:lai )?(?:nhieu|bao nhieu|bao nhiu|bn|bnh)(?: nua)?(?: vay| dzay| z| ta| rua| nhi)?")) return "còn bao nhiêu?";
        if(f.matches("(?:the |vay )?(?:con )?(?:bua )?(?:hom qua|qua|hqua|hqa|hom wa)(?: thi rang| thi sao ta| nua| nhieu z| thi sao| thi sao nhi| thi the nao)")) return "còn hôm qua?";
        if(f.matches("(?:bua ni|hom ni|bua nay|hom nay|nay|hnay) (?:tui |minh |toi |t )?(?:da )?(?:xai|tieu|chi|ton|het)(?: het| tong)? (?:nhieu|bao nhieu|bao nhiu|bn|bnh|may dong|may tien)(?: tien)?(?: roi| vay| dzay| z| za| ta| ha| rua| bot| nhi)*"))
            return "tổng chi hôm nay?";
        if(question) return null;
        var move=MOVE.matcher(f);
        if(move.matches()) return "đổi giờ "+move.group(1);
        var fix=FIX.matcher(f);
        if(fix.matches()) return "à nhầm "+text.substring(fix.start(1),fix.end(1));
        if(uncertain(f) || ChatLanguage.negative(text) || text.matches("(?iuU).*\\blãi\\b.*")) return null;
        var received=RECEIVED.matcher(f);
        if(received.matches() && (text.startsWith("Minh ") || !f.matches("^(?:toi|minh|tui|to|em|t|da|vua|moi) .*"))) {
            String who=text.substring(received.start(1),received.end(1));
            if(!who.matches("[\\p{L} ]+")) return null;
            return who+" trả tôi "+text.substring(received.start(2),received.end(2));
        }
        var paid=PAID.matcher(f);
        if(!paid.matches()) paid=DEBT_PAYMENT.matcher(f);
        if(paid.matches() && !text.matches("(?iuU)^(?:trà|trá) .*") &&
                (f.matches("^"+ME+"(?:da|moi|vua) .*") || f.matches(".* (?:roi|rui|r|xong|roi do)$"))) {
            String who=text.substring(paid.start(1),paid.end(1));
            if(!ChatLanguage.fold(who).matches(".*\\b(?:them|het|not|tien|phi|ho|gium|dum|cho|lai|mua|an uong|thue|ung|no)\\b.*"))
                return "đã trả "+who+" "+text.substring(paid.start(2),paid.end(2));
        }
        return null;
    }
}
