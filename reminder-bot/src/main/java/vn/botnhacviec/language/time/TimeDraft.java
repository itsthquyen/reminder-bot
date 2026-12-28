package vn.botnhacviec.language.time;

import vn.botnhacviec.language.constants.DayPeriod;
import vn.botnhacviec.language.dto.Recurrence;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.MonthDay;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Những gì các luật đã đọc được từ câu. Mỗi luật điền phần của mình, luật sau chỉ điền chỗ còn trống. */
public final class TimeDraft {

    public final LocalDateTime now;
    public final LocalDate today;

    /** Nhắc trước bao lâu, null nếu không nói. */
    public Duration before;
    /** Cách bao nhiêu phút nhắc một lần, 0 nếu không phải nhắc theo khoảng. */
    public int interval;
    /** Bắt đầu từ ngày nào. */
    public LocalDate starts;
    /** Ngày trong năm của lịch hằng năm. */
    public MonthDay annual;
    /** Thời điểm tính thẳng từ bây giờ: "30 phút nữa". */
    public LocalDateTime exact;
    public LocalDate date;
    /** Chỉ nói "thứ 6" mà không nói tuần nào: qua rồi thì hiểu là tuần sau. */
    public boolean weekdayImplicit;
    public Recurrence.Freq freq;
    public final Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
    public int monthDay;
    public DayPeriod period;
    /** Nhiều giờ trong ngày: "8h và 20h". */
    public final List<LocalTime> slots = new ArrayList<>();
    /** -1 nếu câu không nói giờ. */
    public int hour = -1;
    public int minute;
    private boolean rejected;

    public TimeDraft(LocalDateTime now) {
        this.now = now;
        this.today = now.toLocalDate();
    }

    /** Câu có phần thời gian nhưng vô lý, ví dụ ngày 32. Các luật sau không chạy nữa. */
    public void reject() {
        rejected = true;
    }

    public boolean rejected() {
        return rejected;
    }

    /** Chưa biết ngày nào, cũng chưa có lịch lặp. */
    public boolean needsDate() {
        return exact == null && freq == null && date == null;
    }

    public boolean hasHour() {
        return hour >= 0;
    }
}
