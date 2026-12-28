package vn.botnhacviec.language.time.rule;

import vn.botnhacviec.language.constants.TimeParserWords;
import vn.botnhacviec.language.constants.VietnameseTimeParserPatterns;
import vn.botnhacviec.language.time.Sentence;

import java.time.DayOfWeek;
import java.util.EnumSet;
import java.util.Set;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;

/** Đọc thứ trong tuần: một thứ hoặc danh sách "thứ 2, 4, 6". */
final class WeekdayReader {

    record WeekdayList(int start, int end, Set<DayOfWeek> days) {
    }

    private WeekdayReader() {
    }

    static WeekdayList list(Sentence sentence) {
        MatchResult first = sentence.find(VietnameseTimeParserPatterns.WD_TOKEN, x -> accentOk(sentence, x.start(), x.end()));
        if (first == null) {
            return null;
        }
        Set<DayOfWeek> days = EnumSet.of(day(first));
        int end = first.end();
        Matcher next = VietnameseTimeParserPatterns.WD_NEXT.matcher(sentence.folded).useTransparentBounds(true);
        while (end < sentence.folded.length()) {
            next.region(end, sentence.folded.length());
            if (!next.lookingAt() || !sentence.isFree(end, next.end()) || !accentOk(sentence, end, next.end())) {
                break;
            }
            if (next.group(6) != null) {
                if (!VietnameseTimeParserPatterns.VA.matcher(next.group()).matches()) break;
                days.add(DayOfWeek.of(TimeParserWords.WEEKDAY_NAMES.indexOf(next.group(6)) + 1));
            } else if (next.group(5) != null) {
                days.add(DayOfWeek.of(Integer.parseInt(next.group(5)) - 1));
            } else {
                days.add(day(next.toMatchResult()));
            }
            end = next.end();
        }
        return new WeekdayList(first.start(), end, days);
    }

    /**
     * Khi gõ có dấu: "thu" phải là "thứ" (không phải "thử", "thư"), "chu nhat" phải là "chủ nhật".
     */
    static boolean accentOk(Sentence sentence, int s, int e) {
        if (!sentence.accented) {
            return true;
        }
        for (int i = s; i < e; i++) {
            boolean boundary = i == 0 || !Character.isLetterOrDigit(sentence.folded.charAt(i - 1));
            if (!boundary) {
                continue;
            }
            if (sentence.folded.startsWith("thu", i) && !sentence.lower.startsWith(TimeParserWords.WEEKDAY_PREFIX, i)) {
                return false;
            }
            if (sentence.folded.startsWith("chu", i) && !sentence.lower.startsWith(TimeParserWords.SUNDAY_PREFIX, i)) {
                return false;
            }
        }
        return true;
    }

    /** Thứ bằng số, bằng chữ, dạng "t6" hoặc chủ nhật, tùy nhóm nào khớp. */
    static DayOfWeek day(MatchResult m) {
        if (m.group(1) != null) return DayOfWeek.of(Integer.parseInt(m.group(1)) - 1);
        if (m.group(2) != null) {
            int index = TimeParserWords.WEEKDAY_NAMES.indexOf(m.group(2));
            return index < 0 ? DayOfWeek.SATURDAY : DayOfWeek.of(index + 1);
        }
        return m.group(3) != null ? DayOfWeek.of(Integer.parseInt(m.group(3)) - 1) : DayOfWeek.SUNDAY;
    }
}
