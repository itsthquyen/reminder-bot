package vn.botnhacviec.bankstatement.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.botnhacviec.bankstatement.constants.StatementStatus;

import java.time.LocalDate;

/** Một lần nhập sao kê. */
@Entity
@Table(name = "statement_import")
public class StatementImport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "file_hash", nullable = false, length = 64)
    private String fileHash;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 12)
    private StatementStatus status = StatementStatus.DRAFT;

    @Column(name = "first_day", nullable = false)
    private LocalDate firstDay;

    @Column(name = "last_day", nullable = false)
    private LocalDate lastDay;

    @Column(name = "created_at", nullable = false)
    private long createdAt;

    @Column(name = "committed_at")
    private Long committedAt;

    protected StatementImport() {
    }

    public StatementImport(Long userId, String fileHash, LocalDate firstDay, LocalDate lastDay, long createdAt) {
        this.userId = userId;
        this.fileHash = fileHash;
        this.firstDay = firstDay;
        this.lastDay = lastDay;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }

    public Long getUserId() { return userId; }

    public String getFileHash() { return fileHash; }

    public StatementStatus getStatus() { return status; }

    public void setStatus(StatementStatus status) { this.status = status; }

    public LocalDate getFirstDay() { return firstDay; }

    public LocalDate getLastDay() { return lastDay; }

    public long getCreatedAt() { return createdAt; }

    public Long getCommittedAt() { return committedAt; }

    public void setCommittedAt(Long committedAt) { this.committedAt = committedAt; }
}
