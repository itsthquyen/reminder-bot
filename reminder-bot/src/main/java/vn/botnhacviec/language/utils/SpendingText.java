package vn.botnhacviec.language.utils;

import vn.botnhacviec.common.constants.DateFormats;
import vn.botnhacviec.common.constants.MoneyLimits;
import vn.botnhacviec.language.constants.SpendingTextMessages;
import vn.botnhacviec.language.constants.SpendingTextPatterns;
import vn.botnhacviec.language.constants.SpendingTextWords;

import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.MatchResult;

public final class SpendingText {
    private SpendingText() {}
    public static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern(DateFormats.DAY);
    public static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern(DateFormats.MONTH);
    public static String normalizeMoney(String text) {
        text = SpendingTextPatterns.QUA_BUA_CHAY_KIEM.matcher(text).replaceFirst(SpendingTextMessages.HOM_QUA);
        // Work only on complete money units. A count such as “2 chai nước” is not a price.
        text=Rewrite.apply(text,
                Rewrite.every(SpendingTextPatterns.TRIEU_TR_CU_RUOI, "$1,5tr"),
                Rewrite.every(SpendingTextPatterns.NGHIN_NGAN_RUOI, "$1,5k"),
                Rewrite.every(SpendingTextPatterns.TRAM_RUOI, "$150k"),
                Rewrite.every(SpendingTextPatterns.CU_DONG_NHA_NHE, "$1tr"),
                Rewrite.every(SpendingTextPatterns.TRAM_NGHIN_NGAN, "$100k"));
        if(SpendingTextPatterns.NO_TRA_LUONG_VAY.matcher(ChatLanguage.fold(text)).matches())
            text=SpendingTextPatterns.CHAI.matcher(text).replaceFirst("$1tr");
        return SpendingTextPatterns.TR.matcher(SpendingTextPatterns.MILLIONS_AND_THOUSANDS.matcher(text).replaceAll(match -> {
                String thousands = match.group(2) != null ? match.group(2) : match.group(3);
                return (Long.parseLong(match.group(1)) * 1000 + Long.parseLong(thousands)) + "k";
            })).replaceAll("$1,$2tr");
    }

    public record Entry(long amount, LocalDate day, String label) {}

    public static String money(long amount) {
        return String.format(Locale.GERMANY, SpendingTextMessages.MONEY_TEXT, amount);
    }

    public static LocalDate day(String f, LocalDate today) {
        var m = SpendingTextPatterns.DATE.matcher(f);
        if (!m.find()) return null;
        LocalDate result = switch (m.group(1).substring(m.group(1).lastIndexOf(' ') + 1)) {
            case SpendingTextWords.NAY -> today;
            case SpendingTextWords.QUA -> today.minusDays(1);
            case SpendingTextWords.KIA -> today.minusDays(2);
            default -> LocalDate.of(m.group(4) == null ? today.getYear() : Integer.parseInt(m.group(4)),
                    Integer.parseInt(m.group(3)), Integer.parseInt(m.group(2)));
        };
        if (m.find()) throw new DateTimeException(SpendingTextMessages.NHIEU_NGAY);
        return result;
    }

    public record DateRange(LocalDate start, LocalDate end) {}

    public static DateRange reportRange(String f, LocalDate today) {
        if (SpendingTextPatterns.TUAN_NAY_TRUOC.matcher(f).matches()) {
            LocalDate monday=today.minusDays(today.getDayOfWeek().getValue()-1);
            return f.contains(SpendingTextWords.TUAN_TRUOC)?new DateRange(monday.minusWeeks(1),monday.minusDays(1)):new DateRange(monday,today);
        }
        var m = SpendingTextPatterns.RANGE.matcher(f);
        if (!m.find()) {
            if (SpendingTextPatterns.TU_NGAY_DEN_HET.matcher(f).matches())
                throw new DateTimeException(SpendingTextMessages.THIEU_MOC_THOI_GIAN);
            return null;
        }
        String left = SpendingTextPatterns.NGAY.matcher(m.group(1)).replaceFirst("");
        String right = SpendingTextPatterns.NGAY.matcher(m.group(2)).replaceFirst("");
        if (SpendingTextPatterns.DATE.matcher(f.substring(0, m.start()) + " " + f.substring(m.end())).find() || m.find())
            throw new DateTimeException(SpendingTextMessages.QUA_NHIEU_NGAY);
        if (SpendingTextPatterns.REPORT_RANGE_PATTERN.matcher(left).matches() && SpendingTextPatterns.REPORT_RANGE_PATTERN_2.matcher(right).matches())
            left += right.substring(right.lastIndexOf('/'));
        if (SpendingTextPatterns.REPORT_RANGE_PATTERN.matcher(right).matches() && SpendingTextPatterns.REPORT_RANGE_PATTERN_2.matcher(left).matches())
            right += left.substring(left.lastIndexOf('/'));
        LocalDate start = day(left, today);
        LocalDate end = day(right, today);
        if (start.isAfter(end)) throw new IllegalArgumentException(SpendingTextMessages.NGAY_BAT_DAU_PHAI_TRUOC);
        return new DateRange(start, end);
    }

