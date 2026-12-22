package vn.botnhacviec.expense.utils;

import vn.botnhacviec.conversation.utils.PlainTalkDetector;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.Pattern;

public final class SpendingText {
    private SpendingText() {}
    public static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    public static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MM/yyyy");
    public static final Pattern DATE = Pattern.compile("(?<!\\S)((?:(?:sang|trua|chieu|toi|dem) )?hom (?:nay|qua|kia)|(?:sang|trua|chieu|toi|dem) (?:nay|qua)|(?:ngay )?(\\d{1,2})/(\\d{1,2})(?:/(\\d{4}))?)(?!\\S)");
    public static final Pattern PERIOD = Pattern.compile("\\bthang (nay|truoc|\\d{1,2})(?:/(\\d{4}))?(?![\\d/])");
    private static final Pattern MILLIONS_AND_THOUSANDS = Pattern.compile(
            "(?iuU)\\b(\\d{1,6}) *(?:tr|trieu|triệu) *(?:(\\d{1,3}) *(?:k|nghin|ngan|nghìn|ngàn)|(\\d{3}))(?: *(?:dong|đồng|vnd|đ|d|₫))?\\b");
    public static String normalizeMoney(String text) {
        text = text.replaceFirst("(?iuU)^(?:qua|bữa qua|bua qua) (?=chạy |chay |kiếm |kiem |thu |lương |luong )", "hôm qua ");
        // Work only on complete money units. A count such as “2 chai nước” is not a price.
        text=text.replaceAll("(?iuU)\\b(\\d{1,6}) *(?:triệu|trieu|tr|củ) +(?:rưỡi|ruoi)\\b","$1,5tr")
                .replaceAll("(?iuU)\\b(\\d{1,6}) *(?:nghìn|ngàn|nghin|ngan|k) +(?:rưỡi|ruoi)\\b","$1,5k")
                .replaceAll("(?iuU)\\b([1-9]\\d{0,4}) *(?:trăm|tram) +(?:rưỡi|ruoi)\\b","$150k")
                .replaceAll("(?iuU)\\b(\\d{1,6}(?:[.,]\\d{1,2})?) *củ(?=\\s*(?:đồng|nha|nhé|[.!?]|$))","$1tr")
                .replaceAll("(?iuU)\\b(\\d{1,6}) *trăm *(?:nghìn|ngàn|k)\\b","$100k");
        if(ChatLanguage.fold(text).matches(".*\\b(?:no|tra|luong|vay|thuong)\\b.*\\d+ chai[.!?]*$"))
            text=text.replaceFirst("(?iuU)\\b(\\d{1,6}) +chai(?=[.!?]*$)","$1tr");
        return MILLIONS_AND_THOUSANDS.matcher(text).replaceAll(match -> {
                String thousands = match.group(2) != null ? match.group(2) : match.group(3);
                return (Long.parseLong(match.group(1)) * 1000 + Long.parseLong(thousands)) + "k";
            }).replaceAll("(?iuU)\\b(\\d+)tr(\\d{1,2})\\b", "$1,$2tr");
    }

    public static final Pattern MONEY = Pattern.compile("(?<![\\p{L}\\d.,+/-])"
            + "(\\d{1,3}(?:\\.\\d{3})+|\\d{1,3}(?:,\\d{3})+|\\d+(?:[.,]\\d{1,2})?)"
            + "(?:\\s*(trieu|tr|nghin|ngan|k|dong|vnd|d|₫)(?:\\s*(?:dong|vnd|d|₫))?)?(?![\\p{L}\\d/]|[.,]\\d)");
    private static final Pattern COUNT = Pattern.compile("\\b\\d{1,3}\\s*(?:to|bat|dia|ly|coc|chai|lon|suat|phan|cai|goi|hop|bich|tui|qua|kg|lit|ve|dem|nguoi|chiec|cu|banh|o banh|lan|cuoc|don|chuyen|km|tieng|buoi|ca|job|bai|san pham)\\b");
    public static final Pattern PREFIX = Pattern.compile("^(?:toi |minh |tui |t )?(?:vua |da |moi )?(?:chi tieu|chi|tieu|ton|het|tra(?! (?:sua|da|dao|chanh|tac|quat)\\b)|mat)(?:\\s+het)?(?:\\s*:\\s*|\\s+)");
    public static final Pattern REPORT = Pattern.compile("\\b(?:chi tieu|da chi|da tieu|tieu het|tong chi|bao cao chi|tong hop chi|chuyen nay|ca chuyen|chuyen vua roi|chuyen #\\d+|so chi tieu|khoan chi|tieu bao nhieu|chi bao nhieu|het bao nhieu)\\b");
    public record Entry(long amount, LocalDate day, String label) {}

