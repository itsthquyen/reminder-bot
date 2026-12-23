package vn.botnhacviec.marketprice.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.marketprice.constants.PriceConstants;

import java.time.LocalDate;
import java.time.LocalTime;

/** Giờ gửi giá mỗi sáng và lựa chọn đi kèm. */
@Entity
@Table(name = "price_watch_setting")
public class PriceWatchSetting {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "send_at", nullable = false)
    private LocalTime sendAt = PriceConstants.SEND_AT;

    @Column(name = "weekdays_only", nullable = false)
    private boolean weekdaysOnly;

    @Column(name = "big_only", nullable = false)
    private boolean bigOnly;

    @Column(name = "last_sent_on")
    private LocalDate lastSentOn;

    protected PriceWatchSetting() {
    }

    public PriceWatchSetting(Long userId) {
        this.userId = userId;
    }

    public LocalTime getSendAt() { return sendAt; }

    public void setSendAt(LocalTime sendAt) { this.sendAt = sendAt; }

    public boolean isWeekdaysOnly() { return weekdaysOnly; }

    public void setWeekdaysOnly(boolean weekdaysOnly) { this.weekdaysOnly = weekdaysOnly; }

    public boolean isBigOnly() { return bigOnly; }

    public void setBigOnly(boolean bigOnly) { this.bigOnly = bigOnly; }

    public LocalDate getLastSentOn() { return lastSentOn; }

    public void setLastSentOn(LocalDate lastSentOn) { this.lastSentOn = lastSentOn; }
}
