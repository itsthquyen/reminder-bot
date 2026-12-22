package vn.botnhacviec.language.utils;

import vn.botnhacviec.language.dto.Recurrence;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

/** Đổi cách nói ngày giờ đời thường sang dạng số mà bộ đọc lịch đã hiểu. Không đụng tới nội dung việc. */
public final class TimeWords {
    private TimeWords() {}
    private static final String F = "(?iuU)";
    private static final List<String> DIGITS = List.of("không", "một", "hai", "ba", "bốn", "năm", "sáu", "bảy", "tám", "chín");
    private static final String N = "(?:không|một|mốt|hai|ba|bốn|tư|năm|lăm|nhăm|sáu|bảy|bẩy|tám|chín|mười|mươi)";
    private static final String NUM = "(" + N + "(?: " + N + ")*)(?![\\p{L}\\d])";
    private static final String WD = "(?:(?:thứ|thu) ?(?:[2-7]|hai|ba|tư|năm|sáu|bảy)|t[2-7]|chủ nhật|chu nhat|cn)";
    private static final String CLOCK = "\\d{1,2}(?:[:hg]\\d{0,2}| giờ(?: \\d{1,2}| rưỡi)?)(?: (?:sáng|trưa|chiều|tối|đêm))?(?: (?:nay|mai|mốt|ngày mai|hôm nay))?";
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /** Số 0–99 viết bằng chữ, -1 nếu không phải một số trọn vẹn. */
    public static int number(String words) {
        String[] w = TextNormalizer.lower(words).replace("bẩy", "bảy").strip().split(" ");
        if (w.length == 1) return w[0].equals("mười") ? 10 : w[0].equals("tư") ? 4 : DIGITS.indexOf(w[0]);
        if (w[0].equals("mười") && w.length == 2) {
            int unit = unit(w[1]);
            return unit > 0 ? 10 + unit : -1;
        }
        int tens = DIGITS.indexOf(w[0]);
        if (tens < 2) return -1;
        if (w[1].equals("mươi")) {
            if (w.length == 2) return tens * 10;
            int unit = w.length == 3 ? unit(w[2]) : -1;
            return unit > 0 ? tens * 10 + unit : -1;
        }
        // "ba lăm" = 35, "hai mốt" = 21
        return w.length == 2 && w[1].matches("mốt|tư|lăm|nhăm") ? tens * 10 + unit(w[1]) : -1;
    }

    private static int unit(String word) {
        return switch (word) { case "mốt" -> 1; case "tư" -> 4; case "lăm", "nhăm" -> 5; default -> DIGITS.indexOf(word); };
    }

    /** Lấy phần cuối dài nhất là một số, ví dụ "mười hai bảy" → "mười hai 7". */
    private static String tail(String words) {
        String[] w = words.split(" ");
        for (int i = 0; i < w.length; i++) {
            int n = number(String.join(" ", java.util.Arrays.copyOfRange(w, i, w.length)));
            if (n >= 0) return (i == 0 ? "" : String.join(" ", java.util.Arrays.copyOfRange(w, 0, i)) + " ") + n;
        }
        return words;
    }

    /** Lấy phần đầu dài nhất là một số từ min tới max. */
    private static String head(String words, int min, int max) {
        String[] w = words.split(" ");
        for (int i = w.length; i > 0; i--) {
            int n = number(String.join(" ", java.util.Arrays.copyOfRange(w, 0, i)));
            if (n >= min && n <= max) return n + (i == w.length ? "" : " " + String.join(" ", java.util.Arrays.copyOfRange(w, i, w.length)));
        }
        return words;
    }

    private static String each(String text, String regex, Function<MatchResult, String> change) {
        return Pattern.compile(F + regex).matcher(text).replaceAll(m -> java.util.regex.Matcher.quoteReplacement(change.apply(m)));
    }

    /** Chỉ đổi số viết bằng chữ khi đứng cạnh giờ, phút, ngày, tháng. */
    public static String digits(String text) {
        String s = text;
        s = each(s, "\\b" + NUM + " tháng(?= (?:\\d|" + N + "\\b))(?! (?:một|1) lần| nữa)", m -> tail(m.group(1)) + " tháng");
        s = each(s, "\\b(\\d{1,2}) tháng " + NUM + "(?! lần)", m -> m.group(1) + " tháng " + head(m.group(2), 1, 12));
        s = each(s, "\\b(ngày|mùng|mồng) " + NUM + "(?! lần)", m -> m.group(1) + " " + head(m.group(2), 1, 31));
        s = each(s, "\\b(?<!hàng |hằng |mỗi |cuối |đầu |trong |cả )" + NUM + " (giờ|tiếng|phút|ngày|tuần|rưỡi)\\b", m -> tail(m.group(1)) + " " + m.group(2));
        s = each(s, "\\b(giờ|h) kém " + NUM, m -> m.group(1) + " kém " + head(m.group(2), 1, 59));
        s = each(s, "\\b(\\d{1,2} giờ) " + NUM + "(?! tháng)", m -> m.group(1) + " " + head(m.group(2), 10, 59));
        return s;
    }

