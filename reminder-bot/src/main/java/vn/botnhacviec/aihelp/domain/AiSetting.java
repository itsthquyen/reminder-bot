package vn.botnhacviec.aihelp.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.aihelp.constants.AiHelpConstants;

/** Người dùng có cho gửi câu khó cho AI không. */
@Entity
@Table(name = "ai_setting")
public class AiSetting {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "daily_limit", nullable = false)
    private int dailyLimit = AiHelpConstants.DAILY_LIMIT;

    @Column(name = "exclude_money", nullable = false)
    private boolean excludeMoney;

    protected AiSetting() {
    }

    public AiSetting(Long userId) {
        this.userId = userId;
    }

    public boolean isEnabled() { return enabled; }

    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public int getDailyLimit() { return dailyLimit; }

    public void setDailyLimit(int dailyLimit) { this.dailyLimit = dailyLimit; }

    public boolean isExcludeMoney() { return excludeMoney; }

    public void setExcludeMoney(boolean excludeMoney) { this.excludeMoney = excludeMoney; }
}
