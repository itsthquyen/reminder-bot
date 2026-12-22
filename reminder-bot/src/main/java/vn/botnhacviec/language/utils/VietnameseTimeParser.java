package vn.botnhacviec.language.utils;

import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.dto.Recurrence;

import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Đọc câu tiếng Việt tự nhiên thành thời điểm nhắc việc.
 * <p>
 * Ví dụ: "mai 8h nộp bài", "thứ 6 tuần sau 14h30 thi", "30 phút nữa gọi mẹ",
 * "mỗi thứ 2, 4, 6 lúc 18h học tiếng Anh", "thi 20/12 8h nhắc trước 1 ngày".
 * <p>
 * Cách làm: dò mẫu trên chuỗi đã bỏ dấu (để hiểu cả khi người dùng gõ không dấu), đánh dấu
 * các đoạn đã dùng, phần còn lại của chuỗi gốc chính là nội dung việc.
 * Với từ dễ nhầm khi bỏ dấu (tối/tôi, mốt/một, sáng/sang, mỗi/mới), nếu người dùng gõ CÓ dấu
 * thì bắt buộc phải đúng dấu.
 * <p>
 * Lớp này không giữ trạng thái, dùng chung được cho nhiều luồng.
 */
public class VietnameseTimeParser {

    // Ranh giới từ: trước/sau không phải chữ hoặc số
    private static final String B = "(?<![\\p{L}\\d])";
    private static final String E = "(?![\\p{L}\\d])";
    private static final String PERIOD = "(sang|trua|chieu|toi|dem|khuya)";

    private static final String WD = "(?:thu\\s*([2-7])|thu\\s+(hai|ba|tu|nam|sau|bay)|t([2-7])|(chu\\s*nhat|cn))";
    private static final Pattern WD_TOKEN = Pattern.compile(B + WD + E);
    private static final Pattern WD_NEXT = Pattern.compile(
            "(?:\\s*[,&/\\-]\\s*|\\s+va\\s+|\\s+)(?:" + B + WD + E + "|" + B + "([2-7])(?!\\d|:|\\s*(?:gio|h|g)(?![\\p{L}]))" + E + "|(?<=[ ,])(?:(hai|ba|tu|nam|sau|bay))"+E+")");

    private static final Pattern REMIND_BEFORE_1 = Pattern.compile(B + "nhac\\s+truoc\\s+(\\d{1,3})\\s*(phut|p|tieng|gio|h|ngay|tuan)" + E);
    private static final Pattern REMIND_BEFORE_2 = Pattern.compile(B + "truoc\\s+(\\d{1,3})\\s*(phut|tieng|ngay|tuan)" + E);

    private static final Pattern REL_SAU = Pattern.compile(B + "sau\\s+(\\d{1,3})\\s*(phut|p|tieng|gio|h|ngay|tuan|thang)(\\s+ruoi)?(?:\\s+nua)?" + E);
    private static final Pattern REL_COMBINED = Pattern.compile(B+"(sau )?(\\d{1,3}) *(?:tieng|gio|h) *(\\d{1,2}) *(?:phut|p)?( nua|nua)?"+E);
    private static final Pattern INTERVAL = Pattern.compile(B+"(?:cu|moi|cach) (\\d{1,4}) *(phut|p|tieng|gio|h|ngay|tuan)(?: (?:mot lan|1 lan))?"+E);
    private static final Pattern YEARLY = Pattern.compile(B+"(?:moi|hang) nam(?: vao)?"+E);
    private static final Pattern START_ON = Pattern.compile(B+"(?:bat dau |ke )?tu (?:ngay )?(mai|hom nay|ngay kia|\\d{1,2}/\\d{1,2}(?:/\\d{4})?)"+E);
    private static final Pattern REL_NUA = Pattern.compile(B + "(\\d{1,3})\\s*(phut|p|tieng|gio|h|ngay|tuan|thang)(\\s+ruoi)?\\s+nua" + E);
    private static final Pattern REL_HALF = Pattern.compile(B + "(?:sau\\s+nua\\s+(?:tieng|gio)(?:\\s+nua)?|nua\\s+(?:tieng|gio)\\s+nua)" + E);

    private static final Pattern MONTHLY_1 = Pattern.compile(B + "ngay\\s+(\\d{1,2})\\s+(hang|moi)\\s+thang" + E);
    private static final Pattern MONTHLY_2 = Pattern.compile(B + "(hang|moi)\\s+thang(?:\\s+vao)?\\s+ngay\\s+(\\d{1,2})" + E);
    private static final Pattern MONTHLY_3 = Pattern.compile(B + "(hang|moi)\\s+thang" + E);
    private static final Pattern DAILY = Pattern.compile(B + "(?:(hang|moi)\\s+ngay|ngay\\s+nao\\s+cung|(hang|moi)\\s+(?:buoi\\s+)?" + PERIOD + ")" + E);
    private static final Pattern WEEKLY_ALONE = Pattern.compile(B + "(hang|moi)\\s+tuan" + E);
    private static final Pattern WEEKLY_PREFIX = Pattern.compile(B + "(?:vao\\s+)?(moi|cac)\\s+$");
    private static final Pattern WEEKLY_SUFFIX = Pattern.compile("\\s+(hang|moi)\\s+tuan" + E);

