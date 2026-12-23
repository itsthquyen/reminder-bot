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
import vn.botnhacviec.weatheralert.constants.WeatherKind;

import java.time.LocalDate;
import java.time.LocalTime;

/** “Mai mưa thì nhắc mang áo mưa”: xem dự báo vào giờ đã hẹn rồi mới nhắc. */
@Entity
@Table(name = "weather_rule")
public class WeatherRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    private WeatherKind kind;

    @Column(nullable = false)
    private int threshold;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "action_enc", nullable = false, length = 1000)
    private String action;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "note_enc", length = 1000)
    private String note;

    /** null là ngày nào cũng xem. */
    @Column(name = "on_day")
    private LocalDate onDay;

    @Column(length = 10)
    private String part;

    @Column(name = "weekdays_only", nullable = false)
    private boolean weekdaysOnly;

    @Column(name = "check_at", nullable = false)
    private LocalTime checkAt;

    @Column(name = "evening_before", nullable = false)
    private boolean eveningBefore;

    @Column(name = "until_on")
    private LocalDate untilOn;

    @Column(name = "next_day_if_not", nullable = false)
    private boolean nextDayIfNot;

    @Column(name = "tell_if_not", nullable = false)
    private boolean tellIfNot;

    @Column(name = "last_checked_on")
    private LocalDate lastCheckedOn;

    protected WeatherRule() {
    }

    public WeatherRule(Long userId, WeatherKind kind, int threshold, String action, LocalDate onDay, String part, LocalTime checkAt) {
        this.userId = userId;
        this.kind = kind;
        this.threshold = threshold;
        this.action = action;
        this.onDay = onDay;
        this.part = part;
        this.checkAt = checkAt;
    }

    /** Bản sao cho điều kiện khác, ví dụ thêm mốc lạnh bên cạnh mốc nóng. */
    public WeatherRule copy(WeatherKind otherKind, int otherThreshold, LocalDate day) {
        var rule = new WeatherRule(userId, otherKind, otherThreshold, action, day, part, checkAt);
        rule.weekdaysOnly = weekdaysOnly;
        rule.eveningBefore = eveningBefore;
        rule.untilOn = untilOn;
        return rule;
    }

    public Long getId() { return id; }

    public Long getUserId() { return userId; }

    public WeatherKind getKind() { return kind; }

    public int getThreshold() { return threshold; }

    public void setThreshold(int threshold) { this.threshold = threshold; }

    public String getAction() { return action; }

    public void setAction(String action) { this.action = action; }

    public String getNote() { return note; }

    public void setNote(String note) { this.note = note; }

    public LocalDate getOnDay() { return onDay; }

    public void setOnDay(LocalDate onDay) { this.onDay = onDay; }

    public String getPart() { return part; }

    public boolean isWeekdaysOnly() { return weekdaysOnly; }

    public void setWeekdaysOnly(boolean weekdaysOnly) { this.weekdaysOnly = weekdaysOnly; }

    public LocalTime getCheckAt() { return checkAt; }

    public void setCheckAt(LocalTime checkAt) { this.checkAt = checkAt; }

    public boolean isEveningBefore() { return eveningBefore; }

    public void setEveningBefore(boolean eveningBefore) { this.eveningBefore = eveningBefore; }

    public LocalDate getUntilOn() { return untilOn; }

    public void setUntilOn(LocalDate untilOn) { this.untilOn = untilOn; }

    public boolean isNextDayIfNot() { return nextDayIfNot; }

    public void setNextDayIfNot(boolean nextDayIfNot) { this.nextDayIfNot = nextDayIfNot; }

    public boolean isTellIfNot() { return tellIfNot; }

    public void setTellIfNot(boolean tellIfNot) { this.tellIfNot = tellIfNot; }

    public LocalDate getLastCheckedOn() { return lastCheckedOn; }

    public void setLastCheckedOn(LocalDate lastCheckedOn) { this.lastCheckedOn = lastCheckedOn; }
}
