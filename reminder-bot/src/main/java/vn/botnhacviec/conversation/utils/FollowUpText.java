package vn.botnhacviec.conversation.utils;

import vn.botnhacviec.conversation.service.EverydayPhraseService.*;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.MoneyWords;
import vn.botnhacviec.language.utils.TextNormalizer;

import java.time.*;
import java.util.*;
import java.util.regex.Pattern;

public final class FollowUpText {

    public static final String F = "(?iuU)";

    // ------------------------------------------------------------------ từ đệm

    public record Words(Set<String> exact, Set<String> folded) {
        public static Words of(String... lists) {
            var a = new HashSet<String>();
            for (String l : lists) a.addAll(List.of(l.strip().split("\\s+")));
            var b = new HashSet<String>();
            a.forEach(w -> b.add(TextNormalizer.fold(w)));
            return new Words(Set.copyOf(a), Set.copyOf(b));
        }
        public boolean has(String word, boolean plain) { return exact.contains(word) || plain && folded.contains(word); }
    }

    public static final String BASE = "à ạ á ơ ờ ừ ừm ưm uh ừa ok oke okie oki ơi thôi mà đi nhé nha nhá nhen nghen nghe hen hỉ hè hí hề ha ik ie nka nhoa nhỉ bạn b bot má vs với dùm giùm giúp hộ cho mình tôi tui t tớ mk luôn lun "
            + "cơ chứ lận đấy đó vậy nữa nx lại thì là mới ms đúng trúng hơn cái vừa này kia nãy hồi nhầm lộn sai quên ý hẳn xíu tí chút còn và";

    public static final String CHANGE = "để lấy chốt đổi dời chuyển sửa chỉnh set update cập nhật nhích đẩy hoãn lùi lui đặt thành sang qua qa tới đến về lên xuống kéo tính lệnh ghi";

    public static final Words TIME_FILL = Words.of(BASE, CHANGE, "vào lúc giờ lịch cùng cũ vẫn hẹn buổi ngày hôm hộ nhắc báo");

    public static final Words SHIFT_FILL = Words.of(BASE, CHANGE, "vào lịch giờ trễ muộn sớm chậm nới thêm cộng sau trước");

    public static final Words MONEY_FILL = Words.of(BASE, CHANGE, "khoản tiền số hết tổng gõ chính xác thực ra hóa hoá tăng giảm nâng hạ hóa đơn món cả rồi giá chỉ có");

    public static final Words DROP = Words.of(BASE, "hủy huỷ xóa xoá bỏ khỏi đừng gỡ dẹp tắt dừng ngưng không khong ko k hông hem cần lịch nhắc nhở lời kèo note ghi chú lưu khoản sổ ra lặp báo thức đâu giao dịch tính thừa trùng bị rồi đặt giữ");

    public static boolean plain(String s) {
        String low = TextNormalizer.lower(s);
        return low.equals(TextNormalizer.fold(low));
    }

    /** Các từ còn lại sau khi bỏ từ đệm, giữ nguyên thứ tự. */
    public static List<String> left(String text, Words fill, boolean plain) {
        var out = new ArrayList<String>();
        for (String w : TextNormalizer.lower(text).replaceAll("\\bvừa rồi\\b|\\bvua roi\\b", "vừa").replaceAll("lúc nãy|luc nay|hồi nãy|hoi nay", " ").split("[^\\p{L}\\d/#:]+")) {
            if (w.isEmpty() || fill.has(w, plain)) continue;
            out.add(w);
        }
        return out;
    }

    // ------------------------------------------------------------------ giờ và ngày

    public static final String PART = "(?:sáng|trưa|chiều|tối|đêm)";

    public static final Pattern TIMEY = Pattern.compile(F + "(?<![\\p{L}\\d/.,#])(?:"
            + "\\d{1,2}(?:[hg:]\\d{2}|[hg])(?: (?:" + PART + "|sang|trua|chieu|toi|dem)(?![\\p{L}]))?|\\d{1,2} (?:giờ|gio)(?: \\d{1,2}(?: ?(?:phút|phut))?)?(?: (?:rưỡi|ruoi))?(?: (?:" + PART + "|sang|trua|chieu|toi|dem)(?![\\p{L}]))?|\\d{1,2} (?:rưỡi|ruoi)(?: " + PART + ")?"
            + "|(?:thứ|thu) (?:[2-7]|hai|ba|tư|năm|sáu|bảy)(?: (?:tuần|tuan) (?:sau|tới|toi|này|nay))?|t[2-7]|chủ nhật|chu nhat|cn"
            + "|(?:" + PART + " )?(?:ngày mai|ngay mai|ngày kia|ngay kia|ngày mốt|ngay mot|mai|mốt|hôm nay|hom nay)|" + PART + " nay"
            + "|(?:ngày |ngay )?\\d{1,2}/\\d{1,2}(?:/\\d{4})?|(?:ngày|ngay) \\d{1,2}(?: (?:tháng|thang) \\d{1,2})?|\\d{1,2} (?:tháng|thang) \\d{1,2}"
            + "|(?:cuối|cuoi) (?:tuần|tuan)|(?:đầu |dau )?(?:tuần|tuan) (?:sau|tới|toi)|(?:buổi )?" + PART + ")(?![\\p{L}\\d])");