    private static final Pattern DATE_TEXT = Pattern.compile(B + "(?:ngay\\s+)?(\\d{1,2})\\s+thang\\s+(\\d{1,2})(?:\\s+nam\\s+(\\d{4}))?" + E);
    private static final Pattern DATE_SLASH = Pattern.compile(B + "(?:ngay\\s+)?(\\d{1,2})\\s*[/\\-]\\s*(\\d{1,2})(?:\\s*[/\\-]\\s*(\\d{4}|\\d{2}))?" + E);
    private static final Pattern DAY_ONLY = Pattern.compile(B + "ngay\\s+(\\d{1,2})" + E);
    private static final Pattern WD_MODIFIER = Pattern.compile("\\s+(tuan\\s+sau\\s+nua|tuan\\s+sau|tuan\\s+toi|tuan\\s+nay|nay)" + E);
    private static final Pattern DAY_WORD = Pattern.compile(
            B + "(?:(?:buoi\\s+)?" + PERIOD + "\\s+)?(hom\\s+nay|bua\\s+nay|ngay\\s+mai|ngay\\s+kia|mai|mot|nay)" + E);
    private static final Pattern WEEKEND = Pattern.compile(B + "cuoi\\s+tuan(?:\\s+(nay|sau|toi))?" + E);
    private static final Pattern NEXT_WEEK = Pattern.compile(B + "tuan\\s+(sau|toi)" + E);

    private static final Pattern TIME_KEM = Pattern.compile(B + "(\\d{1,2})\\s*(?:gio|h|g)\\s*kem\\s*(\\d{1,2})(?:\\s*(?:phut|p))?" + E);
    private static final Pattern TIME_RUOI = Pattern.compile(B + "(\\d{1,2})\\s*(?:gio|h|g)\\s*ruoi" + E);
    private static final Pattern TIME_COLON = Pattern.compile(B + "(\\d{1,2}):(\\d{2})" + E);
    private static final Pattern TIME_HM = Pattern.compile(B + "(\\d{1,2})\\s*(?:gio|h|g)(?:\\s*(\\d{1,2})(?:\\s*(?:phut|p))?)?" + E);
    private static final Pattern TIME_LUC = Pattern.compile(B + "luc\\s+(\\d{1,2})" + E);
    private static final String SLOT = "(\\d{1,2})(?:h|g| gio|:)(\\d{1,2})?(?: "+PERIOD+")?";
    private static final Pattern SLOT_LIST = Pattern.compile(B+SLOT+"(?: *(?:,|va|&) *"+SLOT+")+"+E);
    private static final Pattern SLOT_ITEM = Pattern.compile(SLOT);
    private static final Pattern PERIOD_AFTER = Pattern.compile("\\s*(?:buoi\\s+)?" + PERIOD + E);
    private static final Pattern PERIOD_BEFORE = Pattern.compile(B + "(?:buoi\\s+)?" + PERIOD + "(?:\\s+luc)?\\s*$");
    private static final Pattern PERIOD_ALONE = Pattern.compile(B + "(?:buoi\\s+)?" + PERIOD + E);

    private static final Pattern WORD = Pattern.compile("\\s*(\\p{L}+)");

    /** Dạng có dấu đúng của các từ dễ nhầm (khi người dùng gõ có dấu). */
    private static final Map<String, List<String>> ACCENTED = Map.of(
            "sang", List.of("sáng"),
            "trua", List.of("trưa"),
            "chieu", List.of("chiều"),
            "toi", List.of("tối"),
            "dem", List.of("đêm"),
            "khuya", List.of("khuya"),
            "moi", List.of("mỗi"),
            "cac", List.of("các"),
            "mot", List.of("mốt"),
            "hang", List.of("hàng", "hằng"));

    /** Từ mở đầu câu kiểu "nhắc tôi…", "nhớ giùm mình…" (khóa = không dấu, giá trị = dạng có dấu hợp lệ). */
    private static final Map<String, List<String>> PREFIX_FIRST = Map.of(
            "nhac", List.of("nhắc"),
            "nho", List.of("nhớ"));
    private static final Map<String, List<String>> PREFIX_NEXT = Map.of(
            "nho", List.of("nhở", "nhớ"),
            "toi", List.of("tôi"),
            "minh", List.of("mình"),
            "giup", List.of("giúp"),
            "gium", List.of("giùm"),
            "ho", List.of("hộ"),
            "tui", List.of("tui"),
            "em", List.of("em"),
            "voi", List.of("với"));

    private static final List<String> LEADING_FILLER = List.of(
            "nhắc nhở", "nhắc", "nhac nho", "nhac", "nhớ", "nho", "giúp", "giup", "hộ", "ho",
            "tôi", "toi", "mình", "minh", "tui", "lúc", "luc", "là", "la", "để", "de", "rằng", "rang", "nhé", "nhe", "nha");
    private static final List<String> TRAILING_FILLER = List.of(
            "vào lúc", "vao luc", "lúc", "luc", "vào", "vao", "nhé", "nhe", "nha", "nhá", "nhen", "và", "va");