    public static YearMonth month(String f, LocalDate today) {
        var m = SpendingTextPatterns.PERIOD.matcher(f);
        if (!m.find()) return null;
        return switch (m.group(1)) {
            case SpendingTextWords.NAY -> YearMonth.from(today);
            case SpendingTextWords.TRUOC -> YearMonth.from(today).minusMonths(1);
            default -> YearMonth.of(m.group(2) == null ? today.getYear() : Integer.parseInt(m.group(2)),
                    Integer.parseInt(m.group(1)));
        };
    }

    public static Entry parse(String text, LocalDate today) {
        String f = ChatLanguage.fold(text);
        LocalDate date = day(f, today);
        var dateMatch = SpendingTextPatterns.DATE.matcher(f);
        if (dateMatch.find()) text = (text.substring(0, dateMatch.start()) + " " + text.substring(dateMatch.end())).strip();
        var prefix = SpendingTextPatterns.PREFIX.matcher(ChatLanguage.fold(text));
        boolean explicit = prefix.find();
        if (explicit) text = text.substring(prefix.end()).strip();
        // Giữ vị trí để tách nhãn từ câu gốc, chỉ che số lượng khi dò tiền.
        String masked = SpendingTextPatterns.COUNT.matcher(PlainTalkDetector.maskMeasuredNumbers(ChatLanguage.fold(text)))
                .replaceAll(match -> " ".repeat(match.group().length()));
        var m = SpendingTextPatterns.MONEY.matcher(masked);
        if (!m.find()) return null;
        // "tiền học tháng 12 cho con 2tr8": số trần không đơn vị chỉ là mô tả khi đã có đúng một số tiền rõ ràng
        var found = m.toMatchResult();
        int clear = clear(found) ? 1 : 0, all = 1;
        while (m.find()) {
            all++;
            if (!clear(m)) continue;
            if (clear++ == 0) found = m.toMatchResult();
        }
        if (all > 1 && clear != 1) throw new IllegalArgumentException(SpendingTextMessages.BAN_TACH_TUNG_SO_TIEN);
        String digits = found.group(1);
        String unit = found.group(2);
        String label = (text.substring(0, found.start()) + " " + text.substring(found.end())).strip().replaceAll("\\s+", " ");
        if (unit == null && !explicit && !label.isEmpty() && !SpendingTextPatterns.PARSE_PATTERN.matcher(digits).matches()) return null;
        if (unit == null && SpendingTextPatterns.PARSE_PATTERN_0.matcher(digits).matches()) return null;
        long amount = parseAmount(digits, unit);
        if (amount <= 0 || amount > MoneyLimits.MAX_AMOUNT || label.length() > SpendingTextWords.MAX_LABEL)
            throw new IllegalArgumentException(SpendingTextMessages.KIEM_TRA_LAI_SO_TIEN);
        if (date != null && date.isAfter(today)) throw new IllegalArgumentException(SpendingTextMessages.NGAY_CHI_TUONG_LAI_MINH);
        return new Entry(amount, date == null ? today : date, cleanLabel(label));
    }

    private static boolean clear(MatchResult m) {
        return m.group(2) != null || SpendingTextPatterns.CLEAR_PATTERN.matcher(m.group(1)).matches();
    }

    public static long parseAmount(String digits, String unit) {
        if (SpendingTextPatterns.PARSE_AMOUNT_PATTERN.matcher(digits).matches()
                && (unit == null || SpendingTextPatterns.DONG_VND.matcher(unit).matches())) digits = digits.replaceAll("[.,]", "");
        else if (SpendingTextPatterns.PARSE_AMOUNT_PATTERN_2.matcher(digits)
                .matches()) throw new IllegalArgumentException(SpendingTextMessages.BAN_GHI_RO_SO_TIEN);
        long factor = switch (unit == null ? "" : unit) {
            case "k", "nghin", "ngan" -> 1000;
            case SpendingTextWords.TR, SpendingTextWords.TRIEU -> 1000000;
            default -> 1;
        };
        if (factor == 1 && (digits.contains(".") || digits.contains(","))) throw new IllegalArgumentException(SpendingTextMessages.GHI_SO_DONG_NGUYEN_VI);
        if (digits.length() > 13) throw new IllegalArgumentException(SpendingTextMessages.SO_TIEN_QUA_LON_BAN);
        return new BigDecimal(digits.replace(',', '.')).multiply(BigDecimal.valueOf(factor)).longValueExact();
    }

    /** Bỏ chủ ngữ ở đầu và tiếng đệm ở cuối tên khoản. */
    public static String cleanLabel(String label) {
        return SpendingTextPatterns.HET_NHE_NHA_ROI.matcher(SpendingTextPatterns.MINH_TOI_TUI_TO.matcher(label).replaceFirst("")).replaceFirst("").strip();
    }
}
