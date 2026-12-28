package vn.botnhacviec.feature.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

/** Lấy riêng giờ hoặc ngày trong một câu ngắn, dùng chung bộ đọc thời gian của phần nhắc việc. */
public interface WhenReader {

    Optional<LocalTime> time(String text, LocalDateTime now);

    /** Ngày được nhắc tới; “thứ 5” là thứ 5 gần nhất sắp tới. */
    Optional<LocalDate> date(String text, LocalDateTime now);

    /** Câu còn lại sau khi bỏ phần giờ. */
    String withoutTime(String text);

    /** Câu còn lại sau khi bỏ phần ngày. */
    String withoutDate(String text);
}
