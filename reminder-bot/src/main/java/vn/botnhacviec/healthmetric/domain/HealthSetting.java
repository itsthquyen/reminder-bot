package vn.botnhacviec.healthmetric.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.common.repository.EncryptedTextConverter;

/** Mục tiêu và lựa chọn theo dõi sức khỏe. */
@Entity
@Table(name = "health_setting")
public class HealthSetting {

    public static final int DEFAULT_CUP_ML = 250;

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "cup_ml", nullable = false)
    private int cupMl = DEFAULT_CUP_ML;

    @Column(name = "water_goal_ml")
    private Integer waterGoalMl;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "weight_goal_enc", length = 400)
    private String weightGoal;

    @Column(name = "water_reminder_id")
    private Long waterReminderId;

    @Column(name = "quiet_evening", nullable = false)
    private boolean quietEvening;

    protected HealthSetting() {
    }

    public HealthSetting(Long userId) {
        this.userId = userId;
    }

    public int getCupMl() { return cupMl; }

    public void setCupMl(int cupMl) { this.cupMl = cupMl; }

    public Integer getWaterGoalMl() { return waterGoalMl; }

    public void setWaterGoalMl(Integer waterGoalMl) { this.waterGoalMl = waterGoalMl; }

    public String getWeightGoal() { return weightGoal; }

    public void setWeightGoal(String weightGoal) { this.weightGoal = weightGoal; }

    public Long getWaterReminderId() { return waterReminderId; }

    public void setWaterReminderId(Long waterReminderId) { this.waterReminderId = waterReminderId; }

    public void setQuietEvening(boolean quietEvening) { this.quietEvening = quietEvening; }
}
