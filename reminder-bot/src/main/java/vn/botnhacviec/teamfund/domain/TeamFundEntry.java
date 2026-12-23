package vn.botnhacviec.teamfund.domain;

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
import vn.botnhacviec.teamfund.constants.FundEntryKind;
import vn.botnhacviec.teamfund.constants.FundEntryStatus;

import java.time.LocalDate;

/** Một lần đóng, chi, trả lại hoặc ứng. */
@Entity
@Table(name = "team_fund_entry")
public class TeamFundEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fund_id", nullable = false)
    private Long fundId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 12)
    private FundEntryKind kind;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 12)
    private FundEntryStatus status;

    @Column(name = "member_id")
    private Long memberId;

    @Column(nullable = false)
    private long amount;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "label_enc", length = 800)
    private String label;

    @Column(name = "booked_on", nullable = false)
    private LocalDate day;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    protected TeamFundEntry() {
    }

    public TeamFundEntry(Long fundId, FundEntryKind kind, FundEntryStatus status, Long memberId, long amount, String label, LocalDate day, Long createdBy) {
        this.fundId = fundId;
        this.kind = kind;
        this.status = status;
        this.memberId = memberId;
        this.amount = amount;
        this.label = label;
        this.day = day;
        this.createdBy = createdBy;
    }

    public Long getId() { return id; }

    public Long getFundId() { return fundId; }

    public FundEntryKind getKind() { return kind; }

    public FundEntryStatus getStatus() { return status; }

    public void setStatus(FundEntryStatus status) { this.status = status; }

    public Long getMemberId() { return memberId; }

    public void setMemberId(Long memberId) { this.memberId = memberId; }

    public long getAmount() { return amount; }

    public void setAmount(long amount) { this.amount = amount; }

    public String getLabel() { return label; }

    public void setLabel(String label) { this.label = label; }

    public LocalDate getDay() { return day; }

    public Long getCreatedBy() { return createdBy; }
}
