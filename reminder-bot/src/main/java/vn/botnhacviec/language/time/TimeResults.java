package vn.botnhacviec.language.time;

import vn.botnhacviec.common.constants.TimeUnits;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.language.utils.ClockRules;

import java.time.LocalDateTime;
import java.time.LocalTime;

/** Ghép bản nháp thành kết quả: thời điểm cụ thể hoặc lịch lặp. */
final class TimeResults {

    /** Không nói giờ, không nói buổi thì nhắc lúc 8h sáng. */
    private static final LocalTime DEFAULT_TIME = LocalTime.of(8, 0);
    /** Cột lưu quy tắc lặp chỉ dài chừng này. */
    private static final int MAX_RULE_LENGTH = 100;

    private TimeResults() {
    }

    static ParseResult of(TimeDraft draft, Sentence sentence) {
        String content = sentence.content();
        if (!draft.slots.isEmpty()) return manyHours(draft, sentence, content);
        if (draft.exact != null) return new ParseResult(draft.exact, null, draft.before, content, false, null);
        boolean defaulted = !draft.hasHour();
        int dayShift = 0;
        LocalTime time;
        if (draft.hasHour()) {
            int[] adjusted = ClockRules.adjust(draft.hour, draft.period);
            dayShift = adjusted[1];
            time = LocalTime.of(adjusted[0], draft.minute);
        } else {
            time = draft.period == null ? DEFAULT_TIME : draft.period.defaultTime;
        }
        if (draft.freq != null) return repeating(draft, time, content, defaulted);
        return once(draft, time, dayShift, content, defaulted);
    }

    private static ParseResult manyHours(TimeDraft draft, Sentence sentence, String content) {
        var rule = Recurrence.dailyAt(draft.slots);
        if (rule.encode().length() > MAX_RULE_LENGTH || draft.hasHour()) return ParseResult.fail(ParseResult.Error.INVALID, sentence.original);
        return new ParseResult(rule.nextAfter(boundary(draft)), rule, draft.before, content, false, null);
    }

    /** Lần nhắc đầu tiên phải sau thời điểm này. */
    private static LocalDateTime boundary(TimeDraft draft) {
        return draft.starts != null && draft.starts.isAfter(draft.today) ? draft.starts.atStartOfDay().minusMinutes(1) : draft.now;
    }

    private static ParseResult repeating(TimeDraft draft, LocalTime time, String content, boolean defaulted) {
        // "cứ 2 tiếng" không kèm giờ: tính từ bây giờ, không phải giờ mặc định
        boolean fromNow = draft.interval > 0 && !draft.hasHour() && draft.period == null && draft.starts == null;
        Recurrence rule;
        if (draft.interval > 0) rule = Recurrence.interval(fromNow ? draft.now.plusMinutes(draft.interval) : firstOfInterval(draft, time), draft.interval);
        else if (draft.annual != null) rule = Recurrence.yearly(draft.annual, time);
        else rule = new Recurrence(draft.freq, draft.days, draft.monthDay, time);
        return new ParseResult(rule.nextAfter(boundary(draft)), rule, draft.before, content, defaulted && !fromNow, null);
    }

    private static LocalDateTime firstOfInterval(TimeDraft draft, LocalTime time) {
        if (draft.starts != null) return draft.starts.atTime(time);
        boolean wholeDays = draft.interval >= TimeUnits.MINUTES_PER_DAY && draft.interval % TimeUnits.MINUTES_PER_DAY == 0;
        return wholeDays ? draft.today.plusDays(draft.interval / TimeUnits.MINUTES_PER_DAY).atTime(time) : draft.today.atTime(time);
    }

    private static ParseResult once(TimeDraft draft, LocalTime time, int dayShift, String content, boolean defaulted) {
        if (draft.date == null) {
            if (!draft.hasHour() && draft.period == null) return ParseResult.fail(ParseResult.Error.NO_TIME, content);
            LocalDateTime next = draft.today.atTime(time).plusDays(dayShift);
            return new ParseResult(next.isAfter(draft.now) ? next : next.plusDays(1), null, draft.before, content, defaulted, null);
        }
        LocalDateTime at = draft.date.atTime(time).plusDays(dayShift);
        if (at.isAfter(draft.now)) return new ParseResult(at, null, draft.before, content, defaulted, null);
        return draft.weekdayImplicit ? new ParseResult(at.plusWeeks(1), null, draft.before, content, defaulted, null)
                : ParseResult.fail(ParseResult.Error.PAST, content);
    }
}
