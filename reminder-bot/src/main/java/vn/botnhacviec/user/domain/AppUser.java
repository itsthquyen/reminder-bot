package vn.botnhacviec.user.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

@Entity
@Table(name = "app_user")
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "display_name", length = 200)
    private String displayName;

    @Column(length = 200)
    private String email;

    @Column(nullable = false, length = 50)
    private String timezone;

    @Column(name = "digest_time")
    private LocalTime digestTime;

    @Column(name = "last_digest_on")
    private LocalDate lastDigestOn;

    @Column(name = "briefing_morning")
    private LocalTime briefingMorning;
    @Column(name = "briefing_evening")
    private LocalTime briefingEvening;
    @Column(name = "last_evening_on")
    private LocalDate lastEveningOn;

    public LocalTime getBriefingMorning() { return briefingMorning; }
    public LocalTime getBriefingEvening() { return briefingEvening; }
    public LocalDate getLastEveningOn() { return lastEveningOn; }
    public void setLastEveningOn(LocalDate date) { lastEveningOn = date; }
    public void setBriefing(LocalTime morning, LocalTime evening) {
        briefingMorning = morning;
        briefingEvening = evening;
    }

    @Column(name = "quiet_from")
    private LocalTime quietFrom;

    @Column(name = "quiet_to")
    private LocalTime quietTo;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected AppUser() {
    }

    public AppUser(String displayName, String timezone, LocalTime digestTime, Instant createdAt) {
        this.displayName = displayName;
        this.timezone = timezone;
        this.digestTime = digestTime;
        this.createdAt = createdAt;
    }

    public ZoneId zone() {
        return ZoneId.of(timezone);
    }

    /** Giờ {@code t} có nằm trong giờ yên lặng không (hỗ trợ khoảng qua nửa đêm, vd 23:00–06:00). */
    public boolean isQuiet(LocalTime t) {
        if (quietFrom == null || quietTo == null || quietFrom.equals(quietTo)) {
            return false;
        }
        if (quietFrom.isBefore(quietTo)) {
            return !t.isBefore(quietFrom) && t.isBefore(quietTo);
        }
        return !t.isBefore(quietFrom) || t.isBefore(quietTo);
    }

    public Long getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getEmail() {
        return email;
    }

    public String getTimezone() {
        return timezone;
    }

    public void setTimezone(String timezone) {
        this.timezone = timezone;
    }

    public LocalTime getDigestTime() {
        return digestTime;
    }

    public void setDigestTime(LocalTime digestTime) {
        this.digestTime = digestTime;
    }

    public LocalDate getLastDigestOn() {
        return lastDigestOn;
    }

    public void setLastDigestOn(LocalDate lastDigestOn) {
        this.lastDigestOn = lastDigestOn;
    }

    public LocalTime getQuietFrom() {
        return quietFrom;
    }

    public LocalTime getQuietTo() {
        return quietTo;
    }

    public void setQuiet(LocalTime from, LocalTime to) {
        this.quietFrom = from;
        this.quietTo = to;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
