package vn.botnhacviec.timetable.service;

import vn.botnhacviec.timetable.dto.SlotDraft;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Đọc môn, thứ, giờ, phòng từ câu tự nhiên, theo thứ tự nào cũng được. */
public interface SlotReader {

    /** Mọi môn trong câu. Rỗng nếu có phần nào không đủ môn, thứ và giờ. */
    List<SlotDraft> read(String text, LocalDateTime now);

    /** Một môn, rỗng nếu thiếu môn, thứ hoặc giờ. */
    Optional<SlotDraft> one(String part, LocalDateTime now);

    /** Các thứ trong tuần được nhắc tới. */
    List<DayOfWeek> days(String text);
}
