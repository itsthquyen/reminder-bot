package vn.botnhacviec.feature.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.feature.constants.WhenPatterns;
import vn.botnhacviec.feature.service.WhenReader;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.VietnameseTimeParser;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;
import java.util.regex.Pattern;

/** Lấy riêng giờ hoặc ngày trong một câu ngắn, dùng chung bộ đọc thời gian của phần nhắc việc. */
@Service
public class WhenReaderImpl implements WhenReader {

    private final VietnameseTimeParser parser;

    public WhenReaderImpl(VietnameseTimeParser parser) {
        this.parser = parser;
    }

    @Override
    public Optional<LocalTime> time(String text, LocalDateTime now) {
        var clock = WhenPatterns.CLOCK.matcher(ChatLanguage.fold(text));
        if (!clock.find()) return Optional.empty();
        // Đọc từ 0 giờ để giờ sáng không bị đẩy sang ngày sau
        var parsed = parser.parse(text.strip().substring(clock.start(), clock.end()), now.toLocalDate().atStartOfDay());
        return Optional.ofNullable(parsed.eventAt()).map(LocalDateTime::toLocalTime);
    }

    @Override
    public Optional<LocalDate> date(String text, LocalDateTime now) {
        String folded = ChatLanguage.fold(text);
        var day = WhenPatterns.DATE.matcher(folded);
        if (!day.find()) return Optional.empty();
        String said = folded.substring(day.start(), day.end());
        if (said.equals("hom nay")) return Optional.of(now.toLocalDate());
        var parsed = parser.parse(text.strip().substring(day.start(), day.end()), now.toLocalDate().atStartOfDay());
        return Optional.ofNullable(parsed.eventAt()).map(LocalDateTime::toLocalDate);
    }

    @Override
    public String withoutTime(String text) {
        return without(WhenPatterns.CLOCK, text);
    }

    @Override
    public String withoutDate(String text) {
        return without(WhenPatterns.DATE, text);
    }

    private static String without(Pattern pattern, String text) {
        var match = pattern.matcher(ChatLanguage.fold(text));
        String t = text.strip();
        return match.find() ? (t.substring(0, match.start()) + " " + t.substring(match.end())).replaceAll("\\s+", " ").strip() : t;
    }
}
