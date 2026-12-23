package vn.botnhacviec.reminder.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Nhật ký mỗi lần gửi nhắc (thành công hay lỗi) để tra cứu khi có sự cố. */
@Entity
@Table(name = "delivery_log")
public class DeliveryLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reminder_id", nullable = false)
    private Long reminderId;

    @Column(name = "account_id")
    private Long accountId;

    @Column(name = "sent_at", nullable = false)
    private Instant sentAt;

    @Column(nullable = false)
    private boolean success;

    @Column(length = 1000)
    private String error;

    protected DeliveryLog() {
    }

    public DeliveryLog(Long reminderId, Long accountId, Instant sentAt, boolean success, String error) {
        this.reminderId = reminderId;
        this.accountId = accountId;
        this.sentAt = sentAt;
        this.success = success;
        this.error = error == null ? null : error.substring(0, Math.min(error.length(), 1000));
    }

    public Long getId() {
        return id;
    }

    public Long getReminderId() {
        return reminderId;
    }

    public Long getAccountId() {
        return accountId;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getError() {
        return error;
    }
}
