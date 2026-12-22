package vn.botnhacviec.conversation.utils;

import vn.botnhacviec.conversation.service.impl.FollowUpServiceImpl;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.MoneyWords;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.TimeWords;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.user.domain.AppUser;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

public final class EverydayText {

    public static final String F = "(?iuU)";

    public static final String AMT = "(\\d[\\d.,]*(?: ?(?:k|tr\\d{0,3}k?|trieu|nghin|ngan|cu|dong|d|₫))(?![\\p{L}\\d]))";

    public static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public static LocalTime eventTime(Reminder r, AppUser user) { return at(r, user).toLocalTime(); }

    public static boolean bareAmount(String raw) {
        String f = ChatLanguage.fold(MoneyWords.expand("chi " + raw.strip())).replaceFirst("^chi ", "").replaceAll("[.!?]+$", "").strip();
        return Pattern.compile(AMT).matcher(f).matches();
    }

    /** Số tiền duy nhất trong câu nếu ngoài nó chỉ còn từ đệm. */
    public static String amountOnly(String s, FollowUpServiceImpl.Words fill, String more) {
        String spoken = MoneyWords.expand(s);
        var m = Pattern.compile(AMT).matcher(ChatLanguage.fold(spoken));
        if (!m.find()) return null;
        String value = compact(spoken.substring(m.start(1), m.end(1)));
        var extra = Set.of(more.split(" "));
        for (String w : TextNormalizer.lower(spoken.substring(0, m.start(1)) + " " + spoken.substring(m.end(1))).split("[^\\p{L}\\d]+"))
            if (!w.isEmpty() && !fill.has(w, false) && !extra.contains(w)) return null;
        return value;
    }

    /** Câu có số tiền nhưng không phải khoản người nói vừa thu hay chi. */
    public static boolean notMine(String text) {
        String low = TextNormalizer.lower(text);
        return NOT_MINE.matcher(low).matches() || NAMED_OTHER.matcher(text).matches() || MEASURE.matcher(low).matches() || DIALECT_QUESTION.matcher(low).matches();
    }

    public static final Pattern ASKING = Pattern.compile("(?U).*\\b(?:bao nhiêu|mấy|ở đâu|đâu|gì|nào|không|chưa|thế nào|ra sao|ai|xem|tìm|danh sách|tiến độ)\\b.*");

    public static final Pattern CHANGING = Pattern.compile("(?U).*\\b(?:xóa|xoá|hủy|huỷ|sửa|đổi|dời|đặt|thêm|ghi|lưu|tạo|chuyển|trả|mượn|vay|đồng ý|xác nhận|khóa|khoá|bật|tắt|nhắc|học|quên|rút|nạp|góp|mua|bán|kết thúc|bắt đầu|đăng nhập|liên kết|pin|mật khẩu|chọn|giao|gửi)\\b.*");

    /** Câu nói chỉ để hỏi, không có từ nào có thể làm đổi dữ liệu. Chỉ những câu này được trả lời thẳng từ giọng nói. */
    public static boolean readOnly(String text) {
        String low = TextNormalizer.lower(TextNormalizer.nfc(text)).strip();
        return low.length() <= 120 && !low.contains("\n") && !low.startsWith("/") && !ChatLanguage.sensitive(text)
                && ASKING.matcher(low).matches() && !CHANGING.matcher(low).matches() && !MoneyMention.has(ChatLanguage.fold(MoneyWords.expand(low)));
    }

    public static LocalDateTime at(Reminder r, AppUser user) { return LocalDateTime.ofInstant(r.getEventAt(), user.zone()); }

    public static int weekday(String word) {
        return word.matches("\\d") ? Integer.parseInt(word) - 1 : List.of("hai", "ba", "tu", "nam", "sau", "bay").indexOf(word) + 1;
    }

    /** "đổi thành 5h30" của lịch 6h sáng là 5h30 sáng: chọn nửa ngày gần giờ cũ nhất. */
    public static LocalTime near(LocalTime chosen, String phrase, LocalTime old) {
        var hour = Pattern.compile(F + "(?<!\\d)(\\d{1,2})(?:[:hg]| ?giờ| ?gio| rưỡi| ruoi)").matcher(phrase);
        if (!hour.find()) return chosen;
        int h = Integer.parseInt(hour.group(1));
        var other = chosen.plusHours(12);
        return h >= 1 && h <= 12 && Math.abs(Duration.between(old, other).toMinutes()) < Math.abs(Duration.between(old, chosen).toMinutes()) ? other : chosen;
    }

