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
import vn.botnhacviec.teamfund.constants.FundConstants;
import vn.botnhacviec.teamfund.constants.FundStatus;

import java.time.LocalDate;

/** Quỹ của một nhóm. */
@Entity
@Table(name = "team_fund")
public class TeamFund {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workspace_id", nullable = false)
    private Long workspaceId;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "name_enc", nullable = false, length = 800)
    private String name;

    /** Mỗi người đóng; 0 là quỹ có sẵn tiền, không thu. */
    @Column(nullable = false)
    private long amount;

    @Column(name = "due_on")
    private LocalDate dueOn;

    @Column(name = "treasurer_id", nullable = false)
    private Long treasurerId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 12)
    private FundStatus status = FundStatus.OPEN;

    @Column(nullable = false)
    private boolean monthly;

    /** Chỉ tính đã đóng từ ngày này. */
    @Column(name = "period_from", nullable = false)
    private LocalDate periodFrom;

    @Column(name = "remind_before", nullable = false)
    private int remindBefore = FundConstants.REMIND_BEFORE_DAYS;

    @Column(name = "reminded_on")
    private LocalDate remindedOn;

    @Column(name = "created_at", nullable = false)
    private long createdAt;
    @jakarta.persistence.Column(name="approval_limit")
    private Long approvalLimit;

    public Long getApprovalLimit() { return approvalLimit; }
    public void setApprovalLimit(long value) { approvalLimit=value; }

    protected TeamFund() {
    }

    public TeamFund(Long workspaceId, String name, long amount, Long treasurerId, LocalDate periodFrom, long createdAt) {
        this.workspaceId = workspaceId;
        this.name = name;
        this.amount = amount;
        this.treasurerId = treasurerId;
        this.periodFrom = periodFrom;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }

    public Long getWorkspaceId() { return workspaceId; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public long getAmount() { return amount; }

    public void setAmount(long amount) { this.amount = amount; }

    public LocalDate getDueOn() { return dueOn; }

    public void setDueOn(LocalDate dueOn) { this.dueOn = dueOn; }

    public Long getTreasurerId() { return treasurerId; }

    public void setTreasurerId(Long treasurerId) { this.treasurerId = treasurerId; }

    public FundStatus getStatus() { return status; }

    public void setStatus(FundStatus status) { this.status = status; }

    public boolean isMonthly() { return monthly; }

    public void setMonthly(boolean monthly) { this.monthly = monthly; }

    public LocalDate getPeriodFrom() { return periodFrom; }

    public void setPeriodFrom(LocalDate periodFrom) { this.periodFrom = periodFrom; }

    public int getRemindBefore() { return remindBefore; }

    public void setRemindBefore(int remindBefore) { this.remindBefore = remindBefore; }

    public LocalDate getRemindedOn() { return remindedOn; }

    public void setRemindedOn(LocalDate remindedOn) { this.remindedOn = remindedOn; }

    public long getCreatedAt() { return createdAt; }
}