    public static String normalize(String raw, LocalDate today) {
        String s = digits(TextNormalizer.nfc(raw).strip().replaceAll("\\s+", " "));
        // Tiếng ngập ngừng và nói lại: "8 giờ tối nay à không 9 giờ tối nay"
        s = s.replaceAll(F + "(?:^|(?<=[ ,]))(?:ờm?|ừm|ậm ừ)[, ]+", "");
        s = s.replaceAll(F + "\\b" + CLOCK + ",? (?:à không|à nhầm|à quên|không phải|nhầm|ý (?:mình |tôi )?là|à)[, ]+(?=" + CLOCK + ")", "");
        s = each(s, "\\b(\\d{1,2})(?: ?(?:giờ|gio|h|g))? ?kém ?(\\d{1,2})(?: ?(?:phút|p))?(?![\\p{L}\\d])", m -> {
            int h = Integer.parseInt(m.group(1)), late = Integer.parseInt(m.group(2));
            if (h < 1 || h > 24 || late < 1 || late > 59) return m.group();
            return (h == 1 ? 12 : h - 1) + "h" + String.format("%02d", 60 - late);
        });
        s = s.replaceAll(F + "\\b(?:tí nữa|lát nữa|chút nữa|tẹo nữa|tí|lát)(?: tầm| khoảng| chừng| độ)? (\\d{1,3}) ?(phút|p|tiếng)(?! ?\\d)(?: nữa)?\\b", "$1 $2 nữa")
                .replaceAll(F + "\\b(?:tí nữa|lát nữa|chút nữa|tẹo nữa|lát)(?= .*\\d)[, ]+", "")
                .replaceAll(F + "\\b(?:tầm|khoảng|chừng|cỡ|độ|đúng|trước) (?=\\d{1,2}(?:h|g|:| giờ| rưỡi))", "")
                .replaceAll("nữa  ?nữa", "nữa");
        s = holidays(s, today);
        s = repeats(s);
        return s.replaceAll(" {2,}", " ").strip();
    }

    // ------------------------------------------------------------------ ngày lễ, âm lịch

    private static final String AL = "(?:âm lịch|âm|al)";
    private static final Pattern YEARLY = Pattern.compile(F + "\\b(?:năm nào cũng|hàng năm|hằng năm|mỗi năm)\\b");
    private static final Pattern MONTHLY = Pattern.compile(F + "\\b(?:hàng tháng|hằng tháng|mỗi tháng|tháng nào cũng)\\b|\\b(?:mỗi|hàng|hằng|cứ)(?: tới| đến)?(?= (?:ngày )?rằm\\b)|(?<=\\brằm )nào cũng\\b");
    private static final Pattern TET = Pattern.compile(F + "\\b(?:(?:mùng|mồng|mung|mong|ngày) )?(\\d{1,2}) (?:tết|tet)\\b");
    private static final Pattern EVE = Pattern.compile(F + "\\b(?:đêm )?giao thừa\\b");
    private static final Pattern RAM = Pattern.compile(F + "\\b(?:ngày )?rằm(?: tháng (giêng|chạp|\\d{1,2}))?(?: (?:tháng )?(?:này|tới|sắp tới))?(?: " + AL + ")?(?![\\p{L}\\d])");
    private static final Pattern NAMED = Pattern.compile(F + "\\b(?:(?:mùng|mồng|ngày) )?(\\d{1,2})(?: tháng)? (chạp|giêng)\\b");
    private static final Pattern DATED = Pattern.compile(F + "\\b(?:(?:mùng|mồng|ngày) )?(\\d{1,2})(?: tháng |/|-)(\\d{1,2}) ?" + AL + "(?![\\p{L}\\d])");
    private static final Pattern FIRST = Pattern.compile(F + "\\b(?:mùng|mồng) (\\d{1,2}) " + AL + "(?![\\p{L}\\d])");

