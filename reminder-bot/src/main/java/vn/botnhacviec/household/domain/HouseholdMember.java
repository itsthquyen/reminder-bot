package vn.botnhacviec.household.domain;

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
import vn.botnhacviec.household.constants.HouseholdRole;

/** Một người trong ví chung. */
@Entity
@Table(name = "household_member")
public class HouseholdMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "household_id", nullable = false)
    private Long householdId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "name_enc", nullable = false, length = 400)
    private String name;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    private HouseholdRole role;

    /** Báo khi người khác ghi khoản từ mức này trở lên. */
    @Column(name = "alert_above")
    private Long alertAbove;

    /** Câu chi trơn ghi thẳng vào ví này. */
    @Column(name = "writes_default", nullable = false)
    private boolean writesDefault;

    @Column(name = "used_at", nullable = false)
    private long usedAt;

    protected HouseholdMember() {
    }

    public HouseholdMember(Long householdId, Long userId, String name, HouseholdRole role, long usedAt) {
        this.householdId = householdId;
        this.userId = userId;
        this.name = name;
        this.role = role;
        this.usedAt = usedAt;
    }

    public Long getId() { return id; }

    public Long getHouseholdId() { return householdId; }

    public Long getUserId() { return userId; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public HouseholdRole getRole() { return role; }

    public void setRole(HouseholdRole role) { this.role = role; }

    public Long getAlertAbove() { return alertAbove; }

    public void setAlertAbove(Long alertAbove) { this.alertAbove = alertAbove; }

    public boolean isWritesDefault() { return writesDefault; }

    public void setWritesDefault(boolean writesDefault) { this.writesDefault = writesDefault; }

    public long getUsedAt() { return usedAt; }

    public void setUsedAt(long usedAt) { this.usedAt = usedAt; }
}
