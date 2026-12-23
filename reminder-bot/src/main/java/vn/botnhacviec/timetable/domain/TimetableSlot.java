package vn.botnhacviec.timetable.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.botnhacviec.common.repository.EncryptedTextConverter;
import vn.botnhacviec.timetable.constants.SlotKind;
import vn.botnhacviec.timetable.constants.TimetableConstants;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;

/** Một buổi học hoặc ca làm lặp lại vào một thứ trong tuần. */
@Entity
@Table(name = "timetable_slot")
public class TimetableSlot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    private SlotKind kind;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "title_enc", nullable = false, length = 1000)
    private String title;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "place_enc", length = 1000)
    private String place;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "note_enc", length = 1000)
    private String note;

    @Column(name = "day_of_week", nullable = false)
    private int dayOfWeek;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "from_on", nullable = false)
    private LocalDate fromOn;

    @Column(name = "until_on")
    private LocalDate untilOn;

    @Column(name = "every_weeks", nullable = false)
    private int everyWeeks = 1;

    @Column(name = "before_minutes", nullable = false)
    private int beforeMinutes = TimetableConstants.BEFORE_MINUTES;

    @Column(name = "last_sent_on")
    private LocalDate lastSentOn;

    protected TimetableSlot() {
    }

    public TimetableSlot(Long userId, SlotKind kind, String title, DayOfWeek day, LocalTime startTime, String place, LocalDate fromOn) {
        this.userId = userId;
        this.kind = kind;
        this.title = title;
        this.dayOfWeek = day.getValue();
        this.startTime = startTime;
        this.place = place;
        this.fromOn = fromOn;
    }

    /** Lịch này có rơi vào ngày đó không, chưa xét ngày nghỉ. */
    public boolean fallsOn(LocalDate day) {
        if (day.getDayOfWeek().getValue() != dayOfWeek || day.isBefore(fromOn) || untilOn != null && day.isAfter(untilOn)) return false;
        LocalDate first = fromOn.with(TemporalAdjusters.nextOrSame(day.getDayOfWeek()));
        return everyWeeks <= 1 || ChronoUnit.WEEKS.between(first, day) % everyWeeks == 0;
    }

    public Long getId() { return id; }

    public Long getUserId() { return userId; }

    public SlotKind getKind() { return kind; }

    public String getTitle() { return title; }

    public String getPlace() { return place; }

    public void setPlace(String place) { this.place = place; }

    public String getNote() { return note; }

    public void setNote(String note) { this.note = note; }

    public DayOfWeek getDay() { return DayOfWeek.of(dayOfWeek); }

    public LocalTime getStartTime() { return startTime; }

    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }

    public LocalDate getFromOn() { return fromOn; }

    public void setFromOn(LocalDate fromOn) { this.fromOn = fromOn; }

    public LocalDate getUntilOn() { return untilOn; }

    public void setUntilOn(LocalDate untilOn) { this.untilOn = untilOn; }

    public int getEveryWeeks() { return everyWeeks; }

    public void setEveryWeeks(int everyWeeks) { this.everyWeeks = everyWeeks; }

    public int getBeforeMinutes() { return beforeMinutes; }

    public void setBeforeMinutes(int beforeMinutes) { this.beforeMinutes = beforeMinutes; }

    public LocalDate getLastSentOn() { return lastSentOn; }
}