    public static final Pattern CLOCK = Pattern.compile(F + "\\d{1,2}(?:[hg:]| ?giờ| ?gio| rưỡi| ruoi)");

    public static final Pattern DATE = Pattern.compile(F + "(?:thứ|thu) (?:[2-7]|hai|ba|tư|năm|sáu|bảy)|\\bt[2-7]\\b|chủ nhật|chu nhat|\\bcn\\b|mai|mốt|kia|\\bnay\\b|\\d/\\d|ngày \\d|ngay \\d|tháng|thang|tuần|tuan");

    public static final Pattern DURATION = Pattern.compile(F + "(?<![\\p{L}\\d])(?:(nửa|nua|một|mot|\\d{1,3}) ?(tiếng|tieng|giờ|gio|phút|phut|ph|p|ngày|ngay|tuần|tuan)(?: (rưỡi|ruoi))?|(tiếng|tieng)(?= (?:nữa|nua|sau)))(?![\\p{L}\\d])");

    public record Timed(String phrase, String rest) {
        public boolean clock() { return CLOCK.matcher(phrase).find(); }
        public boolean date() { return DATE.matcher(phrase).find(); }
    }

    public static Timed timed(String n) {
        var m = TIMEY.matcher(n);
        var phrase = new StringJoiner(" ");
        var rest = new StringBuilder();
        int end = 0;
        while (m.find()) {
            phrase.add(m.group());
            rest.append(n, end, m.start()).append(' ');
            end = m.end();
        }
        return end == 0 ? null : new Timed(phrase.toString(), rest.append(n.substring(end)).toString());
    }

    public record Span(long minutes, String rest, boolean hours) {}

    public static Span span(String n) {
        var m = DURATION.matcher(n);
        if (!m.find()) return null;
        String rest = n.substring(0, m.start()) + " " + n.substring(m.end());
        if (m.group(4) != null) return new Span(60, rest, false);
        String unit = TextNormalizer.fold(TextNormalizer.lower(m.group(2))), count = TextNormalizer.fold(TextNormalizer.lower(m.group(1)));
        double k = count.equals("nua") ? .5 : count.equals("mot") ? 1 : Integer.parseInt(count);
        if (m.group(3) != null) k += .5;
        return new Span(Math.round(k * (unit.startsWith("p") ? 1 : unit.startsWith("ngay") ? 1440 : unit.startsWith("tuan") ? 10080 : 60)), rest, unit.equals("gio") && !count.equals("nua"));
    }

    public static boolean marked(String raw) {
        return ChatLanguage.fold(raw).matches(".*\\b(?:nham|moi dung|moi trung|co|chu|lon|sai|khong phai|doi|doi lai|sua|y minh|lich|dung ra)\\b.*|^(?:a|ma|u|thoi)\\b.*");
    }

    public static Set<DayOfWeek> days(String f) {
        var out = EnumSet.noneOf(DayOfWeek.class);
        if (f.matches(".*\\bcuoi tuan\\b.*")) out.addAll(List.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY));
        if (f.matches(".*\\bngay (?:thuong|lam viec|trong tuan)\\b.*")) out.addAll(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY));
        var range = Pattern.compile("\\b(?:thu |t)([2-7]|hai|ba|tu|nam|sau|bay) (?:den|toi) (?:thu |t)?([2-7]|hai|ba|tu|nam|sau|bay|chu nhat|cn)\\b").matcher(f);
        if (range.find()) {
            int a = EverydayText.weekday(range.group(1)), b = range.group(2).matches("chu nhat|cn") ? 7 : EverydayText.weekday(range.group(2));
            for (int i = a; i <= b; i++) out.add(DayOfWeek.of(i));
        }
        var one = Pattern.compile("\\b(?:thu |t)([2-7]|hai|ba|tu|nam|sau|bay)\\b|\\b(chu nhat|cn)\\b").matcher(f);
        while (one.find()) out.add(DayOfWeek.of(one.group(2) != null ? 7 : EverydayText.weekday(one.group(1))));
        return out;
    }

    /** "năm triệu rưỡi" không kèm chữ nào về tiền vẫn là tiền khi đang nói về một khoản. */
    public static String spokenMoney(String s) {
        return MoneyWords.expand("chi " + s).replaceFirst("^chi ", "");
    }

    private FollowUpText() {
    }
}