    private record Lunar(int start, int end, int day, int month, Optional<LocalDate> date) {
        String name() {
            return (day == 15 ? "Rằm" : (day <= 10 ? "Mùng " : "Ngày ") + day)
                    + (month == 0 ? "" : " tháng " + (month == 1 ? "Giêng" : month == 12 ? "Chạp" : month)) + " âm lịch";
        }
    }

    private static Lunar lunar(String s, LocalDate today) {
        var m = TET.matcher(s);
        if (m.find()) {
            int day = Integer.parseInt(m.group(1)), month = day <= 15 ? 1 : 12;
            return new Lunar(m.start(), m.end(), day, month, LunarCalendar.next(day, month, today));
        }
        m = EVE.matcher(s);
        if (m.find()) {
            var date = LunarCalendar.next(30, 12, today).or(() -> LunarCalendar.next(29, 12, today));
            return new Lunar(m.start(), m.end(), date.isPresent() && LunarCalendar.next(30, 12, today).isPresent() ? 30 : 29, 12, date);
        }
        m = NAMED.matcher(s);
        if (m.find()) {
            int day = Integer.parseInt(m.group(1)), month = TextNormalizer.lower(m.group(2)).equals("chạp") ? 12 : 1;
            return new Lunar(m.start(), m.end(), day, month, LunarCalendar.next(day, month, today));
        }
        m = DATED.matcher(s);
        if (m.find()) {
            int day = Integer.parseInt(m.group(1)), month = Integer.parseInt(m.group(2));
            return new Lunar(m.start(), m.end(), day, month, LunarCalendar.next(day, month, today));
        }
        m = RAM.matcher(s);
        if (m.find()) {
            String name = m.group(1) == null ? "" : TextNormalizer.lower(m.group(1));
            int month = name.isEmpty() ? 0 : name.equals("giêng") ? 1 : name.equals("chạp") ? 12 : Integer.parseInt(name);
            return new Lunar(m.start(), m.end(), 15, month, month == 0 ? Optional.of(LunarCalendar.nextMonthly(15, today))
                    : LunarCalendar.next(15, month, today));
        }
        m = FIRST.matcher(s);
        if (m.find()) {
            int day = Integer.parseInt(m.group(1));
            return day < 1 || day > 29 ? null : new Lunar(m.start(), m.end(), day, 0, Optional.of(LunarCalendar.nextMonthly(day, today)));
        }
        return null;
    }

    private static String holidays(String s, LocalDate today) {
        s = s.replaceAll(F + "\\b(?:đêm |ngày |dịp |lễ )?(?:noel|nô en|giáng sinh)\\b(?= .*(?:nhắc|\\d))(?!.*\\b\\d{1,2}/\\d)", today.isAfter(LocalDate.of(today.getYear(), 12, 25))
                ? "25/12/" + (today.getYear() + 1) : "25/12/" + today.getYear());
        s = s.replaceAll(F + "(?<!ngày )\\bcuối tháng(?! (?:sau|tới|này|trước|nào|\\d{1,2}(?!\\d|h|g|:| giờ)))\\b", java.time.YearMonth.from(today).atEndOfMonth().format(DAY));
        if (YEARLY.matcher(s).find() || MONTHLY.matcher(s).find()) return s;
        var found = lunar(s, today);
        if (found == null || found.date().isEmpty()) return s;
        return s.substring(0, found.start()) + found.date().get().format(DAY) + s.substring(found.end());
    }

    /** Lặp theo âm lịch: {@code once} là câu cho lần gần nhất, month = 0 nghĩa là mỗi tháng. */
    public record LunarRepeat(int day, int month, String once) {}

    public static Optional<LunarRepeat> lunarRepeat(String raw, LocalDate today) {
        String s = digits(TextNormalizer.nfc(raw));
        boolean yearly = YEARLY.matcher(s).find(), monthly = MONTHLY.matcher(s).find();
        if (yearly == monthly) return Optional.empty();
        s = (yearly ? YEARLY : MONTHLY).matcher(s).replaceAll(" ").replaceAll("\\s+", " ");
        if (twoLunarDays(s)) {
            var both = BOTH_MOONS.matcher(s);
            if (yearly || !both.find()) return Optional.empty();
            LocalDate first = LunarCalendar.onOrAfter(1, 0, today.plusDays(1)), full = LunarCalendar.onOrAfter(15, 0, today.plusDays(1));
            return Optional.of(new LunarRepeat(Recurrence.NEW_AND_FULL_MOON, 0,
                    (s.substring(0, both.start()) + (first.isBefore(full) ? first : full).format(DAY) + s.substring(both.end())).strip()));
        }
        var found = lunar(s, today);
        if (found == null || (found.month() == 0) == yearly) return Optional.empty();
        // Tính từ ngày mai để câu cho một lần không bị coi là đã qua giờ
        var date = LunarCalendar.onOrAfter(found.day(), found.month(), today.plusDays(1));
        return Optional.of(new LunarRepeat(found.day(), found.month(), (s.substring(0, found.start()) + date.format(DAY) + s.substring(found.end())).strip()));
    }

