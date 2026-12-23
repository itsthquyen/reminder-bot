package vn.botnhacviec.flashcard.constants;

import java.util.regex.Pattern;

/** Mẫu câu thẻ ôn bài, viết trên câu đã bỏ dấu. */
public final class FlashcardPatterns {

    private static final String CARDS = "(?:tu|the|tu vung|tu moi|flashcard)";
    private static final String STUDY = "(?:tu vung|tu moi|the|flashcard|tieng anh|tieng \\S+)";

    // ---- thêm thẻ
    public static final Pattern ADD = Pattern.compile("(?s)^(?:them|tao|ghi) (?:(?:tu|the)(?: vung| moi)?|flashcard)(?: moi)?(?: ?:| ) ?(.*=.*)$|^hoc (?:tu|the) moi(?: ?:| ) ?(.*=.*)$");
    public static final Pattern PASTED = Pattern.compile("(?siuU)^.*?(?:từ|tu|thẻ|the)(?: vựng| vung| mới| moi)? ?:\\s*(.+)$");
    public static final Pattern PAIR = Pattern.compile("(?s)^(.{1,200}?)\\s*(?:=|\\t|→|->)\\s*(.{1,500})$");
    public static final Pattern MORE = Pattern.compile("^(?:them )?(?:tu |the )?(.+ = .+?)(?: nua)?$");
    public static final Pattern BETWEEN_CARDS = Pattern.compile("\\s*[;\\n\\r]+\\s*");
    public static final Pattern NEW_DECK = Pattern.compile("^tao (?:bo(?: the)?|bo flashcard) (.+)$");

    // ---- chỉnh thẻ
    public static final Pattern EDIT = Pattern.compile("^sua (?:nghia |the )?(?:nay )?(?:thanh )?(?:cai khac ?: ?)?(.+ = .+)$");
    public static final Pattern EDIT_MEANING = Pattern.compile("^sua nghia (?:thanh|la) ([^=]+)$");
    public static final Pattern WRONG = Pattern.compile("^the nay sai(?: nghia)?(?: roi)?$|^sai nghia roi$");
    public static final Pattern DELETE = Pattern.compile("^(?:xoa|bo) the (?:vua roi|nay|vua them|do)$");
    public static final Pattern MOVE = Pattern.compile("^(?:cho|chuyen|bo) (?:vao|sang|qua) bo (.+)$");
    public static final Pattern EXAMPLE = Pattern.compile("^(?:them )?vi du ?:? ?(.+)$");
    public static final Pattern REVERSE = Pattern.compile("^hoi nguoc(?: lai)?(?: luon)?$");
    public static final Pattern MEANING = Pattern.compile("^(?:tu|the) (?:nay|do|vua roi) (?:nghia )?la gi$");

    // ---- bộ thẻ
    public static final Pattern COUNT = Pattern.compile("^bo nay (?:co )?(?:bao nhieu|may) (?:the|tu)$");
    public static final Pattern RENAME = Pattern.compile("^doi ten bo(?: nay)?(?: thanh)? (.+)$");
    public static final Pattern DELETE_DECK = Pattern.compile("^xoa bo (?:the )?(.+)$");
    public static final Pattern PER_DAY = Pattern.compile("^(?:tang|giam)(?: len| xuong)? (\\d{1,3})(?: (?:tu|the))?(?: (?:mot|moi) ngay)?$|^moi ngay (?:hoc )?(\\d{1,3}) (?:tu|the)(?: moi)?(?: thoi)?$");
    public static final Pattern DECK_PER_DAY = Pattern.compile("^hoc bo (.+?) moi ngay (\\d{1,3}) (?:tu|the)$");
    public static final Pattern PAUSE = Pattern.compile("^(?:.*\\bban[, ]+)?(?:tam dung|tam nghi|dung hoc)(?: bo nay| hoc)?(?: di| nha)?$");
    public static final Pattern RESUME = Pattern.compile("^(?:hoc|on) lai(?: bo nay)?(?: di| thoi)?$");
    public static final Pattern SHARE = Pattern.compile("^(?:gui|chia se) bo nay cho (.+)$");
    public static final Pattern IMPORT = Pattern.compile("^nhap (?:the |tu )?tu file (?:excel|csv)$");
    public static final Pattern EXPORT = Pattern.compile("^xuat (?:bo nay )?ra file$");

    // ---- ôn
    public static final Pattern START = Pattern.compile("^(?:on (?:bai|the|tu vung|flashcard|tu moi)|kiem tra tu vung|hoc the|on tu)(?: di| nao| thoi| ngay)*$");
    public static final Pattern START_DECK = Pattern.compile("^on bo (.+)$");
    public static final Pattern START_NOW = Pattern.compile("^on(?: luon| bay gio| tiep| ngay)*(?: di)?$");
    public static final Pattern START_SOME = Pattern.compile("^(?:hom nay )?on (\\d{1,3}) (?:the|tu)(?: thoi)?$");
    public static final Pattern START_WEAK = Pattern.compile("^on (?:may |nhung )?(?:tu|the) (?:hay quen|hay sai|kho)(?: thoi)?$");
    public static final Pattern MIX = Pattern.compile("^tron (?:ca |them )?bo (.+?)(?: vao)?$");
    public static final Pattern SHOW = Pattern.compile("^(?:cho )?(?:minh )?(?:xem|coi) (?:dap an|nghia)$|^dap an(?: la gi)?$");
    public static final Pattern HINT = Pattern.compile("^(?:cho )?goi y(?: di| chut)?$");
    public static final Pattern SKIP = Pattern.compile("^bo qua(?: the nay| tu nay)?$|^the khac(?: di)?$");
    public static final Pattern REGRADE = Pattern.compile("^(?:a )?(?:nham|khong|sai)[, ]+(?:roi[, ]+)?(.+)$");
    public static final Pattern STOP = Pattern.compile("^(?:nghi|thoi|dung)(?:[, ]+mai (?:on|hoc) tiep| on| hoc)?$");
    public static final Pattern LEFT = Pattern.compile("^(?:hom nay )?con (?:bao nhieu|may) (?:the|tu)(?: nua)?$");
    public static final Pattern SPREAD = Pattern.compile("^(?:bi )?don (?:nhieu )?(?:qua|nhieu qua)[, ]+(?:chia|gian) ra$|^(?:chia|gian) (?:bot )?ra(?: di)?$");

    // ---- nhắc, tiến độ
    public static final Pattern REMIND = Pattern.compile("^(?:moi|hang) ((?:ngay|toi|sang|chieu) (?:luc )?.+?) nhac (?:minh |toi )?on (" + STUDY + "|bai)$");
    public static final Pattern MOVE_REMIND = Pattern.compile("^(?:doi|doi lai) gio on (?:sang|thanh|qua) (.+)$");
    public static final Pattern WEEK = Pattern.compile("^tuan nay (?:minh )?(?:hoc|on) duoc (?:may|bao nhieu) (?:tu|the)$");
    public static final Pattern WEAK = Pattern.compile("^(?:tu|the) nao (?:minh )?(?:hay )?(?:sai|quen)(?: nhieu)?(?: nhat)?$");
    public static final Pattern STREAK = Pattern.compile("^chuoi (?:duoc )?(?:may|bao nhieu) ngay(?: roi)?$");
    public static final Pattern FINISH = Pattern.compile("^(?:bao gio|khi nao|bao lau nua) (?:thi )?hoc (?:het|xong) bo nay$");
    public static final Pattern DONE = Pattern.compile("^on (?:bai|the|tu vung) xong(?: roi)?$");

    private FlashcardPatterns() {
    }
}
