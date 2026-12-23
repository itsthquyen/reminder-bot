package vn.botnhacviec.journal.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.common.repository.EncryptedTextConverter;

import java.time.LocalDate;

/** Một trang nhật ký; mỗi ngày một trang, viết thêm thì nối xuống dòng. */
@Entity
@Table(name = "journal_entry")
public class JournalEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "entry_date", nullable = false)
    private LocalDate day;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "content_enc", nullable = false, length = 20000)
    private String content;

    private Integer mood;

    @Column(name = "updated_at", nullable = false)
    private long updatedAt;

    protected JournalEntry() {
    }

    public JournalEntry(Long userId, LocalDate day, String content) {
        this.userId = userId;
        this.day = day;
        this.content = content;
    }

    public Long getId() { return id; }

    public LocalDate getDay() { return day; }

    public void setDay(LocalDate day) { this.day = day; }

    public String getContent() { return content; }

    public void setContent(String content) { this.content = content; }

    public Integer getMood() { return mood; }

    public void setMood(Integer mood) { this.mood = mood; }

    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
}
