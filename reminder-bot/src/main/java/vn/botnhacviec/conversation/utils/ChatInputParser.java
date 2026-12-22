package vn.botnhacviec.conversation.utils;

import vn.botnhacviec.language.utils.NoteLanguage;

import java.time.LocalTime;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ChatInputParser {

    public static final Pattern CLOCK = Pattern.compile("^(\\d{1,2})(?:\\s*(?::|h|g|giờ)\\s*(\\d{1,2})?)?$");

    /** "ghi: …", "ghi nhớ: …", "lưu: …", "note: …" → nội dung cần lưu. */
    public static Optional<String> notePrefix(String text) {
        return NoteLanguage.save(text);
    }

    /** Đọc giờ kiểu "7h", "07:30", "7h30" (dùng chung với web). */
    public static Optional<LocalTime> parseClock(String s) {
        return clock(s);
    }

    public static Optional<LocalTime> clock(String s) {
        Matcher m = CLOCK.matcher(s.strip().toLowerCase(Locale.ROOT));
        if (!m.matches()) {
            return Optional.empty();
        }
        int h = Integer.parseInt(m.group(1));
        int min = m.group(2) == null ? 0 : Integer.parseInt(m.group(2));
        return h <= 23 && min <= 59 ? Optional.of(LocalTime.of(h, min)) : Optional.empty();
    }

    private ChatInputParser() {
    }
}
