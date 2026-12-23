package vn.botnhacviec.calendarfeed.utils;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/** Ghi lịch theo RFC 5545. Mọi giờ viết theo UTC nên máy ở đâu cũng hiện đúng. */
public final class IcsWriter {

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);
    private static final int MAX_LINE_BYTES = 75;
    private static final String NEW_LINE = "\r\n";

    private final StringBuilder out = new StringBuilder();

    public IcsWriter(String name) {
        line("BEGIN:VCALENDAR");
        line("VERSION:2.0");
        line("PRODID:-//Bot nhac viec//VI");
        line("CALSCALE:GREGORIAN");
        line("METHOD:PUBLISH");
        line("X-WR-CALNAME:" + escape(name));
    }

    /** uid phải giữ nguyên giữa các lần đọc để máy không tạo lịch trùng. alarm true thì máy báo lúc bắt đầu. */
    public void event(String uid, String title, String place, Instant from, Instant until, Instant stamp, boolean alarm) {
        line("BEGIN:VEVENT");
        line("UID:" + uid);
        line("DTSTAMP:" + STAMP.format(stamp));
        line("DTSTART:" + STAMP.format(from));
        line("DTEND:" + STAMP.format(until));
        line("SUMMARY:" + escape(title));
        if (place != null && !place.isBlank()) line("LOCATION:" + escape(place));
        if (alarm) {
            line("BEGIN:VALARM");
            line("ACTION:DISPLAY");
            line("DESCRIPTION:" + escape(title));
            line("TRIGGER:PT0M");
            line("END:VALARM");
        }
        line("END:VEVENT");
    }

    public String finish() {
        line("END:VCALENDAR");
        return out.toString();
    }

    private static String escape(String text) {
        return text.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\r", "").replace("\n", "\\n");
    }

    /** Dòng dài quá 75 byte phải gấp lại, không cắt giữa một chữ có dấu. */
    private void line(String text) {
        int used = 0;
        for (int i = 0; i < text.length(); ) {
            int point = text.codePointAt(i);
            String letter = Character.toString(point);
            int size = letter.getBytes(StandardCharsets.UTF_8).length;
            if (used + size > MAX_LINE_BYTES) {
                out.append(NEW_LINE).append(' ');
                used = 1;
            }
            out.append(letter);
            used += size;
            i += Character.charCount(point);
        }
        out.append(NEW_LINE);
    }
}
