package vn.botnhacviec.timetable.utils;

import static vn.botnhacviec.timetable.constants.TimetablePatterns.*;

/** Làm gọn tên môn học. */
public final class SubjectText {

    private SubjectText() {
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
