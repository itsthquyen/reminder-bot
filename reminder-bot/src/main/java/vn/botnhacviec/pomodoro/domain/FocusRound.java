package vn.botnhacviec.pomodoro.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.common.repository.EncryptedTextConverter;

/** Một hiệp đã làm xong, để thống kê. */
@Entity
@Table(name = "focus_round")
public class FocusRound {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "task_enc", nullable = false, length = 1000)
    private String task;

    @Column(name = "started_at", nullable = false)
    private long startedAt;

    @Column(nullable = false)
    private int minutes;

    protected FocusRound() {
    }

    public FocusRound(Long userId, String task, long startedAt, int minutes) {
        this.userId = userId;
        this.task = task;
        this.startedAt = startedAt;
        this.minutes = minutes;
    }

    public String getTask() { return task; }

    public long getStartedAt() { return startedAt; }

    public int getMinutes() { return minutes; }
}
