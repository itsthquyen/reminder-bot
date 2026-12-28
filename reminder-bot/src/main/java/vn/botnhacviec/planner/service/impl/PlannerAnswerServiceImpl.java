package vn.botnhacviec.planner.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.planner.constants.Commands;
import vn.botnhacviec.planner.constants.PlannerAsk;
import vn.botnhacviec.planner.constants.PlannerLimits;
import vn.botnhacviec.planner.constants.PlannerWords;
import vn.botnhacviec.planner.domain.PlannerRejectedException;
import vn.botnhacviec.planner.domain.Turn;
import vn.botnhacviec.planner.dto.PlannerField;
import vn.botnhacviec.planner.dto.PlannerOption;
import vn.botnhacviec.planner.service.PlannerAnswerService;
import vn.botnhacviec.planner.utils.PlannerInput;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static vn.botnhacviec.language.utils.ChatLanguage.fold;
import static vn.botnhacviec.planner.constants.PlannerTalkPatterns.*;
import static vn.botnhacviec.planner.constants.PlannerTalkText.*;

/** Đọc câu trả lời gõ tay thành giá trị mà lệnh /plan hiểu, và gợi ý nút chọn sẵn. */
@Service
public class PlannerAnswerServiceImpl implements PlannerAnswerService {
    private static final int MAX_TEXT = 100;
    private static final int MAX_LIST = 300;
    private static final int WEEK = 7;
    private static final int HOUR = 60;
    private static final int LONGEST = 1440;
    private static final List<Integer> DURATIONS = List.of(15, 30, 45, 60, 90, 120);
    private static final List<String> HOURS_OF_DAY = List.of("08:00", "09:00", "14:00", "16:00", "19:00", "20:00");
    private final VietnameseTimeParser parser;

    public PlannerAnswerServiceImpl(VietnameseTimeParser parser) {
        this.parser = parser;
    }

    @Override
    public List<PlannerOption> quick(PlannerField field, Turn t) {
        if (!field.quick().isEmpty()) return field.quick();
        return switch (field.ask()) {
            case DAY -> List.of(day(TODAY, t.today), day(TOMORROW, t.today.plusDays(1)), day(AFTER_TOMORROW, t.today.plusDays(2)),
                    day(NEXT_WEEK, t.today.plusDays(WEEK)));
            case PAST_DAY -> List.of(day(TODAY, t.today), day(YESTERDAY, t.today.minusDays(1)), day(DAY_BEFORE, t.today.minusDays(2)));
            case TIME -> HOURS_OF_DAY.stream().map(h -> new PlannerOption(h, h)).toList();
            case MINUTES -> DURATIONS.stream().map(m -> new PlannerOption(duration(m), String.valueOf(m))).toList();
            case COUNT -> IntStream.rangeClosed(1, PlannerLimits.QUICK_COUNT).mapToObj(n -> new PlannerOption(String.valueOf(n), String.valueOf(n))).toList();
            case MONTH -> Stream.of(YearMonth.from(t.today), YearMonth.from(t.today).minusMonths(1))
                    .map(m -> new PlannerOption(MONTH_LABEL.formatted(m.getMonthValue(), m.getYear()), m.toString())).toList();
            default -> List.of();
        };
    }

    private static PlannerOption day(String name, LocalDate day) {
        return new PlannerOption(DAY_LABEL.formatted(name, day.getDayOfMonth(), day.getMonthValue()), day.toString());
    }

    private static String duration(int minutes) {
        if (minutes < HOUR) return MINUTE_LABEL.formatted(minutes);
        return (minutes % HOUR == 0 ? HOUR_LABEL : HOUR_HALF_LABEL).formatted(minutes / HOUR);
    }

    @Override
    public String read(PlannerAsk ask, String said, Turn t) {
        try {
            String text = RESERVED.matcher(said).replaceAll(" ").strip();
            String folded = fold(text);
            if (text.isEmpty()) return null;
            return switch (ask) {
                case TEXT -> text.length() > MAX_TEXT ? null : text;
                case NAME -> text.length() > MAX_TEXT || RESERVED_IN_LIST.matcher(text).find() ? null : text;
                case ITEMS -> text.length() > MAX_LIST ? null : text;
                case PAIRS -> text.length() > MAX_LIST ? null : pairs(text);
                case DAY -> string(day(folded, text, t));
                case PAST_DAY -> string(pastDay(folded, t));
                case TIME -> string(time(folded, text, t));
                case MINUTES -> minutes(folded);
                case COUNT -> count(folded);
                case MONEY -> TOO_SMALL.matcher(folded).matches() ? null : String.valueOf(PlannerInput.money(money(folded)));
                case AMOUNT -> Commands.UNIT.matcher(folded).matches() ? folded : null;
                case MONTH -> string(month(folded, t));
                default -> null;
            };
        } catch (PlannerRejectedException | ArithmeticException | DateTimeException | NumberFormatException e) {
            return null;
        }
    }

    private static String string(Object value) {
        return value == null ? null : value.toString();
    }

