package vn.botnhacviec.weatheralert.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.common.repository.EncryptedTextConverter;
import vn.botnhacviec.weatheralert.constants.WeatherAlertConstants;

import java.time.LocalDate;

/** Lựa chọn báo mưa trước giờ đi, giờ về. */
@Entity
@Table(name = "rain_alert_setting")
public class RainAlertSetting {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "before_minutes", nullable = false)
    private int beforeMinutes = WeatherAlertConstants.RAIN_BEFORE_MINUTES;

    @Column(name = "heavy_only", nullable = false)
    private boolean heavyOnly;

    @Column(length = 40)
    private String vehicle;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "home_enc", length = 1000)
    private String home;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "work_enc", length = 1000)
    private String work;

    @Column(name = "skip_on")
    private LocalDate skipOn;

    @Column(name = "warned_day")
    private LocalDate warnedDay;

    protected RainAlertSetting() {
    }

    public RainAlertSetting(Long userId) {
        this.userId = userId;
    }

    public Long getUserId() { return userId; }

    public boolean isEnabled() { return enabled; }

    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public int getBeforeMinutes() { return beforeMinutes; }

    public void setBeforeMinutes(int beforeMinutes) { this.beforeMinutes = beforeMinutes; }

    public boolean isHeavyOnly() { return heavyOnly; }

    public void setHeavyOnly(boolean heavyOnly) { this.heavyOnly = heavyOnly; }

    public String getVehicle() { return vehicle; }

    public void setVehicle(String vehicle) { this.vehicle = vehicle; }

    public String getHome() { return home; }

    public void setHome(String home) { this.home = home; }

    public String getWork() { return work; }

    public void setWork(String work) { this.work = work; }

    public LocalDate getSkipOn() { return skipOn; }

    public void setSkipOn(LocalDate skipOn) { this.skipOn = skipOn; }

    public LocalDate getWarnedDay() { return warnedDay; }

    public void setWarnedDay(LocalDate warnedDay) { this.warnedDay = warnedDay; }
}