    /** "ngày 20", "ngày hai mươi tháng sáu", "20/12": lần tới của ngày đó. Null nếu câu không nêu ngày. */
    public static LocalDate onDate(String s, LocalDate today) {
        var m = Pattern.compile("\\b(\\d{1,2})/(\\d{1,2})(?:/(\\d{4}))?\\b|\\bngay (\\d{1,2})(?: thang (\\d{1,2}))?(?: nam (\\d{4}))?\\b").matcher(ChatLanguage.fold(TimeWords.normalize(s, today)));
        if (!m.find()) return null;
        int d = Integer.parseInt(m.group(1) != null ? m.group(1) : m.group(4));
        String month = m.group(1) != null ? m.group(2) : m.group(5), year = m.group(1) != null ? m.group(3) : m.group(6);
        try {
            if (month == null) {
                for (var ym = YearMonth.from(today); ; ym = ym.plusMonths(1)) if (d <= ym.lengthOfMonth() && !ym.atDay(d).isBefore(today)) return ym.atDay(d);
            }
            if (year != null) return LocalDate.of(Integer.parseInt(year), Integer.parseInt(month), d);
            var day = LocalDate.of(today.getYear(), Integer.parseInt(month), d);
            return day.isBefore(today) ? day.plusYears(1) : day;
        } catch (DateTimeException e) { return null; }
    }

    // ------------------------------------------------------------------ báo cáo, hỏi tiền

    public static String period(String f, LocalDate today) {
        var days = Pattern.compile("\\b(\\d{1,3}) ngay (?:qua|gan day|vua roi)\\b").matcher(f);
        if (days.find()) return "từ " + DAY.format(today.minusDays(Math.max(0, Long.parseLong(days.group(1)) - 1))) + " đến " + DAY.format(today);
        var month = Pattern.compile("\\bthang (\\d{1,2})(?:/(\\d{4}))?\\b").matcher(f);
        if (month.find()) return month.group();
        if (f.matches(".*\\b(?:hom qua|hom wa|bua qua|bua wa|hqua|hqa|h qua|toi qua|sang qua)\\b.*|^qua .*")) return "hôm qua";
        if (f.matches(".*\\bhom kia\\b.*")) return "hôm kia";
        if (f.matches(".*\\b(?:tuan truoc|tuan roi|tuan vua roi)\\b.*")) return "tuần trước";
        if (f.matches(".*\\b(?:tuan nay|may hom nay|may bua nay|may ngay nay)\\b.*")) return "tuần này";
        if (f.matches(".*\\b(?:thang truoc|thang roi|thang vua roi)\\b.*")) return "tháng trước";
        if (f.matches(".*\\bthang\\b.*")) return "tháng này";
        if (f.matches(".*\\b(?:hom nay|bua nay|bua ni|hnay|nay)\\b.*")) return "hôm nay";
        return "";
    }

    public static String compact(String amount) { return amount.replaceAll("\\s+", ""); }

    /** Ngày đã qua trong năm nay, null nếu sai hoặc ở tương lai. */
    public static LocalDate pastDay(String word, LocalDate today) {
        if (word.equals("hom qua") || word.equals("bua qua")) return today.minusDays(1);
        if (word.equals("hom kia")) return today.minusDays(2);
        try {
            String[] p = word.split("/");
            var day = LocalDate.of(today.getYear(), Integer.parseInt(p[1]), Integer.parseInt(p[0]));
            return day.isAfter(today) ? null : day;
        } catch (DateTimeException e) { return null; }
    }

    public static String labels(List<ExpenseConversationService.EntryView> entries) {
        return String.join(", ", entries.stream().map(ExpenseConversationService.EntryView::label).toList());
    }

    public static ExpenseConversationService.EntryView byLabel(List<ExpenseConversationService.EntryView> latest, String key) {
        String k = key.strip();
        if (k.length() < 2) return null;
        var exact = latest.stream().filter(e -> ChatLanguage.fold(e.label()).equals(k)).toList();
        if (exact.isEmpty()) exact = latest.stream().filter(e -> (" " + ChatLanguage.fold(e.label()) + " ").contains(" " + k + " ")).toList();
        return exact.size() == 1 ? exact.getFirst() : null;
    }

    // ------------------------------------------------------------------ ghi tiền

    public static final String THIRD = "(?:hàng xóm|người ta|bạn (?:mình|tôi|tui|cùng lớp|cùng phòng|gái|thân)?|đồng nghiệp|thằng bạn|con bạn|đứa bạn|sếp)";

