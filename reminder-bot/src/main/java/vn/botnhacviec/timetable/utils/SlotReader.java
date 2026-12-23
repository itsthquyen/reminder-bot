package vn.botnhacviec.timetable.utils;

import org.springframework.stereotype.Component;
import vn.botnhacviec.feature.utils.WhenReader;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.timetable.dto.SlotDraft;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static vn.botnhacviec.timetable.constants.TimetablePatterns.*;

/** Đọc môn, thứ, giờ, phòng từ câu tự nhiên, theo thứ tự nào cũng được. */
@Component
public class SlotReader {

    private final WhenReader when;

    public SlotReader(WhenReader when) {
        this.when = when;
    }

    /** Mọi môn trong câu. Rỗng nếu có phần nào không đủ môn, thứ và giờ. */
    public List<SlotDraft> read(String text, LocalDateTime now) {
        String body = cut(HEADER, text.strip());
        var parts = List.of(PART_SEPARATOR.split(body));
        if (parts.size() == 1) {
            var whole = one(body, now);
            var byComma = Arrays.stream(COMMA.split(body)).map(p -> one(p, now)).toList();
            if (byComma.size() > 1 && byComma.stream().allMatch(Optional::isPresent)) return byComma.stream().map(Optional::get).toList();
            return whole.map(List::of).orElse(List.of());
        }
        var drafts = parts.stream().map(p -> one(p, now)).toList();
        return drafts.stream().allMatch(Optional::isPresent) ? drafts.stream().map(Optional::get).toList() : List.of();
    }

    public Optional<SlotDraft> one(String part, LocalDateTime now) {
        var days = days(part);
        var at = when.time(part, now);
        if (days.isEmpty() || at.isEmpty()) return Optional.empty();
        String rest = clean(when.withoutTime(withoutDays(part)));
        String place = null;
        var spot = PLACE.matcher(ChatLanguage.fold(rest));
        if (spot.find()) {
            int group = spot.group(1) != null ? 1 : 2;
            place = rest.substring(spot.start(group), spot.end(group)).strip();
            rest = clean(rest.substring(0, spot.start()));
        }
        return rest.isBlank() ? Optional.empty() : Optional.of(new SlotDraft(rest, days, at.get(), place));
    }

    public List<DayOfWeek> days(String text) {
        String folded = ChatLanguage.fold(text);
        var found = new TreeSet<DayOfWeek>();
        Matcher numbers = DAY_NUMBERS.matcher(folded);
        if (numbers.find()) numbers.group(1).chars().filter(Character::isDigit).forEach(c -> found.add(DayOfWeek.of(c - '1')));
        Matcher one = ONE_DAY.matcher(folded);
        while (one.find()) found.add(day(one));
        return new ArrayList<>(found);
    }

    private static DayOfWeek day(Matcher m) {
        if (m.group(3) != null) return DayOfWeek.SUNDAY;
        String n = m.group(1) != null ? m.group(1) : m.group(2);
        return switch (n) {
            case "hai" -> DayOfWeek.MONDAY;
            case "ba" -> DayOfWeek.TUESDAY;
            case "tu" -> DayOfWeek.WEDNESDAY;
            case "nam" -> DayOfWeek.THURSDAY;
            case "sau" -> DayOfWeek.FRIDAY;
            case "bay" -> DayOfWeek.SATURDAY;
            default -> DayOfWeek.of(Integer.parseInt(n) - 1);
        };
    }

    private static String withoutDays(String text) {
        return cut(DAYS, cut(DAY_NUMBERS, text));
    }

    private static String cut(Pattern pattern, String text) {
        var match = pattern.matcher(ChatLanguage.fold(text));
        String t = text.strip();
        return match.find() ? (t.substring(0, match.start()) + " " + t.substring(match.end())).replaceAll("\\s+", " ").strip() : t;
    }

    /** Bỏ “học”, “môn”, “lúc” và dấu câu thừa ở hai đầu. */
    public static String clean(String text) {
        String before;
        String now = text.strip();
        do {
            before = now;
            now = SUBJECT_EDGE.matcher(now).replaceAll("").strip();
        } while (!now.equals(before));
        return now;
    }
}