    private static final String ONE = "(?:ngày )?(?:mùng|mồng) 1(?: " + AL + ")?", FULL = "(?:ngày )?rằm(?: " + AL + ")?", AND = " ?(?:,|và|với|cùng|\\+) ?";
    private static final Pattern BOTH_MOONS = Pattern.compile(F + "\\b(?:" + ONE + AND + FULL + "|" + FULL + AND + ONE + ")(?![\\p{L}\\d])");

    private static boolean twoLunarDays(String s) {
        return s.matches(F + ".*(?:mùng|mồng) (?:1|một)\\b.*\\brằm\\b.*|.*\\brằm\\b.*(?:mùng|mồng) (?:1|một)\\b.*");
    }

    /** Câu nói thêm sau khi đặt lịch theo ngày âm. Trống nếu câu không có ngày âm. */
    public static Optional<String> lunarNote(String raw, LocalDate today) {
        if (twoLunarDays(digits(TextNormalizer.nfc(raw)))) return Optional.empty();
        var found = lunar(digits(TextNormalizer.nfc(raw)), today);
        return found == null || found.date().isEmpty() ? Optional.empty()
                : Optional.of("🌙 " + found.name() + " là " + found.date().get().format(DAY) + " dương lịch.");
    }

    // ------------------------------------------------------------------ lặp lại

    private static String repeats(String s) {
        String before;
        do {
            before = s;
            s = s.replaceAll(F + "\\b(" + WD + ") (?:với|cùng|voi) (?=" + WD + "\\b)", "$1, ");
        } while (!before.equals(s));
        s = s.replaceAll(F + "\\b(" + WD + ") (?:tuần|tuan) (?:nào|nao) (?:cũng|cung)\\b", "$1 hàng tuần")
                .replaceAll(F + "\\bnăm nào cũng\\b", "hằng năm")
                .replaceAll(F + "\\b(?:mỗi|hàng|hằng) (sáng|trưa|chiều|tối) (?:trừ|tru) (?:chủ nhật|cn)\\b", "$1 thứ 2,3,4,5,6,7")
                .replaceAll(F + "\\b(?:mỗi|hàng|hằng) (sáng|trưa|chiều|tối) (?:trừ|tru) (?:thứ 7(?: và|,)? (?:chủ nhật|cn)|t7(?: và|,)? cn|cuối tuần)\\b", "$1 thứ 2,3,4,5,6");
        return each(s, "\\b(?:mỗi|cứ) (?:(\\d) )?(?:tiếng|giờ)(?: (?:một|1) lần)?( .*?)? từ (\\d{1,2}) ?(?:h|giờ) (?:sáng )?(?:đến|tới) (\\d{1,2}) ?(?:h|giờ)(?: (chiều|tối))?", m -> {
            int step = m.group(1) == null ? 1 : Integer.parseInt(m.group(1)), a = Integer.parseInt(m.group(3)), b = Integer.parseInt(m.group(4));
            if (m.group(5) != null && b < 12) b += 12;
            if (step < 1 || a >= b || b > 23 || (b - a) / step > 14) return m.group();
            var slots = new java.util.StringJoiner(", ");
            for (int h = a; h <= b; h += step) slots.add(h + "h");
            return "mỗi ngày " + slots + (m.group(2) == null ? "" : m.group(2));
        });
    }

    /** "2 tuần một lần", "cách tuần" kèm một ngày cụ thể. */
    public static final Pattern EVERY_WEEKS = Pattern.compile(F + "\\b(?:cách tuần|(\\d|hai|ba|bốn) tuần (?:một|1) lần)\\b");

    public static int weeks(MatchResult m) {
        if (m.group(1) == null) return 2;
        return m.group(1).matches("\\d") ? Integer.parseInt(m.group(1)) : number(m.group(1));
    }

    // ------------------------------------------------------------------ chốt chặn