    private LocalDate day(String folded, String text, Turn t) {
        if (Commands.TIME.matcher(folded).matches()) return null;
        if (folded.equals(PlannerWords.HOM_NAY) || folded.equals(PlannerWords.MAI) || AHEAD.matcher(folded).matches()
                || ISO_DAY.matcher(folded).matches()) return t.date(folded);
        var exact = DAY_MONTH.matcher(folded);
        if (exact.matches()) {
            var day = LocalDate.of(exact.group(3) == null ? t.today.getYear()
                    : Integer.parseInt(exact.group(3)), Integer.parseInt(exact.group(2)), Integer.parseInt(exact.group(1)));
            return exact.group(3) == null && day.isBefore(t.today) ? day.plusYears(1) : day;
        }
        var parsed = parser.parse(DAY_PROBE.formatted(text), t.local(t.now));
        return parsed.ok() && parsed.recurrence() == null && parsed.timeDefaulted() ? parsed.eventAt().toLocalDate() : null;
    }

    private static LocalDate pastDay(String folded, Turn t) {
        if (folded.equals(PlannerWords.HOM_NAY) || ISO_DAY.matcher(folded).matches()) return t.date(folded);
        if (folded.equals(YESTERDAY_FOLDED)) return t.today.minusDays(1);
        if (folded.equals(DAY_BEFORE_FOLDED)) return t.today.minusDays(2);
        var exact = DAY_MONTH.matcher(folded);
        if (!exact.matches()) return null;
        var day = LocalDate.of(exact.group(3) == null ? t.today.getYear()
                : Integer.parseInt(exact.group(3)), Integer.parseInt(exact.group(2)), Integer.parseInt(exact.group(1)));
        return exact.group(3) == null && day.isAfter(t.today) ? day.minusYears(1) : day;
    }

    private LocalTime time(String folded, String text, Turn t) {
        if (Commands.TIME.matcher(folded).matches()) return t.clock(folded);
        var hour = BARE_HOUR.matcher(folded);
        if (hour.matches()) return LocalTime.of(Integer.parseInt(hour.group(1)), 0);
        var parsed = parser.parse(TIME_PROBE.formatted(text), t.local(t.now));
        return parsed.ok() && parsed.recurrence() == null && !parsed.timeDefaulted() ? parsed.eventAt().toLocalTime() : null;
    }

    private static String minutes(String folded) {
        var plain = MINUTES.matcher(folded);
        int total = 0;
        if (plain.matches()) total = Integer.parseInt(plain.group(1));
        else {
            var hours = HOURS.matcher(folded);
            if (!hours.matches()) return null;
            total = switch (hours.group(1)) {
                case "nua" -> HOUR / 2;
                case "mot" -> HOUR;
                default -> Integer.parseInt(hours.group(1)) * HOUR;
            };
            if (hours.group(2) != null) total += HOUR / 2;
            if (hours.group(3) != null) total += Integer.parseInt(hours.group(3));
        }
        return total < 1 || total > LONGEST ? null : String.valueOf(total);
    }

    private static String count(String folded) {
        var m = COUNT.matcher(folded);
        return m.matches() && Integer.parseInt(m.group(1)) > 0 ? String.valueOf(Integer.parseInt(m.group(1))) : null;
    }

    /** “500.000”, “2 triệu”, “1tr5”, “80 nghìn” về dạng lệnh /plan đọc được. */
    private static String money(String folded) {
        String s = folded.replace(" ", "").replace("dong", "").replace("vnd", "").replace("trieu", "tr").replace("nghin", "k").replace("ngan", "k");
        // “500.000đ” phải là năm trăm nghìn, không phải 500 đồng lẻ
        if (s.endsWith("d")) s = s.substring(0, s.length() - 1);
        if (GROUPED.matcher(s).matches()) return s.replace(".", "").replace(",", "");
        var and = MILLION_AND.matcher(s);
        return and.matches() ? and.group(1) + "." + and.group(2) + "tr" : s;
    }

    private static YearMonth month(String folded, Turn t) {
        var iso = ISO_MONTH.matcher(folded);
        if (iso.matches()) return YearMonth.parse(folded);
        var m = MONTH.matcher(folded);
        if (!m.matches()) return null;
        var month = YearMonth.of(m.group(2) == null ? t.today.getYear() : Integer.parseInt(m.group(2)), Integer.parseInt(m.group(1)));
        return m.group(2) == null && month.isAfter(YearMonth.from(t.today)) ? month.minusYears(1) : month;
    }

    private static String pairs(String text) {
        var out = Arrays.stream(text.split(",")).map(String::strip).filter(s -> !s.isEmpty()).map(item -> {
            if (item.contains(":")) return item;
            var pair = PAIR.matcher(item);
            return pair.matches() ? pair.group(1).strip() + ":" + pair.group(2).strip() : "";
        }).toList();
        return out.isEmpty() || out.contains("") ? null : out.stream().collect(Collectors.joining(","));
    }
}
