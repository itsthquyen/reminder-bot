package vn.botnhacviec.conversation.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Với nền tảng không có nút bấm (Zalo): bot gửi "1 = Xong, 2 = +10 phút…" và lưu danh sách lựa chọn ở đây.
 * Người dùng trả lời "1" → coi như bấm nút thứ nhất.
 */
@Entity
@Table(name = "pending_choice")
public class PendingChoice {

    @Id
    @Column(name = "account_id")
    private Long accountId;

    /** Dữ liệu các nút, ngăn cách bằng "|". */
    @Column(nullable = false, length = 1000)
    private String choices;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    protected PendingChoice() {
    }

    public PendingChoice(Long accountId, List<String> choices, Instant expiresAt) {
        this.accountId = accountId;
        this.choices = String.join("|", choices);
        this.expiresAt = expiresAt;
    }

    public Optional<String> pick(int number, Instant now) {
        if (expiresAt.isBefore(now)) {
            return Optional.empty();
        }
        List<String> list = Arrays.asList(choices.split("\\|"));
        return number >= 1 && number <= list.size() ? Optional.of(list.get(number - 1)) : Optional.empty();
    }

    public Long getAccountId() {
        return accountId;
    }
}