    public static String money(long amount) {
        return String.format(Locale.GERMANY, "%,d đ", amount);
    }

    public static LocalDate day(String f, LocalDate today) {
        var m = DATE.matcher(f);
        if (!m.find()) return null;
        LocalDate result = switch (m.group(1).substring(m.group(1).lastIndexOf(' ') + 1)) {
            case "nay" -> today;
            case "qua" -> today.minusDays(1);
            case "kia" -> today.minusDays(2);
            default -> LocalDate.of(m.group(4) == null ? today.getYear() : Integer.parseInt(m.group(4)),
                    Integer.parseInt(m.group(3)), Integer.parseInt(m.group(2)));
        };
        if (m.find()) throw new DateTimeException("Nhiều ngày");
        return result;
    }

    private static final String ENDPOINT = "(?:ngay )?(?:\\d{1,2}/\\d{1,2}(?:/\\d{4})?|hom (?:nay|qua|kia))";
    private static final Pattern RANGE = Pattern.compile("(?<!\\S)(?:tu )?(" + ENDPOINT
            + ")(?: (?:den|toi) (?:het )?|\\s*[-–—]\\s*)(" + ENDPOINT + ")(?=[\\s,.:;?!]|$)");
    public record DateRange(LocalDate start, LocalDate end) {}

    public static DateRange reportRange(String f, LocalDate today) {
        if (f.matches(".*\\btuan (nay|truoc)\\b.*")) {
            LocalDate monday=today.minusDays(today.getDayOfWeek().getValue()-1);
            return f.contains("tuan truoc")?new DateRange(monday.minusWeeks(1),monday.minusDays(1)):new DateRange(monday,today);
        }
        var m = RANGE.matcher(f);
        if (!m.find()) {
            if (f.matches(".*\\b(?:tu (?:ngay )?\\d+/\\d+.*\\bden|den (?:het )?(?:ngay )?\\d+/\\d+)\\b.*"))
                throw new DateTimeException("Thiếu mốc thời gian");
            return null;
        }
        String left = m.group(1).replaceFirst("^ngay ", "");
        String right = m.group(2).replaceFirst("^ngay ", "");
        if (DATE.matcher(f.substring(0, m.start()) + " " + f.substring(m.end())).find() || m.find())
            throw new DateTimeException("Quá nhiều ngày");
        if (left.matches("\\d+/\\d+") && right.matches("\\d+/\\d+/\\d{4}"))
            left += right.substring(right.lastIndexOf('/'));
        if (right.matches("\\d+/\\d+") && left.matches("\\d+/\\d+/\\d{4}"))
            right += left.substring(left.lastIndexOf('/'));
        LocalDate start = day(left, today);
        LocalDate end = day(right, today);
        if (start.isAfter(end)) throw new IllegalArgumentException("Ngày bắt đầu phải trước hoặc trùng ngày kết thúc. Bạn kiểm tra lại hai mốc nhé.");
        return new DateRange(start, end);
    }

