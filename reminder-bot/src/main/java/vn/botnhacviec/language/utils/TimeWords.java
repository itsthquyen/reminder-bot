package vn.botnhacviec.language.utils;

import vn.botnhacviec.language.constants.NumberWords;
import vn.botnhacviec.common.constants.DateFormats;
import vn.botnhacviec.language.constants.TimeWordsMessages;
import vn.botnhacviec.language.constants.TimeWordsPatterns;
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
    private static final List<String> DIGITS = List.of(TimeWordsMessages.KHONG, TimeWordsMessages.MOT, "hai", "ba", TimeWordsMessages.BON,
            TimeWordsMessages.NAM, TimeWordsMessages.SAU, TimeWordsMessages.BAY, TimeWordsMessages.TAM, TimeWordsMessages.CHIN);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern(DateFormats.DAY);

    /** Số 0–99 viết bằng chữ, -1 nếu không phải một số trọn vẹn. */
    public static int number(String words) {
        String[] w = TextNormalizer.lower(words).replace(TimeWordsMessages.BAY_2, TimeWordsMessages.BAY).strip().split(" ");
        if (w.length == 1) return w[0].equals(TimeWordsMessages.MUOI) ? 10 : w[0].equals(TimeWordsMessages.TU) ? 4 : DIGITS.indexOf(w[0]);
        if (w[0].equals(TimeWordsMessages.MUOI) && w.length == 2) {
            int unit = unit(w[1]);
            return unit > 0 ? 10 + unit : -1;
        }
        int tens = DIGITS.indexOf(w[0]);
        if (tens < 2) return -1;
        if (w[1].equals(TimeWordsMessages.MUOI_2)) {
            if (w.length == 2) return tens * 10;
            int unit = w.length == 3 ? unit(w[2]) : -1;
            return unit > 0 ? tens * 10 + unit : -1;
        }
        // "ba lăm" = 35, "hai mốt" = 21
        return w.length == 2 && TimeWordsPatterns.MOT_TU_LAM_NHAM.matcher(w[1]).matches() ? tens * 10 + unit(w[1]) : -1;
    }

    private static int unit(String word) {
        return NumberWords.unit(word);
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
        return Pattern.compile(TimeWordsPatterns.F + regex).matcher(text).replaceAll(m -> java.util.regex.Matcher.quoteReplacement(change.apply(m)));
    }

    /** Chỉ đổi số viết bằng chữ khi đứng cạnh giờ, phút, ngày, tháng. */
    public static String digits(String text) {
        String s = text;
        s = each(s, TimeWordsMessages.THANG_MOT_1_LAN_NUA.formatted(TimeWordsPatterns.NUM, TimeWordsPatterns.N),
                m -> TimeWordsMessages.THANG.formatted(tail(m.group(1))));
        s = each(s, TimeWordsMessages.DIGITS_TEXT_1_2_THANG_LAN.formatted(TimeWordsPatterns.NUM),
                m -> TimeWordsMessages.THANG_2.formatted(m.group(1), head(m.group(2), 1, 12)));
        s = each(s, TimeWordsMessages.NGAY_MUNG_MONG_LAN.formatted(TimeWordsPatterns.NUM), m -> m.group(1) + " " + head(m.group(2), 1, 31));
        s = each(s, TimeWordsMessages.HANG_MOI_CUOI_DAU_TRONG.formatted(TimeWordsPatterns.NUM), m -> tail(m.group(1)) + " " + m.group(2));
        s = each(s, TimeWordsMessages.GIO_KEM.formatted(TimeWordsPatterns.NUM), m -> TimeWordsMessages.KEM.formatted(m.group(1), head(m.group(2), 1, 59)));
        s = each(s, TimeWordsMessages.DIGITS_TEXT_1_2_GIO_THANG.formatted(TimeWordsPatterns.NUM), m -> m.group(1) + " " + head(m.group(2), 10, 59));
        return s;
    }

    public static String normalize(String raw, LocalDate today) {
        String s = digits(TextNormalizer.nfc(raw).strip().replaceAll("\\s+", " "));
        // Tiếng ngập ngừng và nói lại: "8 giờ tối nay à không 9 giờ tối nay"
        s = TimeWordsPatterns.OM_UM_AM.matcher(s).replaceAll("");
        s = TimeWordsPatterns.KHONG_NHAM_QUEN_PHAI.matcher(s).replaceAll("");
        s = each(s, TimeWordsMessages.NORMALIZE_TEXT_1_2_GIO_KEM_PHUT, m -> {
            int h = Integer.parseInt(m.group(1)), late = Integer.parseInt(m.group(2));
            if (h < 1 || h > 24 || late < 1 || late > 59) return m.group();
            return (h == 1 ? 12 : h - 1) + "h" + String.format("%02d", 60 - late);
        });
        s = Rewrite.apply(s,
                Rewrite.every(TimeWordsPatterns.TI_NUA_LAT_CHUT_2, TimeWordsMessages.NORMALIZE_TEXT_1_2_NUA),
                Rewrite.every(TimeWordsPatterns.TI_NUA_LAT_CHUT, ""),
                Rewrite.every(TimeWordsPatterns.TAM_KHOANG_CHUNG_CO, ""),
                Rewrite.every(TimeWordsPatterns.NUA, TimeWordsMessages.NUA));
        s = holidays(s, today);
        s = repeats(s);
        return TimeWordsPatterns.NORMALIZE_PATTERN_2.matcher(s).replaceAll(" ").strip();
    }

    private record Lunar(int start, int end, int day, int month, Optional<LocalDate> date) {
        String name() {
            return TimeWordsMessages.AM_LICH.formatted((day == 15 ? TimeWordsMessages.RAM : (day <= 10 ? TimeWordsMessages.MUNG : TimeWordsMessages.NGAY) + day)
                    + (month == 0 ? "" : TimeWordsMessages.THANG_3.formatted((month == 1 ? TimeWordsMessages.GIENG : month == 12
                            ? TimeWordsMessages.CHAP : month))));
        }
    }

    private static Lunar lunar(String s, LocalDate today) {
        var m = TimeWordsPatterns.TET.matcher(s);
        if (m.find()) {
            int day = Integer.parseInt(m.group(1)), month = day <= 15 ? 1 : 12;
            return new Lunar(m.start(), m.end(), day, month, LunarCalendar.next(day, month, today));
        }
        m = TimeWordsPatterns.EVE.matcher(s);
        if (m.find()) {
            var date = LunarCalendar.next(30, 12, today).or(() -> LunarCalendar.next(29, 12, today));
            return new Lunar(m.start(), m.end(), date.isPresent() && LunarCalendar.next(30, 12, today).isPresent() ? 30 : 29, 12, date);
        }
        m = TimeWordsPatterns.NAMED.matcher(s);
        if (m.find()) {
            int day = Integer.parseInt(m.group(1)), month = TextNormalizer.lower(m.group(2)).equals(TimeWordsMessages.CHAP_2) ? 12 : 1;
            return new Lunar(m.start(), m.end(), day, month, LunarCalendar.next(day, month, today));
        }
        m = TimeWordsPatterns.DATED.matcher(s);
        if (m.find()) {
            int day = Integer.parseInt(m.group(1)), month = Integer.parseInt(m.group(2));
            return new Lunar(m.start(), m.end(), day, month, LunarCalendar.next(day, month, today));
        }
        m = TimeWordsPatterns.RAM.matcher(s);
        // “19h thứ 2 cúng rằm”: đã nói ngày thì “cúng rằm” là tên việc
        if (m.find() && !(m.group(1) == null && TimeWordsPatterns.SOLAR_DAY.matcher(s).find() && !TimeWordsPatterns.MONTHLY.matcher(s).find())) {
            String name = m.group(1) == null ? "" : TextNormalizer.lower(m.group(1));
            int month = name.isEmpty() ? 0 : name.equals(TimeWordsMessages.GIENG_2) ? 1 : name.equals(TimeWordsMessages.CHAP_2) ? 12 : Integer.parseInt(name);
            return new Lunar(m.start(), m.end(), 15, month, month == 0 ? Optional.of(LunarCalendar.nextMonthly(15, today))
                    : LunarCalendar.next(15, month, today));
        }
        m = TimeWordsPatterns.FIRST.matcher(s);
        if (m.find()) {
            int day = Integer.parseInt(m.group(1));
            return day < 1 || day > 29 ? null : new Lunar(m.start(), m.end(), day, 0, Optional.of(LunarCalendar.nextMonthly(day, today)));
        }
        return null;
    }

    private static String holidays(String s, LocalDate today) {
        s = TimeWordsPatterns.DEM_NGAY_DIP_LE.matcher(s).replaceAll(today.isAfter(LocalDate.of(today.getYear(), 12, 25))
                ? "25/12/" + (today.getYear() + 1) : "25/12/" + today.getYear());
        s = TimeWordsPatterns.NGAY_CUOI_THANG_SAU.matcher(s).replaceAll(java.time.YearMonth.from(today).atEndOfMonth().format(DAY));
        if (TimeWordsPatterns.YEARLY.matcher(s).find() || TimeWordsPatterns.MONTHLY.matcher(s).find()) return s;
        var found = lunar(s, today);
        if (found == null || found.date().isEmpty()) return s;
        return s.substring(0, found.start()) + found.date().get().format(DAY) + s.substring(found.end());
    }

    /** Lặp theo âm lịch: {@code once} là câu cho lần gần nhất, month = 0 nghĩa là mỗi tháng. */
    public record LunarRepeat(int day, int month, String once) {}

    public static Optional<LunarRepeat> lunarRepeat(String raw, LocalDate today) {
        String s = digits(TextNormalizer.nfc(raw));
        boolean yearly = TimeWordsPatterns.YEARLY.matcher(s).find(), monthly = TimeWordsPatterns.MONTHLY.matcher(s).find();
        if (yearly == monthly) return Optional.empty();
        s = (yearly ? TimeWordsPatterns.YEARLY : TimeWordsPatterns.MONTHLY).matcher(s).replaceAll(" ").replaceAll("\\s+", " ");
        if (twoLunarDays(s)) {
            var both = TimeWordsPatterns.BOTH_MOONS.matcher(s);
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

    private static boolean twoLunarDays(String s) {
        return TimeWordsPatterns.MUNG_MONG_1_MOT.matcher(s).matches();
    }

    /** Câu nói thêm sau khi đặt lịch theo ngày âm. Trống nếu câu không có ngày âm. */
    public static Optional<String> lunarNote(String raw, LocalDate today) {
        if (twoLunarDays(digits(TextNormalizer.nfc(raw)))) return Optional.empty();
        var found = lunar(digits(TextNormalizer.nfc(raw)), today);
        return found == null || found.date().isEmpty() ? Optional.empty()
                : Optional.of(TimeWordsMessages.LA_DUONG_LICH.formatted(found.name(), found.date().get().format(DAY)));
    }

    // ------------------------------------------------------------------ lặp lại

    private static String repeats(String s) {
        String before;
        do {
            before = s;
            s = TimeWordsPatterns.VOI_CUNG.matcher(s).replaceAll("$1, ");
        } while (!before.equals(s));
        s = Rewrite.apply(s,
                Rewrite.every(TimeWordsPatterns.TUAN_NAO_CUNG, TimeWordsMessages.REPEATS_TEXT_1_HANG_TUAN),
                Rewrite.every(TimeWordsPatterns.NAM_NAO_CUNG, TimeWordsMessages.HANG_NAM),
                Rewrite.every(TimeWordsPatterns.MOI_HANG_SANG_TRUA_2, TimeWordsMessages.REPEATS_TEXT_1_THU_2_3_4),
                Rewrite.every(TimeWordsPatterns.MOI_HANG_SANG_TRUA, TimeWordsMessages.REPEATS_TEXT_1_THU_2_3_4_2));
        return each(s, TimeWordsMessages.MOI_CU_TIENG_GIO_MOT, m -> {
            int step = m.group(1) == null ? 1 : Integer.parseInt(m.group(1)), a = Integer.parseInt(m.group(3)), b = Integer.parseInt(m.group(4));
            if (m.group(5) != null && b < 12) b += 12;
            if (step < 1 || a >= b || b > 23 || (b - a) / step > 14) return m.group();
            var slots = new java.util.StringJoiner(", ");
            for (int h = a; h <= b; h += step) slots.add(h + "h");
            return TimeWordsMessages.MOI_NGAY.formatted(slots, (m.group(2) == null ? "" : m.group(2)));
        });
    }

    public static int weeks(MatchResult m) {
        if (m.group(1) == null) return 2;
        return m.group(1).matches("\\d") ? Integer.parseInt(m.group(1)) : number(m.group(1));
    }

    // ------------------------------------------------------------------ chốt chặn

    /** Lý do bot chưa nên đặt lịch, hoặc trống nếu không thấy gì bất thường. */
    public static Optional<String> refusal(String raw, LocalDate today) {
        String s = digits(TextNormalizer.nfc(raw).strip());
        var moon = lunar(s, today);
        boolean repeated = TimeWordsPatterns.YEARLY.matcher(s).find() || TimeWordsPatterns.MONTHLY.matcher(s).find();
        if (moon != null && repeated && twoLunarDays(s) && lunarRepeat(raw, today).isEmpty())
            return Optional.of(TimeWordsMessages.MINH_DAT_DUOC_TUNG_NGAY);
        if (moon != null && repeated && lunarRepeat(raw, today).isEmpty())
            return Optional.of(TimeWordsMessages.BOT_CHUA_LAP_DUOC_KIEU.formatted(moon.name(),
                    (moon.date().isEmpty() ? "" : TimeWordsMessages.LA.formatted(moon.date().get().format(DAY)))));
        if (moon != null && !repeated && moon.date().isEmpty())
            return Optional.of(TimeWordsMessages.THANG_AM_NAY_KHONG_CO.formatted(moon.day(),
                    (moon.month() == 12 ? TimeWordsMessages.THANG_CHAP_TOI_CHI_CO.formatted(LunarCalendar.next(29, 12, today)
                    .map(d -> d.format(DAY)).orElse("?")) : "")));
        var months = TimeWordsPatterns.HAI_BA_BON_SAU.matcher(s);
        if (months.find()) return Optional.of(TimeWordsMessages.BOT_CHUA_HO_TRO_LAP.formatted(months.group()));
        var twice = TimeWordsPatterns.NGAY_VOI_VA_HANG.matcher(s);
        if (twice.find()) return Optional.of(TimeWordsMessages.MINH_DAT_DUOC_TUNG_NGAY_2.formatted(twice.group(1), twice.group(2)));
        if (TimeWordsPatterns.HOM_QUA_KIA_TOI.matcher(s).matches() && TimeWordsPatterns.GIO.matcher(s).matches())
            return Optional.of(TimeWordsMessages.THOI_DIEM_NAY_DA_QUA);
        String times = normalize(raw, today);
        if (!TimeWordsPatterns.MOI_HANG_CU_TU.matcher(times).find()) {
            var clocks = TimeWordsPatterns.GIO_2.matcher(times);
            int count = 0;
            while (clocks.find()) count++;
            if (count >= 2) return Optional.of(TimeWordsMessages.CAU_NAY_CO_GIO_KHAC.formatted(count));
        }
        if (TimeWordsPatterns.MAI_MOT_BUA_NAO.matcher(s).matches())
            return Optional.of(TimeWordsMessages.BAN_MUON_MINH_NHAC_VAO);
        return Optional.empty();
    }

    /** Phần chỉ thời gian còn sót trong nội dung sau khi đọc: dấu hiệu bot đã hiểu thiếu. */
    public static Optional<String> leftover(String content) {
        var m = TimeWordsPatterns.LEFTOVER.matcher(TextNormalizer.nfc(content));
        return m.find() ? Optional.of(m.group().strip()) : Optional.empty();
    }
}
