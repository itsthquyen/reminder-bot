package vn.botnhacviec.medicine.domain;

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
import vn.botnhacviec.medicine.constants.DoseStatus;

/** Một liều đã được nhắc. Thời điểm tính bằng giây UTC. */
@Entity
@Table(name = "medicine_dose_log")
public class DoseLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "medicine_id", nullable = false)
    private Long medicineId;

    @Column(name = "due_at", nullable = false)
    private long dueAt;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private DoseStatus status;

    @Column(name = "recorded_at")
    private Long recordedAt;

    protected DoseLog() {
    }

    public DoseLog(Long medicineId, long dueAt, DoseStatus status) {
        this.medicineId = medicineId;
        this.dueAt = dueAt;
        this.status = status;
    }

    public Long getMedicineId() { return medicineId; }

    public long getDueAt() { return dueAt; }

    public DoseStatus getStatus() { return status; }

    public void record(DoseStatus status, long at) {
        this.status = status;
        this.recordedAt = at;
    }

    public Long getRecordedAt() { return recordedAt; }
}
