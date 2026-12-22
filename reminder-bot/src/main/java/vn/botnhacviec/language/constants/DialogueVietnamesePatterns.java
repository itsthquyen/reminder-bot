package vn.botnhacviec.language.constants;

import java.util.regex.Pattern;

/** Mẫu câu DialogueVietnamese dùng để nhận ý. Biên dịch sẵn một lần. */
public final class DialogueVietnamesePatterns {

    public static final String AMOUNT="(\\d[\\d.,]* *(?:k|tr(?:\\d{1,3}k?)?|trieu|nghin|ngan|cu|d|dong|vnd|₫))";
    public static final String NAME="([a-z]+(?: [a-z]+){0,4}?)";
    public static final String ME="(?:(?:toi|minh|tui|em|t|to) )?";
    public static final String DONE="(?:(?:da|vua|moi|vua moi|moi vua) )?";
    public static final String FINISHED="(?: (?:roi|rui|r|xong|roi do|xong roi))?";
    public static final Pattern PAID=Pattern.compile("^"+ME+DONE+
            "(?:gui tra|chuyen tra|ck tra|tra bot|tra lai|tra no|tra)(?: cho)? "+NAME+"(?: duoc)? "+AMOUNT+FINISHED+"$");
    public static final Pattern DEBT_PAYMENT=Pattern.compile("^"+ME+DONE+
            "(?:thanh toan|gui lai|chuyen|gui)(?: cho)? "+NAME+" "+AMOUNT+" tien no"+FINISHED+"$");
    public static final Pattern RECEIVED=Pattern.compile("^"+NAME+" "+DONE+
            "(?:gui tra|chuyen tra|dua lai|gui lai|hoan no|tra bot|tra lai|tra no|tra)(?: cho)? (?:toi|minh|tui|to) "+
            AMOUNT+"(?: tien no)?"+FINISHED+"$");
    public static final Pattern FIX=Pattern.compile("^(?:a khong,? phai la|(?:i |ui |a |ua )?(?:ghi |nhap |go )?(?:nham|lon)(?: roi| mat)?(?:,)?(?: sua thanh| la| phai la)?"
            +"|sua so tien thanh|doi gia thanh|gia dung la|cai vua nay la|khoan hoi nay chi|y minh la|dinh chinh lai|doi khoan vua roi thanh|sua cai moi ghi thanh|chinh so tien con) "
            +AMOUNT+"(?: moi dung| thoi| co)?$");
    public static final Pattern MOVE=Pattern.compile("^(?:doi qua|doi gio sang|chuyen gio sang|lui gio thanh|doi lich nay sang|doi sang|doi qua luc|doi gio thanh|doi lich sang|doi thanh|doi lich nay qua|doi lich nay thanh|doi lich nay toi|chuyen qua luc) (\\d{1,2}(?:h|g|:)[0-9]{0,2})$");
    public static final Pattern SAFETY=Pattern.compile("\\b(?:dang phan van|phan van|du tru|suyt|khoi ghi|khoi tinh|hinh nhu|uoc chung|uoc tinh|tinh chi|tinh mua|hoi gia|chac la|bao gia|quen chua|du doan|lieu co|khong nho|du kien|co ve|chua chac|chac mai|mai chac|dung tinh|chua mua|chua xai|chua thanh toan|tinh se|dang can nhac|du dinh|co nen|thu tinh|tinh thu|gia ma)\\b");

    // uncertain
    public static final Pattern MAC_DAT_RE_DU = 
            Pattern.compile(".*\\b(?:mac|dat|re|du|dang|hop ly|dung|phai|duoc) (?:ko|khong|hong|khum|k)(?: nhi| vay| ta)?[?!.]*$");

    // expand
    public static final Pattern THOI_GIU_SO_CU = 
            Pattern.compile("thoi giu so cu|khoi sua nua|bo qua lan nay|dung doi nua|khong sua dau|thoi thoi|giu y nhu cu|huy|huy di|thoi khoi ghi|huy lan nay|huy thao tac|thoi giu nguyen");
    public static final Pattern VAY_THE_CON_0 = 
            Pattern.compile("(?iuU)^(?:vậy |thế )?còn (\\p{L}+(?: \\p{L}+){0,3}?) (?:nhiêu|bao nhiêu) (?:vậy|thế|ta)$");
    public static final Pattern BAO_LAI_NO = Pattern.compile("(?iuU)bao|lại|lại bao|nợ|nợ bao");
    public static final Pattern THE_VAY_CON_LAI = 
            Pattern.compile("(?:the |vay )?con (?:lai )?(?:nhieu|bao nhieu|bao nhiu|bn|bnh)(?: nua)?(?: vay| dzay| z| ta| rua| nhi)?");
    public static final Pattern THE_VAY_CON_BUA = 
            Pattern.compile("(?:the |vay )?(?:con )?(?:bua )?(?:hom qua|qua|hqua|hqa|hom wa)(?: thi rang| thi sao ta| nua| nhieu z| thi sao| thi sao nhi| thi the nao)");
    public static final Pattern BUA_NI_HOM_NAY = 
            Pattern.compile("(?:bua ni|hom ni|bua nay|hom nay|nay|hnay) (?:tui |minh |toi |t )?(?:da )?(?:xai|tieu|chi|ton|het)(?: het| tong)? (?:nhieu|bao nhieu|bao nhiu|bn|bnh|may dong|may tien)(?: tien)?(?: roi| vay| dzay| z| za| ta| ha| rua| bot| nhi)*");
    public static final Pattern LAI = Pattern.compile("(?iuU).*\\blãi\\b.*");
    public static final Pattern TOI_MINH_TUI_TO = Pattern.compile("^(?:toi|minh|tui|to|em|t|da|vua|moi) .*");
    public static final Pattern EXPAND_PATTERN = Pattern.compile("[\\p{L} ]+");
    public static final Pattern TRA = Pattern.compile("(?iuU)^(?:trà|trá) .*");
    public static final Pattern DA_MOI_VUA = Pattern.compile("^"+ME+"(?:da|moi|vua) .*");
    public static final Pattern ROI_RUI_XONG_DO = Pattern.compile(".* (?:roi|rui|r|xong|roi do)$");
    public static final Pattern THEM_HET_NOT_TIEN = Pattern.compile(".*\\b(?:them|het|not|tien|phi|ho|gium|dum|cho|lai|mua|an uong|thue|ung|no)\\b.*");

    private DialogueVietnamesePatterns() {
    }
}
