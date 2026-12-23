package vn.botnhacviec.household.domain;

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
import vn.botnhacviec.household.constants.HouseholdRole;

/** Mã mời dùng một lần; chỉ lưu dấu vết của mã. */
@Entity
@Table(name = "household_invite")
public class HouseholdInvite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "household_id", nullable = false)
    private Long householdId;

    @Column(name = "code_hash", nullable = false, length = 64)
    private String codeHash;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    private HouseholdRole role;

    @Column(name = "expires_at", nullable = false)
    private long expiresAt;

    @Column(nullable = false)
    private boolean closed;

    protected HouseholdInvite() {
    }

    public HouseholdInvite(Long householdId, String codeHash, HouseholdRole role, long expiresAt) {
        this.householdId = householdId;
        this.codeHash = codeHash;
        this.role = role;
        this.expiresAt = expiresAt;
    }

    public Long getId() { return id; }

    public Long getHouseholdId() { return householdId; }

    public String getCodeHash() { return codeHash; }

    public HouseholdRole getRole() { return role; }

    public long getExpiresAt() { return expiresAt; }

    public boolean isClosed() { return closed; }

    public void setClosed(boolean closed) { this.closed = closed; }
}
