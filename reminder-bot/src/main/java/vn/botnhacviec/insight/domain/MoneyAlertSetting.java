package vn.botnhacviec.insight.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.common.repository.EncryptedTextConverter;
import vn.botnhacviec.insight.constants.InsightConstants;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Lựa chọn của một người về báo hạn mức, tổng kết tuần và chi bất thường. */
@Entity
@Table(name = "budget_alert_setting")
public class MoneyAlertSetting {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(nullable = false)
    private int percent = InsightConstants.ALERT_PERCENT;

    @Column(name = "once_only", nullable = false)
    private boolean onceOnly;

    /** 1 = thứ Hai … 7 = Chủ nhật; null là tắt tổng kết tuần. */
    @Column(name = "weekly_day")
    private Integer weeklyDay;

    @Column(name = "weekly_at")
    private LocalTime weeklyAt;

    @Column(name = "last_weekly_on")
    private LocalDate lastWeeklyOn;

    @Column(name = "monthly_on", nullable = false)
    private boolean monthlyOn;

    @Column(name = "last_monthly_on")
    private LocalDate lastMonthlyOn;

    @Column(name = "weekly_short", nullable = false)
    private boolean weeklyShort;

    @Column(nullable = false)
    private boolean unusual = true;

    @Column(name = "unusual_percent", nullable = false)
    private int unusualPercent = InsightConstants.UNUSUAL_PERCENT;

    @Column(name = "unusual_min", nullable = false)
    private long unusualMin = InsightConstants.UNUSUAL_MIN_DIFFERENCE;

    @Column(name = "unusual_months", nullable = false)
    private int unusualMonths = InsightConstants.HISTORY_MONTHS;

    @Column(name = "unusual_now", nullable = false)
    private boolean unusualNow;

    @Column(name = "only_categories", length = 400)
    private String onlyCategories;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "excluded_enc", length = 1000)
    private String excluded;

    protected MoneyAlertSetting() {
    }

    public MoneyAlertSetting(Long userId) {
        this.userId = userId;
    }

    public Long getUserId() { return userId; }

    public boolean isMonthlyOn() { return monthlyOn; }

    public void setMonthlyOn(boolean monthlyOn) { this.monthlyOn = monthlyOn; }

    public LocalDate getLastMonthlyOn() { return lastMonthlyOn; }

    public int getPercent() { return percent; }

    public void setPercent(int percent) { this.percent = percent; }

    public boolean isOnceOnly() { return onceOnly; }

    public void setOnceOnly(boolean onceOnly) { this.onceOnly = onceOnly; }

    public Integer getWeeklyDay() { return weeklyDay; }

    public void setWeeklyDay(Integer weeklyDay) { this.weeklyDay = weeklyDay; }

    public LocalTime getWeeklyAt() { return weeklyAt == null ? InsightConstants.WEEKLY_AT : weeklyAt; }

    public void setWeeklyAt(LocalTime weeklyAt) { this.weeklyAt = weeklyAt; }

    public LocalDate getLastWeeklyOn() { return lastWeeklyOn; }

    public void setLastWeeklyOn(LocalDate lastWeeklyOn) { this.lastWeeklyOn = lastWeeklyOn; }

    public boolean isWeeklyShort() { return weeklyShort; }

    public void setWeeklyShort(boolean weeklyShort) { this.weeklyShort = weeklyShort; }

    public boolean isUnusual() { return unusual; }

    public void setUnusual(boolean unusual) { this.unusual = unusual; }

    public int getUnusualPercent() { return unusualPercent; }

    public void setUnusualPercent(int unusualPercent) { this.unusualPercent = unusualPercent; }

    public long getUnusualMin() { return unusualMin; }

    public void setUnusualMin(long unusualMin) { this.unusualMin = unusualMin; }

    public int getUnusualMonths() { return unusualMonths; }

    public void setUnusualMonths(int unusualMonths) { this.unusualMonths = unusualMonths; }

    public boolean isUnusualNow() { return unusualNow; }

    public void setUnusualNow(boolean unusualNow) { this.unusualNow = unusualNow; }

    /** Rỗng là theo dõi mọi nhóm. */
    public List<String> getOnlyCategories() { return split(onlyCategories); }

    public void setOnlyCategories(List<String> categories) { this.onlyCategories = join(categories); }

    /** Các cụm từ của khoản không tính khi so sánh, ví dụ “tiền nhà”. */
    public List<String> getExcluded() { return split(excluded); }

    public void setExcluded(List<String> phrases) { this.excluded = join(phrases); }

    private static List<String> split(String text) {
        return text == null || text.isBlank() ? List.of() : List.of(text.split(InsightConstants.LIST_SEPARATOR));
    }

    private static String join(List<String> values) {
        return values.isEmpty() ? null : String.join(InsightConstants.LIST_SEPARATOR, values);
    }
}
