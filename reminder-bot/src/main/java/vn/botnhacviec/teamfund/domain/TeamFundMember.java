package vn.botnhacviec.teamfund.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.common.repository.EncryptedTextConverter;

/** Một người trong quỹ; userId null là người bot chưa từng gặp. */
@Entity
@Table(name = "team_fund_member")
public class TeamFundMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fund_id", nullable = false)
    private Long fundId;

    @Column(name = "user_id")
    private Long userId;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "name_enc", nullable = false, length = 400)
    private String name;

    @Column(nullable = false)
    private boolean exempt;

    /** Khác mức chung, ví dụ đóng nửa. */
    @Column(name = "own_amount")
    private Long ownAmount;

    protected TeamFundMember() {
    }

    public TeamFundMember(Long fundId, Long userId, String name) {
        this.fundId = fundId;
        this.userId = userId;
        this.name = name;
    }

    public Long getId() { return id; }

    public Long getFundId() { return fundId; }

    public Long getUserId() { return userId; }

    public void setUserId(Long userId) { this.userId = userId; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public boolean isExempt() { return exempt; }

    public void setExempt(boolean exempt) { this.exempt = exempt; }

    public Long getOwnAmount() { return ownAmount; }

    public void setOwnAmount(Long ownAmount) { this.ownAmount = ownAmount; }
}
