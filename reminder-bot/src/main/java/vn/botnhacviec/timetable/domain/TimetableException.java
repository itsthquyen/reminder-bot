package vn.botnhacviec.timetable.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.common.repository.EncryptedTextConverter;

import java.time.LocalDate;
import java.time.LocalTime;

/** Ngày nghỉ, hoặc một buổi riêng: học bù, dời giờ, đổi ca. */
@Entity
@Table(name = "timetable_exception")
public class TimetableException {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** null là áp dụng cho mọi buổi. */
    @Column(name = "slot_id")
    private Long slotId;

    @Column(name = "from_on", nullable = false)
    private LocalDate fromOn;

    @Column(name = "until_on", nullable = false)
    private LocalDate untilOn;

    @Column(nullable = false)
    private boolean skipped;

    @Column(name = "start_time")
    private LocalTime startTime;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "title_enc", length = 1000)
    private String title;

    protected TimetableException() {
    }

    public static TimetableException off(Long userId, Long slotId, LocalDate from, LocalDate until) {
        var e = new TimetableException();
        e.userId = userId;
        e.slotId = slotId;
        e.fromOn = from;
        e.untilOn = until;
        e.skipped = true;
        return e;
    }

    public static TimetableException once(Long userId, Long slotId, LocalDate day, LocalTime at, String title) {
        var e = off(userId, slotId, day, day);
        e.skipped = false;
        e.startTime = at;
        e.title = title;
        return e;
    }

    public boolean covers(LocalDate day) {
        return !day.isBefore(fromOn) && !day.isAfter(untilOn);
    }

    public Long getId() { return id; }

    public Long getSlotId() { return slotId; }

    public LocalDate getFromOn() { return fromOn; }

    public boolean isSkipped() { return skipped; }

    public LocalTime getStartTime() { return startTime; }

    public String getTitle() { return title; }
}
