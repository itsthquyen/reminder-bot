package vn.botnhacviec.language.time;

import vn.botnhacviec.common.constants.TimeUnits;
import vn.botnhacviec.language.constants.TimeWordsPatterns;
import vn.botnhacviec.language.constants.VietnameseTimeParserPatterns;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.language.time.rule.CalendarDateRule;
import vn.botnhacviec.language.time.rule.DailyRule;
import vn.botnhacviec.language.time.rule.DayOfMonthRule;
import vn.botnhacviec.language.time.rule.DayWordRule;
import vn.botnhacviec.language.time.rule.HourRule;
import vn.botnhacviec.language.time.rule.IntervalRule;
import vn.botnhacviec.language.time.rule.LeftoverTimeRule;
import vn.botnhacviec.language.time.rule.LonePeriodRule;
import vn.botnhacviec.language.time.rule.ManyHoursRule;
import vn.botnhacviec.language.time.rule.MonthlyRule;
import vn.botnhacviec.language.time.rule.OpeningWordsRule;
import vn.botnhacviec.language.time.rule.RelativeTimeRule;
import vn.botnhacviec.language.time.rule.RemindBeforeRule;
import vn.botnhacviec.language.time.rule.RepeatKindRule;
import vn.botnhacviec.language.time.rule.StartAsDateRule;
import vn.botnhacviec.language.time.rule.StartDateRule;
import vn.botnhacviec.language.time.rule.WeekRule;
import vn.botnhacviec.language.time.rule.WeekdayRule;
import vn.botnhacviec.language.time.rule.WeeklyRule;
import vn.botnhacviec.language.time.rule.YearlyRule;
import vn.botnhacviec.language.utils.ReminderLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.TimeWords;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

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
 * Mỗi cách nói là một {@link TimeRule}, chạy lần lượt theo thứ tự trong RULES. Thêm cách nói mới = thêm một luật.
 * <p>
 * Lớp này không giữ trạng thái, dùng chung được cho nhiều luồng.
 */
public class VietnameseTimeParser {

    /** Thứ tự có ý nghĩa: luật sau chỉ điền chỗ luật trước để trống và không đọc lại đoạn đã dùng. */
    private static final List<TimeRule> RULES = List.of(
            new OpeningWordsRule(),
            new RemindBeforeRule(),
            new IntervalRule(),
            new YearlyRule(),
            new StartDateRule(),
            new RelativeTimeRule(),
            new RepeatKindRule(),
            new MonthlyRule(),
            new DailyRule(),
            new WeeklyRule(),
            new StartAsDateRule(),
            new CalendarDateRule(),
            new DayOfMonthRule(),
            new WeekdayRule(),
            new DayWordRule(),
            new WeekRule(),
            new ManyHoursRule(),
            new HourRule(),
            new LonePeriodRule(),
            new LeftoverTimeRule());

    /** Đọc câu với thời điểm hiện tại {@code now} (giờ địa phương người dùng). */
    public ParseResult parse(String input, LocalDateTime now) {
        if (input == null || input.isBlank()) {
            return ParseResult.fail(ParseResult.Error.NO_TIME, "");
        }
        LocalDateTime minute = now.truncatedTo(ChronoUnit.MINUTES);
        var lunar = TimeWords.lunarRepeat(input, minute.toLocalDate()).orElse(null);
        if (lunar != null) return lunarRepeat(lunar, minute);
        ParseResult everyFewWeeks = everyFewWeeks(input, minute);
        if (everyFewWeeks != null) return everyFewWeeks;

        var draft = new TimeDraft(minute);
        var sentence = new Sentence(ReminderLanguage.normalize(input, draft.today));
        for (TimeRule rule : RULES) {
            rule.read(sentence, draft);
            if (draft.rejected()) return ParseResult.fail(ParseResult.Error.INVALID, sentence.original);
        }
        return TimeResults.of(draft, sentence);
    }

    private ParseResult lunarRepeat(TimeWords.LunarRepeat lunar, LocalDateTime now) {
        ParseResult first = parse(lunar.once(), now);
        if (!first.ok()) return first;
        if (first.recurrence() != null) return ParseResult.fail(ParseResult.Error.INVALID, first.content());
        var rule = Recurrence.lunar(lunar.day(), lunar.month(), first.eventAt().toLocalTime());
        return new ParseResult(rule.nextAfter(now), rule, first.remindBefore(), first.content(), first.timeDefaulted(), null);
    }

    /** "cách tuần thứ 6": lần đầu theo ngày trong câu, sau đó cách đúng số tuần. Null nếu câu không nói vậy. */
    private ParseResult everyFewWeeks(String input, LocalDateTime now) {
        var weeks = TimeWordsPatterns.EVERY_WEEKS.matcher(TextNormalizer.nfc(input));
        if (!weeks.find()) return null;
        String around = input.substring(0, weeks.start()) + " " + input.substring(weeks.end());
        String rest = VietnameseTimeParserPatterns.MOI_HANG_TUAN_VAO.matcher(around).replaceAll(" ").replaceAll("\\s+", " ").strip();
        ParseResult first = parse(rest, now);
        if (!first.ok() || first.recurrence() != null || !VietnameseTimeParserPatterns.THU_CHU_NHAT_CN.matcher(rest).find()) return null;
        var rule = Recurrence.interval(first.eventAt(), TimeWords.weeks(weeks.toMatchResult()) * TimeUnits.MINUTES_PER_WEEK);
        return new ParseResult(first.eventAt(), rule, first.remindBefore(), first.content(), first.timeDefaulted(), null);
    }
}