    /** Lý do bot chưa nên đặt lịch, hoặc trống nếu không thấy gì bất thường. */
    public static Optional<String> refusal(String raw, LocalDate today) {
        String s = digits(TextNormalizer.nfc(raw).strip());
        var moon = lunar(s, today);
        boolean repeated = YEARLY.matcher(s).find() || MONTHLY.matcher(s).find();
        if (moon != null && repeated && twoLunarDays(s) && lunarRepeat(raw, today).isEmpty())
            return Optional.of("Mình đặt được từng ngày một. Bạn gửi hai câu: “nhắc mùng 1 âm hàng tháng 7h …” và “nhắc rằm hàng tháng 7h …”. Chưa đặt lịch.");
        if (moon != null && repeated && lunarRepeat(raw, today).isEmpty())
            return Optional.of("Bot chưa lặp được kiểu này theo âm lịch. Lần gần nhất: " + moon.name() + (moon.date().isEmpty() ? "" : " là " + moon.date().get().format(DAY))
                    + ". Bạn đặt nhắc từng lần nhé. Chưa đặt lịch.");
        if (moon != null && !repeated && moon.date().isEmpty())
            return Optional.of("Tháng âm này không có ngày " + moon.day() + (moon.month() == 12 ? ", tháng Chạp tới chỉ có 29 ngày. 29 Tết là "
                    + LunarCalendar.next(29, 12, today).map(d -> d.format(DAY)).orElse("?") : "") + ". Bạn chọn ngày khác nhé. Chưa đặt lịch.");
        var months = Pattern.compile(F + "\\b(\\d{1,2}|hai|ba|bốn|sáu) (?:tháng|thang) (?:một|mot|1) (?:lần|lan)\\b").matcher(s);
        if (months.find()) return Optional.of("Bot chưa hỗ trợ lặp “" + months.group() + "”. Bạn đặt nhắc cho ngày gần nhất, hoặc dùng “hàng tháng”. Chưa đặt lịch.");
        var twice = Pattern.compile(F + "\\bngày (\\d{1,2}) (?:với|và|,) (?:ngày )?(\\d{1,2}) (?:hàng|hằng|mỗi) tháng\\b").matcher(s);
        if (twice.find()) return Optional.of("Mình đặt được từng ngày một. Bạn gửi hai câu, một cho ngày " + twice.group(1) + " và một cho ngày " + twice.group(2)
                + " hàng tháng nhé. Chưa đặt lịch.");
        if (s.matches(F + ".*\\b(?:hôm qua|hôm kia|hom qua|tối qua|sáng qua)\\b.*") && s.matches(F + ".*\\d{1,2} ?(?:h|giờ|:).*"))
            return Optional.of("Thời điểm này đã qua rồi. Bạn chọn ngày giờ khác nhé. Chưa đặt lịch.");
        String times = normalize(raw, today);
        if (!Pattern.compile(F + "\\b(?:mỗi|hàng|hằng|cứ|từ|nào cũng|hoặc|hay)\\b").matcher(times).find()) {
            var clocks = Pattern.compile(F + "\\b\\d{1,2}(?:h\\d{0,2}|:\\d{2}| giờ)(?![\\p{L}\\d])").matcher(times);
            int count = 0;
            while (clocks.find()) count++;
            if (count >= 2) return Optional.of("Câu này có " + count + " giờ khác nhau. Mình đặt từng lịch một cho chắc, bạn gửi mỗi giờ một câu nhé. Chưa đặt lịch.");
        }
        if (s.matches(F + ".*\\b(?:mai mốt|bữa nào|hôm nào|khi nào|lúc nào) .*(?:rảnh|tiện).*|.*\\b(?:khi nào|lúc nào|bữa nào) (?:rảnh|tiện).*"))
            return Optional.of("Bạn muốn mình nhắc vào ngày nào, mấy giờ? Chưa đặt lịch.");
        return Optional.empty();
    }

    private static final Pattern LEFTOVER = Pattern.compile(F + "(?:^(?:tháng (?:\\d|" + N + ")|với |rằm|noel|tết nhắc|hôm qua|mỗi |hàng |hằng |kém )"
            + "|\\b" + N + " tháng (?:\\d|" + N + "\\b)|\\bnào cũng\\b|\\b(?:hàng|hằng) (?:tuần|tháng|năm)\\b|\\bcách tuần\\b|\\btháng một lần\\b|\\btuần một lần\\b"
            + "|\\b(?:giờ|h) kém\\b|\\bkém (?:\\d|" + N + "\\b)|\\blúc " + N + "\\b)");

    /** Phần chỉ thời gian còn sót trong nội dung sau khi đọc: dấu hiệu bot đã hiểu thiếu. */
    public static Optional<String> leftover(String content) {
        var m = LEFTOVER.matcher(TextNormalizer.nfc(content));
        return m.find() ? Optional.of(m.group().strip()) : Optional.empty();
    }
}
