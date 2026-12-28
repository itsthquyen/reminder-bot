package vn.botnhacviec.planner.constants;

import java.util.regex.Pattern;

public final class SpokenPatterns {
    private SpokenPatterns() {}
    public static final Pattern SLOT=Pattern.compile("\\{([xdtmnqp])(\\d)}");
    public static final Pattern NUMBER=Pattern.compile("\\d+");
    public static final Pattern PREFIX=Pattern.compile("^(?:(?:bot|ad) (?:oi|a)\\s*|(?:ban |hay )?(?:giup|cho) (?:minh|toi|tui|em) |(?:minh|toi|tui|em) (?:muon|can) |lam on |vui long |hay )+");
    public static final Pattern SUFFIX=Pattern.compile("(?: (?:giup (?:minh|toi|tui|em)|nhe|nha nhe|nha a|di nhe|voi a|voi|nhe a|a))+$");
    public static final Pattern PUNCT=Pattern.compile("[.!?…]+$");
    public static final Pattern SPACE=Pattern.compile("\\s+");
    public static final Pattern ADDRESS=Pattern.compile("(?iu)^nh[oó]m +([^:]{1,100}):\\s*(.+)$");
    public static final Pattern ORDINAL=Pattern.compile("^(?:chon )?(?:cai|muc|lich|dong|khoan) (?:thu |so )?(dau|dau tien|cuoi|nhat|hai|ba|tu|nam|sau|[1-6])$");
    public static final Pattern CONFIRM=Pattern.compile("(?:(?:ok[, ]+)?luu(?: lai| di| nhe| giup minh)?|xac nhan luu|dong y luu|dong y|chot luon|xac nhan)");
    public static final Pattern CANCEL=Pattern.compile("(?:thoi|thoi bo di|huy|huy di|huy ban nhap|khong luu|bo qua di)");
    public static int ordinal(String text,int size) {
        var match=ORDINAL.matcher(text);
        if(!match.matches()) return -1;
        return switch(match.group(1)) {
            case "dau","dau tien","nhat" -> 0;
            case "hai" -> 1;
            case "ba" -> 2;
            case "tu" -> 3;
            case "nam" -> 4;
            case "sau" -> 5;
            case "cuoi" -> size-1;
            default -> Integer.parseInt(match.group(1))-1;
        };
    }
    private static final Pattern REJECT=Pattern.compile("^(?:dung |khong |khoi |chua can |neu nhu |vi du |gia su toi |chi hoi |cho hoi |khong phai ).*");
    private static final Pattern AFFIRMATIVE=Pattern.compile("(?iu)^(?:dùng |(?:chỉ|chờ|cho) (?:hội|hồi) ).*");

    public static boolean excluded(String original,String folded) {
        return REJECT.matcher(folded).matches() && !AFFIRMATIVE.matcher(original).matches();
    }
    public static final String GROUP_PROMPT="Bạn muốn dùng nhóm nào? Trả lời bằng tên nhóm, hoặc nhắn “nhóm Tên nhóm: …”.";
    public static final String PRIVATE="Việc này cần chat riêng. Nhắn riêng cho mình kèm tên nhóm nhé.";
    public static final String REVISED="đổi thành ";
    public static final String CONFIRM_HINT="\nBạn cũng có thể nhắn “lưu” hoặc “hủy”.";
    public static final String STOPPED="Đã hủy bản nháp.";
    public static final String PARTIAL="Mình chưa chắc bạn muốn sửa mục nào. Hãy nói rõ việc và thông tin mới nhé.";
    public static final String MULTIPLE="Tên này trùng nhiều mục. Chọn đúng mục giúp mình nhé.";
    public static final String ASK="Mình chưa thay đổi gì. Bạn muốn xem thông tin hay tạo bản nháp?";
    public static final String TODAY="hôm nay";
    public static final Pattern SPLIT_ADVANCE=Pattern.compile("^ung ho .+?\\d[\\d.,]*\\s*(?:k|tr|trieu|nghin|ngan|d|dong)?(?:[,; ]+).+?\\d[\\d.,]*.*$");
    public static final String MARKET="siêu thị";
    public static final String SHIFT="trực";
    public static final String NO_GROUP="Bạn chưa có nhóm phù hợp. Hãy gọi mình trong nhóm trước nhé.";
    public static final String PHASE_PAUSE="dừng";
    public static final String PHASE_END="xong";
    public static final String PHASE_RESUME="tiếp";
    public static final String PHASE_VIEW="xem";
    public static final Pattern WHEN=Pattern.compile("^(?:vao )?"+capture('d')+" (?:luc )?"+capture('t')+"(?: (?:trong |khoang |keo dai )?"+capture('m')+")?$");
    public static final Pattern WHEN_REVERSED=Pattern.compile("^(?:luc )?"+capture('t')+" (?:vao )?"+capture('d')+"(?: (?:trong |khoang |keo dai )?"+capture('m')+")?$");
    public static final Pattern REPAIR=Pattern.compile("^(?:a |oi |khong )?(?:y (?:minh|toi) la |sua lai thanh |minh nham )");
    public static final Pattern STOP=Pattern.compile("^(?:huy bo|thoi nhe|thoi khoi|bo di|dung luu|khong can nua|huy giup minh)$");

    public static String capture(char type) {
        return switch(type) {
            case 'd' -> "((?:ngay )?(?:mai|kia|mot|hom nay|hom qua|hom kia|thu (?:[2-7]|hai|ba|tu|nam|sau|bay)|chu nhat)(?: tuan (?:nay|sau|toi))?|\\d{1,2}[/-]\\d{1,2}(?:[/-]\\d{4})?|\\d{4}-\\d{2}-\\d{2})";
            case 't' -> "(\\d{1,2}(?:[h:]\\d{0,2}| gio(?: ruoi)?)(?: (?:sang|trua|chieu|toi))?)";
            case 'm' -> "((?:\\d{1,4}|mot|nua) ?(?:tieng|gio|phut|ph|p|h)(?: ruoi| \\d{1,2} phut)?)";
            case 'n' -> "(\\d{1,8})";
            case 'p' -> "(\\d[\\d.,]{0,16} ?(?:trieu|tr|k|nghin|ngan|dong|vnd|d)?\\d{0,3})";
            case 'q' -> "(\\d+(?:[.,]\\d+)? ?(?:kg|g|l|ml|cai|hop|qua|tui|chai))";
            default -> "(.{1,160}?)";
        };
    }
}