    public enum Period {
        SANG(LocalTime.of(8, 0)), TRUA(LocalTime.of(12, 0)), CHIEU(LocalTime.of(14, 0)),
        TOI(LocalTime.of(20, 0)), DEM(LocalTime.of(22, 0));

        public final LocalTime defaultTime;

        Period(LocalTime t) {
            this.defaultTime = t;
        }

        public static Period of(String folded) {
            return switch (folded) {
                case "sang" -> SANG;
                case "trua" -> TRUA;
                case "chieu" -> CHIEU;
                case "toi" -> TOI;
                case "dem", "khuya" -> DEM;
                default -> null;
            };
        }
    }

    /** Đọc câu với thời điểm hiện tại {@code now} (giờ địa phương người dùng). */
    public ParseResult parse(String input, LocalDateTime now) {
        if (input == null || input.isBlank()) {
            return ParseResult.fail(ParseResult.Error.NO_TIME, "");
        }
        now = now.truncatedTo(ChronoUnit.MINUTES);
        LocalDate today = now.toLocalDate();
        var lunar = TimeWords.lunarRepeat(input, today).orElse(null);
        if (lunar != null) {
            ParseResult first = parse(lunar.once(), now);
            if (!first.ok() || first.recurrence() != null) return first.ok() ? ParseResult.fail(ParseResult.Error.INVALID, first.content()) : first;
            var rule = Recurrence.lunar(lunar.day(), lunar.month(), first.eventAt().toLocalTime());
            return new ParseResult(rule.nextAfter(now), rule, first.remindBefore(), first.content(), first.timeDefaulted(), null);
        }
        var weeks = TimeWords.EVERY_WEEKS.matcher(TextNormalizer.nfc(input));
        if (weeks.find()) {
            // "cách tuần thứ 6": lần đầu theo ngày trong câu, sau đó cách đúng số tuần
            String rest = (input.substring(0, weeks.start()) + " " + input.substring(weeks.end())).replaceAll("(?iuU)\\b(?:mỗi|hàng tuần|hằng tuần|vào)\\b", " ").replaceAll("\\s+", " ").strip();
            ParseResult first = parse(rest, now);
            if (first.ok() && first.recurrence() == null && Pattern.compile("(?iuU)\\b(?:thứ|t[2-7]|chủ nhật|cn|mai|mốt|hôm nay|ngày)\\b").matcher(rest).find())
                return new ParseResult(first.eventAt(), Recurrence.interval(first.eventAt(), TimeWords.weeks(weeks.toMatchResult()) * 10080),
                        first.remindBefore(), first.content(), first.timeDefaulted(), null);
        }
        Ctx c = new Ctx(ReminderLanguage.normalize(input,today));

        markFillerPrefix(c);

        // 1. Nhắc trước
        Duration before = null;
        MatchResult m = c.find(REMIND_BEFORE_1, x -> true);
        if (m == null) {
            m = c.find(REMIND_BEFORE_2, x -> true);
        }
        if (m != null) {
            before = toDuration(Integer.parseInt(m.group(1)), m.group(2));
            c.use(m);
        }

        int interval=0;
        LocalDate starts=null;
        java.time.MonthDay annual=null;
        m=c.find(INTERVAL, x -> true);
        if(m!=null) {
            interval=Math.toIntExact(toDuration(Integer.parseInt(m.group(1)),m.group(2)).toMinutes());
            if(interval<=0 || before!=null && before.toMinutes()>=interval) return invalid(c);
            c.use(m);
        }
        m=c.find(YEARLY,x->!c.accented || c.lower.substring(x.start(),x.end()).matches("(?:hàng|hằng|mỗi) năm.*"));
        if(m!=null) {
            c.use(m);
            var md=c.find(DATE_SLASH,x->true);
            if(md==null) md=c.find(DATE_TEXT,x->true);
            if(md==null || md.group(3)!=null || interval>0) return invalid(c);
            try {
                annual=java.time.MonthDay.of(Integer.parseInt(md.group(2)), Integer.parseInt(md.group(1)));
            } catch (DateTimeException ex) { return invalid(c); }
            c.use(md);
        }
        m=c.find(START_ON,x->true);
        if(m!=null) {
            String[] parts=m.group(1).split("/");
            starts=switch(m.group(1)) {
                case "mai" -> today.plusDays(1);
                case "hom nay" -> today;
                case "ngay kia" -> today.plusDays(2);
                default -> safeDate(parts.length==3?Integer.parseInt(parts[2]):today.getYear(),
                        Integer.parseInt(parts[1]),Integer.parseInt(parts[0]));
            };
            if(starts==null) return invalid(c);
            if(parts.length==2 && starts.isBefore(today)) starts=starts.plusYears(1);
            c.use(m);
        }

        // 2. Khoảng thời gian tương đối: "30 phút nữa", "sau 3 ngày"
        LocalDateTime exact = null;
        LocalDate date = null;
        boolean weekdayImplicit = false;
        m=c.find(REL_COMBINED, x->x.group(1)!=null ? relativeAfter(c,x) : x.group(4)!=null);
        if (m!=null) {
            int minutes=Integer.parseInt(m.group(3));
            if(minutes>=60) return invalid(c);
            exact=now.plusHours(Integer.parseInt(m.group(2))).plusMinutes(minutes);
            c.use(m);
        } else if ((m = c.find(REL_HALF, x -> true)) != null) {
            exact = now.plusMinutes(30);
            c.use(m);
        } else {
            m = c.find(REL_SAU, x -> relativeAfter(c,x));
            if (m == null) {
                m = c.find(REL_NUA, x -> true);
            }
            if (m != null) {
                int n = Integer.parseInt(m.group(1));
                String unit = m.group(2);
                boolean half = m.group(3) != null;
                switch (unit) {
                    case "phut", "p" -> exact = now.plusMinutes(n);
                    case "tieng", "gio", "h" -> exact = now.plusHours(n).plusMinutes(half ? 30 : 0);
                    case "ngay" -> date = today.plusDays(n);
                    case "tuan" -> date = today.plusWeeks(n);
                    case "thang" -> date = today.plusMonths(n);
                    default -> { }
                }
                c.use(m);
            }
        }

        // 3. Lặp lại
        Recurrence.Freq freq = interval>0 ? Recurrence.Freq.INTERVAL : annual!=null ? Recurrence.Freq.YEARLY : null;
        if(exact!=null && (freq!=null || !exact.isAfter(now))) return invalid(c);
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        int monthDay = 0;
        Period period = null;

        if (exact == null && freq == null) {
            m = c.find(MONTHLY_1, x -> c.accentOk(x, 2));
            if (m != null) {
                monthDay = Integer.parseInt(m.group(1));
            } else {
                m = c.find(MONTHLY_2, x -> c.accentOk(x, 1));
                if (m != null) {
                    monthDay = Integer.parseInt(m.group(2));
                }
            }
            if (m!=null && (monthDay<1 || monthDay>31)) return invalid(c);
            if (m != null) {
                freq = Recurrence.Freq.MONTHLY;
                c.use(m);
            } else {
                monthDay = 0;
                m = c.find(MONTHLY_3, x -> c.accentOk(x, 1));
                if (m != null) {
                    freq = Recurrence.Freq.MONTHLY;
                    monthDay = today.getDayOfMonth();
                    c.use(m);
                }
            }

            if (freq == null) {
                m = c.find(DAILY, x -> c.accentOk(x, 1) && c.accentOk(x, 2) && c.accentOk(x, 3));
                if (m != null) {
                    freq = Recurrence.Freq.DAILY;
                    if (m.group(3) != null) {
                        period = Period.of(m.group(3));
                    }
                    c.use(m);
                }
            }

            if (freq == null) {
                WeekdayList list = findWeekdayList(c);
                if (list != null) {
                    boolean recurring = list.days.size() > 1;
                    int start = list.start;
                    int end = list.end;
                    Matcher pre = WEEKLY_PREFIX.matcher(c.folded).region(0, start)
                            .useTransparentBounds(true).useAnchoringBounds(true);
                    if (pre.find() && c.isFree(pre.start(), start) && c.accentOk(pre.toMatchResult(), 1)) {
                        recurring = true;
                        start = pre.start();
                    }
                    Matcher suf = WEEKLY_SUFFIX.matcher(c.folded).region(end, c.folded.length())
                            .useTransparentBounds(true);
                    if (suf.lookingAt() && c.isFree(end, suf.end()) && c.accentOk(suf.toMatchResult(), 1)) {
                        recurring = true;
                        end = suf.end();
                    }
                    if (recurring) {
                        freq = Recurrence.Freq.WEEKLY;
                        days.addAll(list.days);
                        c.use(start, end);
                    }
                }
            }
            if (freq == null) {
                m = c.find(WEEKLY_ALONE, x -> c.accentOk(x, 1));
                if (m != null) {
                    freq = Recurrence.Freq.WEEKLY;
                    days.add(today.getDayOfWeek());
                    c.use(m);
                }
            }
        }

        if(starts!=null && freq==null && date==null) date=starts;
        // 4. Ngày cụ thể
        if (exact == null && freq == null && date == null) {
            m = c.find(DATE_TEXT, x -> true);
            if (m == null) {
                m = c.find(DATE_SLASH, x -> true);
            }
            if (m != null) {
                int d = Integer.parseInt(m.group(1));
                int mo = Integer.parseInt(m.group(2));
                Integer y = m.group(3) == null ? null : Integer.parseInt(m.group(3));
                if (y != null && y < 100) {
                    y += 2000;
                }
                LocalDate candidate = safeDate(y == null ? today.getYear() : y, mo, d);
                if (candidate==null && y==null && mo==2 && d==29) {
                    for(int i=1;i<=8 && candidate==null;i++) candidate=safeDate(today.getYear()+i,mo,d);
                }
                if(candidate==null) return invalid(c);
                if (candidate != null) {
                    if (y == null && candidate.isBefore(today)) {
                        for(int i=1;i<=8;i++) {
                            candidate=safeDate(today.getYear()+i,mo,d);
                            if(candidate!=null) break;
                        }
                    }
                    date = candidate;
                    c.use(m);
                }
            }
        }
        if (exact == null && freq == null && date == null) {
            m = c.find(DAY_ONLY, x -> true);
            if (m != null) {
                int d = Integer.parseInt(m.group(1));
                if(d==0 || d>31) return invalid(c);
                LocalDate candidate = null;
                YearMonth ym = YearMonth.from(today);
                for (int i = 0; i < 12 && candidate == null; i++) {
                    YearMonth cur = ym.plusMonths(i);
                    if (d >= 1 && d <= cur.lengthOfMonth()) {
                        LocalDate x = cur.atDay(d);
                        if (!x.isBefore(today)) {
                            candidate = x;
                        }
                    }
                }
                if (candidate != null) {
                    date = candidate;
                    c.use(m);
                }
            }
        }

        // 5. Thứ trong tuần (một ngày)
        if (exact == null && freq == null && date == null) {
            m = c.find(WD_TOKEN, x -> weekdayAccentOk(c, x.start(), x.end()));
            if (m != null) {
                DayOfWeek dow = weekday(m, 0);
                int end = m.end();
                Matcher mod = WD_MODIFIER.matcher(c.folded).region(end, c.folded.length()).useTransparentBounds(true);
                String modifier = null;
                if (mod.lookingAt() && c.isFree(end, mod.end())) {
                    modifier = mod.group(1).replaceAll("\\s+", " ");
                    end = mod.end();
                }
                LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                int offset = dow.getValue() - 1;
                if (modifier == null) {
                    date = today.with(TemporalAdjusters.nextOrSame(dow));
                    weekdayImplicit = true;
                } else {
                    switch (modifier) {
                        case "tuan sau", "tuan toi" -> date = monday.plusWeeks(1).plusDays(offset);
                        case "tuan sau nua" -> date = monday.plusWeeks(2).plusDays(offset);
                        case "tuan nay", "nay" -> date = monday.plusDays(offset);
                        default -> { }
                    }
                }
                c.use(m.start(), end);
            }
        }

        // 6. hôm nay / mai / ngày kia / mốt / tối nay …
        if (exact == null && freq == null && date == null) {
            m = c.find(DAY_WORD, x -> {
                String word = x.group(2).replaceAll("\\s+", " ");
                if (word.equals("mai") && c.original.startsWith("Mai",x.start(2))
                        && c.folded.substring(0,x.start(2)).matches("(?s).*\\b(?:goi|cho|gap|chi|ban|co|em|don|voi|cua)\\s+$")) return false;
                if (x.group(1) != null && !c.accentOk(x, 1)) {
                    return false;
                }
                if (word.equals("nay")) {
                    return x.group(1) != null;
                }
                if (word.equals("mot")) {
                    return c.accented ? c.accentOk(x, 2) : x.group(1) != null;
                }
                return true;
            });
            if (m != null) {
                String word = m.group(2).replaceAll("\\s+", " ");
                date = switch (word) {
                    case "hom nay", "bua nay", "nay" -> today;
                    case "ngay mai", "mai" -> today.plusDays(1);
                    default -> today.plusDays(2); // ngày kia, mốt
                };
                if (m.group(1) != null) {
                    period = Period.of(m.group(1));
                }
                c.use(m);
            }
        }

        // 7. cuối tuần / tuần sau
        if (exact == null && freq == null && date == null) {
            m = c.find(WEEKEND, x -> true);
            if (m != null) {
                LocalDate sat = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));
                if (today.getDayOfWeek() == DayOfWeek.SUNDAY) {
                    sat = today; // đang Chủ nhật: "cuối tuần" = hôm nay
                }
                date = m.group(1) != null && !m.group(1).equals("nay") ? sat.plusWeeks(1) : sat;
                c.use(m);
            } else {
                m = c.find(NEXT_WEEK, x -> true);
                if (m != null) {
                    date = today.plusWeeks(1);
                    c.use(m);
                }
            }
        }

        // 8. Giờ
        List<LocalTime> slots=new java.util.ArrayList<>();
        m=c.find(SLOT_LIST,x->true);
        if(m!=null) {
            if(freq!=Recurrence.Freq.DAILY || period!=null) return invalid(c);
            var items=SLOT_ITEM.matcher(m.group());
            while(items.find()) {
                String minutes=items.group(2)==null?"0":items.group(2);
                if(!validHm(items.group(1),minutes)) return invalid(c);
                int h=adjust(Integer.parseInt(items.group(1)),items.group(3)==null?null:Period.of(items.group(3)))[0];
                slots.add(LocalTime.of(h,Integer.parseInt(minutes)));
            }
            c.use(m);
        }
        int hour = -1;
        int minute = 0;
        if (exact == null) {
            MatchResult t;
            if ((t = c.find(TIME_KEM, x -> validHm(x.group(1), x.group(2)))) != null) {
                int h = Integer.parseInt(t.group(1));
                int k = Integer.parseInt(t.group(2));
                hour = (h + 23) % 24;
                minute = 60 - k;
                if (k == 0) {
                    hour = h;
                    minute = 0;
                }
            } else if ((t = c.find(TIME_RUOI, x -> validHm(x.group(1), "0"))) != null) {
                hour = Integer.parseInt(t.group(1));
                minute = 30;
            } else if ((t = c.find(TIME_COLON, x -> validHm(x.group(1), x.group(2)))) != null) {
                hour = Integer.parseInt(t.group(1));
                minute = Integer.parseInt(t.group(2));
            } else if ((t = c.find(TIME_HM, x -> validHm(x.group(1), x.group(2) == null ? "0" : x.group(2)))) != null) {
                hour = Integer.parseInt(t.group(1));
                minute = t.group(2) == null ? 0 : Integer.parseInt(t.group(2));
            } else if ((t = c.find(TIME_LUC, x -> validHm(x.group(1), "0"))) != null) {
                hour = Integer.parseInt(t.group(1));
            }
            if (t != null) {
                c.use(t);
                Period adjacent = adjacentPeriod(c, t.start(), t.end());
                if (period == null) period = adjacent;
            }
        }

        // 9. Buổi đứng riêng ("chiều thứ 6 3h") — chỉ khi gõ có dấu để tránh nhầm "sang"/"tôi"
        if (period == null && c.accented && exact == null) {
            MatchResult p = c.find(PERIOD_ALONE, x -> c.accentOk(x, 1)
                    && !c.folded.substring(0,x.start(1)).matches("(?s).*\\b(?:an|bua|com|do an|suat an)\\s+$"));
            if (p != null) {
                period = Period.of(p.group(1));
                c.use(p);
            }
        }

        String content = c.content();
        if (c.find(TIME_HM,x->true)!=null || c.find(TIME_COLON,x->true)!=null ||
                c.find(INTERVAL,x->true)!=null || freq!=null && ChatLanguage.fold(content)
                    .matches(".*\\b(?:tru thu|tru chu nhat|den het|cho den|am lich|lich am)\\b.*")) return invalid(c);
        if(!slots.isEmpty()) {
            var rule=Recurrence.dailyAt(slots);
            if(rule.encode().length()>100 || hour>=0) return invalid(c);
            var boundary=starts!=null && starts.isAfter(today)?starts.atStartOfDay().minusMinutes(1):now;
            return new ParseResult(rule.nextAfter(boundary),rule,before,content,false,null);
        }

        // ===== Ghép kết quả =====
        if (exact != null) {
            return new ParseResult(exact, null, before, content, false, null);
        }

        boolean defaulted = false;
        int dayShift = 0;
        LocalTime time;
        if (hour >= 0) {
            int[] adj = adjust(hour, period);
            hour = adj[0];
            dayShift = adj[1];
            time = LocalTime.of(hour, minute);
        } else if (period != null) {
            time = period.defaultTime;
            defaulted = true;
        } else {
            time = LocalTime.of(8, 0);
            defaulted = true;
        }

        if (freq != null) {
            LocalDateTime boundary=starts!=null && starts.isAfter(today) ? starts.atStartOfDay().minusMinutes(1) : now;
            Recurrence rec;
            if (interval>0) {
                LocalDateTime first;
                if (hour<0 && period==null && starts==null) {
                    first=now.plusMinutes(interval);
                    defaulted=false;
                } else if(starts!=null) first=starts.atTime(time);
                else if(interval>=1440 && interval%1440==0) first=today.plusDays(interval/1440).atTime(time);
                else first=today.atTime(time);
                rec=Recurrence.interval(first,interval);
            } else if (annual!=null) rec=Recurrence.yearly(annual,time);
            else rec = new Recurrence(freq, days, monthDay, time);
            return new ParseResult(rec.nextAfter(boundary), rec, before, content, defaulted, null);
        }

        if (date == null) {
            if (hour < 0 && period == null) {
                return ParseResult.fail(ParseResult.Error.NO_TIME, content);
            }
            LocalDateTime cand = today.atTime(time).plusDays(dayShift);
            if (!cand.isAfter(now)) {
                cand = cand.plusDays(1);
            }
            return new ParseResult(cand, null, before, content, defaulted, null);
        }

        LocalDateTime event = date.atTime(time).plusDays(dayShift);
        if (!event.isAfter(now)) {
            if (weekdayImplicit) {
                event = event.plusWeeks(1);
            } else {
                return ParseResult.fail(ParseResult.Error.PAST, content);
            }
        }
        return new ParseResult(event, null, before, content, defaulted, null);
    }

    // ------------------------------------------------------------------ helpers

    private static ParseResult invalid(Ctx c) {
        return ParseResult.fail(ParseResult.Error.INVALID,c.original);
    }

    private static boolean relativeAfter(Ctx c, MatchResult m) {
        return c.lower.startsWith("sau",m.start()) &&
                !c.lower.substring(0,m.start()).matches("(?s).*\\b(?:tuần|tuan|thứ|thu|tháng|thang|năm)\\s+$");
    }

    /** Bỏ qua "nhắc tôi", "nhớ giùm mình"… ở đầu câu (để "tôi" không bị hiểu thành "tối"). */
    private static void markFillerPrefix(Ctx c) {
        Matcher w = WORD.matcher(c.folded);
        int pos = 0;
        int end = -1;
        boolean first = true;
        while (w.find(pos) && w.start() == pos) {
            String word = w.group(1);
            String original = c.lower.substring(w.start(1), w.end(1));
            List<String> forms = first ? PREFIX_FIRST.get(word) : PREFIX_NEXT.get(word);
            boolean ok = forms != null && (!c.accented || forms.contains(original));
            if (!ok) {
                break;
            }
            first = false;
            end = w.end();
            pos = w.end();
        }
        if (end > 0) {
            c.use(0, end);
        }
    }

    private record WeekdayList(int start, int end, Set<DayOfWeek> days) {
    }

    private static WeekdayList findWeekdayList(Ctx c) {
        MatchResult first = c.find(WD_TOKEN, x -> weekdayAccentOk(c, x.start(), x.end()));
        if (first == null) {
            return null;
        }
        Set<DayOfWeek> days = EnumSet.of(weekday(first, 0));
        int end = first.end();
        Matcher next = WD_NEXT.matcher(c.folded).useTransparentBounds(true);
        while (end < c.folded.length()) {
            next.region(end, c.folded.length());
            if (!next.lookingAt() || !c.isFree(end, next.end()) || !weekdayAccentOk(c, end, next.end())) {
                break;
            }
            if (next.group(6) != null) {
                if (!next.group().matches("(?s).*[,/&-].*|.*\\bva\\b.*")) break;
                days.add(DayOfWeek.of(List.of("hai","ba","tu","nam","sau","bay").indexOf(next.group(6))+1));
            } else if (next.group(5) != null) {
                days.add(DayOfWeek.of(Integer.parseInt(next.group(5)) - 1));
            } else {
                days.add(weekday(next.toMatchResult(), 0));
            }
            end = next.end();
        }
        return new WeekdayList(first.start(), end, days);
    }

    /**
     * Khi gõ có dấu: "thu" phải là "thứ" (không phải "thử", "thư"), "chu nhat" phải là "chủ nhật".
     */
    private static boolean weekdayAccentOk(Ctx c, int s, int e) {
        if (!c.accented) {
            return true;
        }
        for (int i = s; i < e; i++) {
            boolean boundary = i == 0 || !Character.isLetterOrDigit(c.folded.charAt(i - 1));
            if (!boundary) {
                continue;
            }
            if (c.folded.startsWith("thu", i) && !c.lower.startsWith("thứ", i)) {
                return false;
            }
            if (c.folded.startsWith("chu", i) && !c.lower.startsWith("chủ", i)) {
                return false;
            }
        }
        return true;
    }

    /** Đọc thứ từ nhóm (offset+1..offset+4) của mẫu {@link #WD}. */
    private static DayOfWeek weekday(MatchResult m, int offset) {
        if (m.group(offset + 1) != null) {
            return DayOfWeek.of(Integer.parseInt(m.group(offset + 1)) - 1);
        }
        if (m.group(offset + 2) != null) {
            return switch (m.group(offset + 2)) {
                case "hai" -> DayOfWeek.MONDAY;
                case "ba" -> DayOfWeek.TUESDAY;
                case "tu" -> DayOfWeek.WEDNESDAY;
                case "nam" -> DayOfWeek.THURSDAY;
                case "sau" -> DayOfWeek.FRIDAY;
                default -> DayOfWeek.SATURDAY;
            };
        }
        if (m.group(offset + 3) != null) {
            return DayOfWeek.of(Integer.parseInt(m.group(offset + 3)) - 1);
        }
        return DayOfWeek.SUNDAY;
    }

    private static Period adjacentPeriod(Ctx c, int start, int end) {
        Matcher after = PERIOD_AFTER.matcher(c.folded).region(end, c.folded.length()).useTransparentBounds(true);
        if (after.lookingAt() && c.isFree(end, after.end()) && c.accentOk(after.toMatchResult(), 1)) {
            c.use(end, after.end());
            return Period.of(after.group(1));
        }
        Matcher bef = PERIOD_BEFORE.matcher(c.folded).region(0, start)
                .useTransparentBounds(true).useAnchoringBounds(true);
        if (bef.find() && c.isFree(bef.start(), start) && c.accentOk(bef.toMatchResult(), 1)) {
            if (!c.folded.substring(0,bef.start(1)).matches("(?s).*\\b(?:an|bua|com|do an|suat an)\\s+$"))
                c.use(bef.start(), start);
            return Period.of(bef.group(1));
        }
        return null;
    }

    /** Đổi giờ theo buổi. Trả về {giờ, số ngày cộng thêm}. */
    public static int[] adjust(int h, Period p) {
        int shift = 0;
        if (p == null) {
            if (h >= 1 && h <= 5) {
                h += 12; // "3h họp" thường là 15h
            }
        } else {
            switch (p) {
                case SANG -> {
                    if (h == 12) {
                        h = 0;
                    }
                }
                case TRUA -> {
                    if (h >= 1 && h <= 4) {
                        h += 12;
                    }
                }
                case CHIEU -> {
                    if (h >= 1 && h <= 11) {
                        h += 12;
                    }
                }
                case TOI -> {
                    if (h >= 5 && h <= 11) {
                        h += 12;
                    } else if (h == 12) {
                        h = 0;
                        shift = 1;
                    }
                }
                case DEM -> {
                    if (h >= 7 && h <= 11) {
                        h += 12;
                    } else if (h == 12) {
                        h = 0;
                        shift = 1;
                    }
                }
            }
        }
        return new int[]{h, shift};
    }

    private static boolean validHm(String h, String m) {
        int hh = Integer.parseInt(h);
        int mm = Integer.parseInt(m);
        return hh >= 0 && hh <= 23 && mm >= 0 && mm <= 59;
    }

    private static Duration toDuration(int n, String unit) {
        return switch (unit) {
            case "phut", "p" -> Duration.ofMinutes(n);
            case "tieng", "gio", "h" -> Duration.ofHours(n);
            case "ngay" -> Duration.ofDays(n);
            case "tuan" -> Duration.ofDays(7L * n);
            default -> throw new IllegalArgumentException(unit);
        };
    }

    private static LocalDate safeDate(int y, int m, int d) {
        try {
            return LocalDate.of(y, m, d);
        } catch (DateTimeException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ Ctx

    /** Trạng thái khi đọc một câu: 3 phiên bản của chuỗi (cùng độ dài) + đánh dấu đoạn đã dùng. */
    public static final class Ctx {
        public final String original;
        public final String lower;
        public final String folded;
        public final boolean accented;
        private final boolean[] used;

        public Ctx(String input) {
            String nfc = TextNormalizer.nfc(input);
            String low = TextNormalizer.lower(nfc);
            if (low.length() != nfc.length()) {
                nfc = low; // hiếm gặp; giữ cho các chuỗi cùng độ dài
            }
            this.original = nfc;
            this.lower = low;
            this.folded = TextNormalizer.fold(low);
            this.accented = !folded.equals(lower);
            this.used = new boolean[folded.length()];
        }

        public MatchResult find(Pattern p, Predicate<MatchResult> accept) {
            Matcher m = p.matcher(folded);
            int from = 0;
            while (from <= folded.length() && m.find(from)) {
                MatchResult r = m.toMatchResult();
                if (r.end() > r.start() && isFree(r.start(), r.end()) && accept.test(r)) {
                    return r;
                }
                from = r.start() + 1;
            }
            return null;
        }

        public boolean isFree(int s, int e) {
            for (int i = s; i < e; i++) {
                if (used[i]) {
                    return false;
                }
            }
            return true;
        }

        public void use(MatchResult m) {
            use(m.start(), m.end());
        }

        public void use(int s, int e) {
            for (int i = s; i < e; i++) {
                used[i] = true;
            }
        }

        /** Nếu gõ có dấu, từ ở nhóm {@code group} phải đúng dấu (vd "tối" chứ không phải "tôi"). */
        public boolean accentOk(MatchResult m, int group) {
            if (!accented || m.group(group) == null) {
                return true;
            }
            String key = m.group(group);
            List<String> forms = ACCENTED.get(key);
            if (forms == null) {
                return true;
            }
            String actual = lower.substring(m.start(group), m.end(group));
            return forms.contains(actual);
        }

        /** Phần còn lại của câu gốc sau khi bỏ các đoạn thời gian và từ thừa. */
        public String content() {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < original.length(); i++) {
                sb.append(used[i] ? ' ' : original.charAt(i));
            }
            String s = sb.toString().replaceAll("\\s+", " ").trim();
            boolean changed = true;
            while (changed && !s.isEmpty()) {
                changed = false;
                String t = s.replaceAll("^[\\s,.;:!?\\-–—]+|[\\s,.;:!?\\-–—]+$", "");
                if (!t.equals(s)) {
                    s = t;
                    changed = true;
                }
                String low = TextNormalizer.lower(s);
                for (String f : LEADING_FILLER) {
                    if (low.equals(f) || low.startsWith(f + " ") || low.startsWith(f + ",")) {
                        s = s.substring(f.length()).trim();
                        changed = true;
                        break;
                    }
                }
                low = TextNormalizer.lower(s);
                for (String f : TRAILING_FILLER) {
                    if (low.equals(f) || low.endsWith(" " + f)) {
                        s = s.substring(0, s.length() - f.length()).trim();
                        changed = true;
                        break;
                    }
                }
            }
            return s;
        }
    }
}
