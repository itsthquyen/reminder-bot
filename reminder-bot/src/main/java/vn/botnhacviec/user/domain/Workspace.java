package vn.botnhacviec.user.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;

/** Không gian làm việc: cá nhân, nhóm hoặc trung tâm. Mọi dữ liệu nghiệp vụ thuộc về một workspace. */
@Entity
@Table(name = "workspace")
public class Workspace {

    public enum Type { PERSONAL, GROUP, CENTER }

    public enum Plan { FREE, PRO, TUTOR, CENTER_S, CENTER_M }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Type type;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "owner_id", nullable = false)
    private Long ownerId;

    @Column(nullable = false, length = 50)
    private String timezone;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 30)
    private Plan plan = Plan.FREE;

    @Column(name = "plan_expires_at")
    private Instant planExpiresAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "last_weekly_on")
    private LocalDate lastWeeklyOn;

    protected Workspace() {
    }

    public LocalDate getLastWeeklyOn() {
        return lastWeeklyOn;
    }

    public void setLastWeeklyOn(LocalDate d) {
        this.lastWeeklyOn = d;
    }

    public void rename(String name) {
        if (name != null && !name.isBlank()) {
            this.name = name.length() > 200 ? name.substring(0, 200) : name;
        }
    }

    public java.time.ZoneId zone() {
        return java.time.ZoneId.of(timezone);
    }

    public Workspace(Type type, String name, Long ownerId, String timezone, Instant createdAt) {
        this.type = type;
        this.name = name;
        this.ownerId = ownerId;
        this.timezone = timezone;
        this.createdAt = createdAt;
    }

    /** Gói đang có hiệu lực (gói trả phí hết hạn thì coi như FREE). */
    public Plan effectivePlan(Instant now) {
        if (plan != Plan.FREE && planExpiresAt != null && planExpiresAt.isBefore(now)) {
            return Plan.FREE;
        }
        return plan;
    }

    public Long getId() {
        return id;
    }

    public Type getType() {
        return type;
    }

    public String getName() {
        return name;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public String getTimezone() {
        return timezone;
    }

    public Plan getPlan() {
        return plan;
    }

    public void setPlan(Plan plan, Instant expiresAt) {
        this.plan = plan;
        this.planExpiresAt = expiresAt;
    }

    public Instant getPlanExpiresAt() {
        return planExpiresAt;
    }
}
