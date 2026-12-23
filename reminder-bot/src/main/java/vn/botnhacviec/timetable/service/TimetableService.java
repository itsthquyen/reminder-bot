package vn.botnhacviec.timetable.service;

import vn.botnhacviec.timetable.constants.SlotKind;
import vn.botnhacviec.timetable.domain.TimetableSlot;
import vn.botnhacviec.timetable.dto.ClassTime;
import vn.botnhacviec.timetable.dto.SlotDraft;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** Lịch học và ca làm lặp theo tuần, kèm ngày nghỉ và buổi riêng. */
public interface TimetableService {

    /** Rỗng khi đã quá số buổi được lưu. */
    List<TimetableSlot> add(long userId, SlotKind kind, SlotDraft draft, LocalDate from, LocalDate until);

    List<TimetableSlot> all(long userId);

    /** Các buổi của môn này trong tuần, không phân biệt dấu và chữ hoa. */
    List<TimetableSlot> named(long userId, String title);

    void change(long userId, String title, Consumer<TimetableSlot> change);

    int remove(long userId, String title);

    void clear(long userId);

    /** Các buổi thật sự có trong ngày: đã trừ ngày nghỉ, đã tính buổi riêng. */
    List<ClassTime> on(long userId, LocalDate day);

    /** title null là nghỉ mọi buổi. */
    void skip(long userId, String title, LocalDate from, LocalDate until);

    boolean undoSkip(long userId);

    /** Chỉ riêng ngày đó: học bù, đổi giờ hoặc đổi ca. Buổi cũ cùng tên trong ngày được thay. */
    void once(long userId, String title, LocalDate day, LocalTime at);

    Optional<ClassTime> next(long userId, String title, LocalDate today, LocalTime now);

    /** Nhắc các buổi sắp bắt đầu. Trả về số tin đã gửi. */
    int sendDue();
}
