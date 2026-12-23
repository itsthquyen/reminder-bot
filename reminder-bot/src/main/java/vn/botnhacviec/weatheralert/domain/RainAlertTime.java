package vn.botnhacviec.weatheralert.domain;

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

import java.time.LocalDate;
import java.time.LocalTime;

/** Một lúc ra đường cần xem mưa. */
@Entity
@Table(name = "rain_alert_time")
public class RainAlertTime {

    public enum Label { LEAVE, RETURN, EXTRA, TRIP }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    private Label label;

    /** Các thứ, 1 là thứ Hai. */
    @Column(nullable = false, length = 20)
    private String days;

    /** Có giá trị thì chỉ riêng ngày này và thay giờ thường ngày cùng loại. */
    @Column(name = "on_day")
    private LocalDate onDay;

    @Column(nullable = false)
    private LocalTime at;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "place_enc", length = 1000)
    private String place;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "note_enc", length = 1000)
    private String note;

    @Column(name = "last_sent_on")
    private LocalDate lastSentOn;

    protected RainAlertTime() {
    }

    public RainAlertTime(Long userId, Label label, String days, LocalDate onDay, LocalTime at, String place) {
        this.userId = userId;
        this.label = label;
        this.days = days;
        this.onDay = onDay;
        this.at = at;
        this.place = place;
    }

    public boolean fallsOn(LocalDate day) {
        return onDay != null ? onDay.equals(day) : days.contains(Integer.toString(day.getDayOfWeek().getValue()));
    }

    public Long getId() { return id; }

    public Long getUserId() { return userId; }

    public Label getLabel() { return label; }

    public String getDays() { return days; }

    public void setDays(String days) { this.days = days; }

    public LocalDate getOnDay() { return onDay; }

    public void setOnDay(LocalDate onDay) { this.onDay = onDay; }

    public LocalTime getAt() { return at; }

    public void setAt(LocalTime at) { this.at = at; }

    public String getPlace() { return place; }

    public String getNote() { return note; }

    public void setNote(String note) { this.note = note; }

    public LocalDate getLastSentOn() { return lastSentOn; }

    public void setLastSentOn(LocalDate lastSentOn) { this.lastSentOn = lastSentOn; }
}
