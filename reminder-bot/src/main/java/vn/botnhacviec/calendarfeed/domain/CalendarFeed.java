package vn.botnhacviec.calendarfeed.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.common.repository.EncryptedTextConverter;

/** Đường dẫn lịch riêng của một người. Tra bằng mã băm, giữ bản mã hóa để gửi lại khi người dùng xin. */
@Entity
@Table(name = "calendar_feed")
public class CalendarFeed {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "token_enc", nullable = false, length = 400)
    private String token;

    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    @Column(name = "show_titles", nullable = false)
    private boolean showTitles = true;

    @Column(name = "with_timetable", nullable = false)
    private boolean withTimetable;

    @Column(name = "with_medicine", nullable = false)
    private boolean withMedicine = true;

    @Column(name = "created_at", nullable = false)
    private long createdAt;

    @Column(name = "last_read_at")
    private Long lastReadAt;

    protected CalendarFeed() {
    }

    public CalendarFeed(Long userId, String token, String tokenHash, long now) {
        this.userId = userId;
        renew(token, tokenHash, now);
    }

    public void renew(String newToken, String newHash, long now) {
        token = newToken;
        tokenHash = newHash;
        createdAt = now;
        lastReadAt = null;
    }

    public Long getUserId() { return userId; }

    public String getToken() { return token; }

    public boolean isShowTitles() { return showTitles; }

    public void setShowTitles(boolean showTitles) { this.showTitles = showTitles; }

    public boolean isWithTimetable() { return withTimetable; }

    public void setWithTimetable(boolean withTimetable) { this.withTimetable = withTimetable; }

    public boolean isWithMedicine() { return withMedicine; }

    public void setWithMedicine(boolean withMedicine) { this.withMedicine = withMedicine; }

    public long getCreatedAt() { return createdAt; }

    public Long getLastReadAt() { return lastReadAt; }

    public void setLastReadAt(Long lastReadAt) { this.lastReadAt = lastReadAt; }
}