    public static final Pattern NOT_MINE = Pattern.compile(F
            + "^(?:nghe (?:bảo|nói|đồn|đâu)|thấy (?:bảo|nói)|ước gì|giá như|giá mà|sang năm|năm sau|tuần sau|tháng sau)\\b.*"
            + "|.*\\b(?:bảo|kể|khoe|đồn|nói)(?: là| rằng)? (?:nó|cô ấy|anh ấy|chị ấy|hắn|họ|ổng|bả|cổ|ảnh)\\b.*"
            + "|^(?:nhà )?" + THIRD + "\\b(?!.*\\b(?:cho|tặng|trả|gửi|chuyển|ck|hộ|giúp|giùm|dùm|lì xì|thưởng)\\b).*\\b(?:mua|sắm|tậu|lương|trúng|kiếm|xây|được|bán|ăn)\\b.*"
            + "|.*\\b(?:ghen tị|than nghèo|kinh thật|ghê thật)\\b.*"
            + "|.*\\b(?:tăng|lên|giảm|xuống|sale|hạ)(?: giá)? (?:lên|còn|xuống|tới)\\b.*"
            + "|.*\\b(?:sắp|sẽ) (?:tăng|lên|giảm)\\b.*"
            + "|.*\\b(?:báo giá|niêm yết|rao bán|đang bán|đang sale)\\b.*"
            + "|^(?:tiền|giá|lương|xăng|điện|nước|vàng|phí|học phí)\\b.*\\b(?:lên|xuống|tăng|giảm)(?: (?:còn|tới|thành))? \\d.*"
            + "|.*\\btăng lương\\b.*|^.*\\btiền phạt\\b.*\\blà\\b.*"
            + "|^.*\\b(?:tầm này|dạo này|bây giờ|giờ)\\b.*\\b(?:khoảng|là|tận)\\b (?:\\d).*(?:ấy|đấy|cơ|rồi)?$");

    public static final Pattern NAMED_OTHER = Pattern.compile("^(?:(?:[Tt]hằng|[Cc]on) \\p{L}+|(?:[Cc]hị|[Aa]nh|[Cc]ô|[Cc]hú|[Bb]ác|[Bb]à|[Ôô]ng|[Ee]m) \\p{Lu}\\p{L}*) (?:mới |vừa |đã )?(?:mua|sắm|tậu|lương|trúng|kiếm|xây|được (?:thưởng|tặng|lĩnh|nhận|tăng))\\b(?!.*\\b(?:hộ|giúp|giùm|cho mình|cho tôi)\\b).*");

    public static final Pattern MEASURE = Pattern.compile(F + ".*\\d ?(?:k|nghìn|ngàn) (?:bước|km|cây số|chữ|lượt|view|like|follow|người|calo|gam|điểm)\\b.*");

    public static final Pattern DIALECT_QUESTION = Pattern.compile(F + ".*\\b(?:ăn|mua|tiêu|xài|làm|uống) (?:chi|gì|cái gì) mà (?:hết|tốn|mất|tận).*|.*\\b(?:sao|răng) (?:mà )?(?:hết|tốn|mất|đắt|mắc)\\b.*");

    public static String money(long n) { return String.format(Locale.GERMANY, "%,d đ", n); }

    public static final String ME = "(?:(?:toi|minh|tui|t|to|em|tau|choa|mk) )";

    public static final Pattern HEAD = Pattern.compile(EverydayText.F + "^(?:(?:à mà|ờ thì|ừ thì|thì là|ê|này|ơ|ờ|ừm|à ừ|bot ơi|ad ơi)[, ]+)+");

    public static final Pattern TAIL = Pattern.compile(EverydayText.F + "(?:[, ]+(?:nhé|nha|nhá|nhe|nghen|hen|hí|hè|hỉ|(?-i:hà)|nè|nì|ạ|nhỉ|nhở|vậy|ta|ha|giùm mình|giúp mình|giúp tôi|hộ mình|dùm mình|với|luôn|đi bạn|bot ơi|đó))+$");

    // ------------------------------------------------------------------ sửa lịch

    public static final Pattern DATEISH = Pattern.compile(EverydayText.F + "\\b(?:mai|mốt|kia|nay|thứ|t[2-7]|chủ nhật|cn|tuần|tháng|ngày|rằm|\\d{1,2}/\\d{1,2})\\b");

    public static final Pattern CLOCKISH = Pattern.compile("\\d{1,2}(?:[:hg]| ?giờ| ?gio| rưỡi| ruoi)");

    public static final Pattern PERIODISH = Pattern.compile(EverydayText.F + "\\b(?:sáng|trưa|chiều|tối|đêm|sang|trua|chieu)\\b");

    public static String noun(String part) {
        return part == null ? "" : part.replaceAll("\\b(?:cai|lich|nhac|bao thuc|hen|cuoc|buoi|viec|do|nay|kia|ay|vua roi|vua dat|hoi nay|luc nay|ngay|sang|chieu|toi|mai|hom nay|di|cua minh|cua toi|gio|giup|minh|cho|no|lai|thoi|a|u|uh|len|xuong)\\b", " ")
                .replaceAll("\\s+", " ").strip();
    }

    public static final String HOW_MUCH = "(?:bao nhieu|bao nhiu|nhieu|nhiu|may dong|may tien|may|bn|bnh|the nao)(?: tien| dong)?(?: roi| the| nua| hen| ro)*";

    private EverydayText() {
    }
}
