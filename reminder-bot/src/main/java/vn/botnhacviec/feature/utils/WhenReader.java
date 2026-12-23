package vn.botnhacviec.feature.utils;

import org.springframework.stereotype.Component;
import vn.botnhacviec.feature.constants.WhenPatterns;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.VietnameseTimeParser;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

/** Lấy riêng giờ hoặc ngày trong một câu ngắn, dùng chung bộ đọc thời gian của phần nhắc việc. */
@Component
public class WhenReader {

    private final VietnameseTimeParser parser;

    public WhenReader(VietnameseTimeParser parser) {
        this.parser = parser;
    }

    public Optional<LocalTime> time(String text, LocalDateTime now) {
        var clock = WhenPatterns.CLOCK.matcher(ChatLanguage.fold(text));
        if (!clock.find()) return Optional.empty();
        // Đọc từ 0 giờ để giờ sáng không bị đẩy sang ngày sau
        var parsed = parser.parse(text.strip().substring(clock.start(), clock.end()), now.toLocalDate().atStartOfDay());
        return Optional.ofNullable(parsed.eventAt()).map(LocalDateTime::toLocalTime);
    }

    /** Ngày được nhắc tới; “thứ 5” là thứ 5 gần nhất sắp tới. */
    public Optional<LocalDate> date(String text, LocalDateTime now) {
        String folded = ChatLanguage.fold(text);
        var day = WhenPatterns.DATE.matcher(folded);
        if (!day.find()) return Optional.empty();
        String said = folded.substring(day.start(), day.end());
        if (said.equals("hom nay")) return Optional.of(now.toLocalDate());
        var parsed = parser.parse(text.strip().substring(day.start(), day.end()), now.toLocalDate().atStartOfDay());
        return Optional.ofNullable(parsed.eventAt()).map(LocalDateTime::toLocalDate);
    }

    /** Câu còn lại sau khi bỏ phần giờ. */
    public String withoutTime(String text) {
        return without(WhenPatterns.CLOCK, text);
    }

    public String withoutDate(String text) {
        return without(WhenPatterns.DATE, text);
    }

    private static String without(java.util.regex.Pattern pattern, String text) {
        var match = pattern.matcher(ChatLanguage.fold(text));
        String t = text.strip();
        return match.find() ? (t.substring(0, match.start()) + " " + t.substring(match.end())).replaceAll("\\s+", " ").strip() : t;
    }
}
