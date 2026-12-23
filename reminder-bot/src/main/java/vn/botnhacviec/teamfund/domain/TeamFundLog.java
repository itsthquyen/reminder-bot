package vn.botnhacviec.teamfund.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.common.repository.EncryptedTextConverter;

/** Một dòng lịch sử sửa. */
@Entity
@Table(name = "team_fund_log")
public class TeamFundLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fund_id", nullable = false)
    private Long fundId;

    @Column(name = "at_time", nullable = false)
    private long at;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "text_enc", nullable = false, length = 2000)
    private String text;

    protected TeamFundLog() {
    }

    public TeamFundLog(Long fundId, long at, String text) {
        this.fundId = fundId;
        this.at = at;
        this.text = text;
    }

    public Long getId() { return id; }

    public Long getFundId() { return fundId; }

    public long getAt() { return at; }

    public String getText() { return text; }
}