    public static YearMonth month(String f, LocalDate today) {
        var m = PERIOD.matcher(f);
        if (!m.find()) return null;
        return switch (m.group(1)) {
            case "nay" -> YearMonth.from(today);
            case "truoc" -> YearMonth.from(today).minusMonths(1);
            default -> YearMonth.of(m.group(2) == null ? today.getYear() : Integer.parseInt(m.group(2)),
                    Integer.parseInt(m.group(1)));
        };
    }

    public static Entry parse(String text, LocalDate today) {
        String f = ChatLanguage.fold(text);
        LocalDate date = day(f, today);
        var dateMatch = DATE.matcher(f);
        if (dateMatch.find()) text = (text.substring(0, dateMatch.start()) + " " + text.substring(dateMatch.end())).strip();
        var prefix = PREFIX.matcher(ChatLanguage.fold(text));
        boolean explicit = prefix.find();
        if (explicit) text = text.substring(prefix.end()).strip();
        // Giữ vị trí để tách nhãn từ câu gốc, chỉ che số lượng khi dò tiền.
        String masked = COUNT.matcher(PlainTalkDetector.maskMeasuredNumbers(ChatLanguage.fold(text))).replaceAll(match -> " ".repeat(match.group().length()));
        var m = MONEY.matcher(masked);
        if (!m.find()) return null;
        // "tiền học tháng 12 cho con 2tr8": số trần không đơn vị chỉ là mô tả khi đã có đúng một số tiền rõ ràng
        var found = m.toMatchResult();
        int clear = clear(found) ? 1 : 0, all = 1;
        while (m.find()) {
            all++;
            if (!clear(m)) continue;
            if (clear++ == 0) found = m.toMatchResult();
        }
        if (all > 1 && clear != 1) throw new IllegalArgumentException("Bạn tách từng số tiền bằng cách xuống dòng hoặc nối bằng “và” nhé.");
        String digits = found.group(1);
        String unit = found.group(2);
        String label = (text.substring(0, found.start()) + " " + text.substring(found.end())).strip().replaceAll("\\s+", " ");
        if (unit == null && !explicit && !label.isEmpty() && !digits.matches(".*[.,].*|[1-9]\\d{3,7}")) return null;
        if (unit == null && digits.matches("0\\d+|\\d{9,}")) return null;
        long amount = parseAmount(digits, unit);
        if (amount <= 0 || amount > 999_999_999_999L || label.length() > 250)
            throw new IllegalArgumentException("Kiểm tra lại số tiền và mô tả tối đa 250 ký tự nhé.");
        if (date != null && date.isAfter(today)) throw new IllegalArgumentException("Ngày chi ở tương lai. Mình chưa ghi khoản này.");
        return new Entry(amount, date == null ? today : date, MoneyIntent.cleanLabel(label));
    }

    private static boolean clear(java.util.regex.MatchResult m) {
        return m.group(2) != null || m.group(1).matches("[1-9]\\d{3,7}|\\d{1,3}(?:[.,]\\d{3})+");
    }

    public static long parseAmount(String digits, String unit) {
        if (digits.matches("\\d{1,3}([.,]\\d{3})+") && (unit == null || unit.matches("dong|d|vnd|₫"))) digits = digits.replaceAll("[.,]", "");
        else if (digits.matches(".*[.,].*[.,].*")) throw new IllegalArgumentException("Bạn ghi rõ số tiền bằng đồng nhé.");
        long factor = switch (unit == null ? "" : unit) {
            case "k", "nghin", "ngan" -> 1000;
            case "tr", "trieu" -> 1000000;
            default -> 1;
        };
        if (factor == 1 && (digits.contains(".") || digits.contains(","))) throw new IllegalArgumentException("Ghi số đồng nguyên, ví dụ 25.000đ hoặc 25k.");
        if (digits.length() > 13) throw new IllegalArgumentException("Số tiền quá lớn. Bạn kiểm tra lại nhé.");
        return new BigDecimal(digits.replace(',', '.')).multiply(BigDecimal.valueOf(factor)).longValueExact();
    }
}
