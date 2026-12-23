package vn.botnhacviec.pomodoro.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Số phút muốn tập trung mỗi ngày. */
@Entity
@Table(name = "focus_goal")
public class FocusGoal {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "daily_minutes", nullable = false)
    private int dailyMinutes;

    protected FocusGoal() {
    }

    public FocusGoal(Long userId, int dailyMinutes) {
        this.userId = userId;
        this.dailyMinutes = dailyMinutes;
    }

    public int getDailyMinutes() { return dailyMinutes; }
}
