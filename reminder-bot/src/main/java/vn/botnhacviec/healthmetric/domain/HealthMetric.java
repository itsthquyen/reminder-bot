package vn.botnhacviec.healthmetric.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.botnhacviec.common.repository.EncryptedTextConverter;
import vn.botnhacviec.healthmetric.constants.HealthMetricKind;

import java.math.BigDecimal;

/** Một lần đo. Huyết áp ghi dạng 120/80. */
@Entity
@Table(name = "health_metric")
public class HealthMetric {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private HealthMetricKind kind;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "value_enc", nullable = false, length = 400)
    private String value;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "person_enc", length = 400)
    private String person;

    @Column(name = "measured_at", nullable = false)
    private long measuredAt;

    protected HealthMetric() {
    }

    public HealthMetric(Long userId, HealthMetricKind kind, String value, String person, long measuredAt) {
        this.userId = userId;
        this.kind = kind;
        this.value = value;
        this.person = person;
        this.measuredAt = measuredAt;
    }

    /** Số để so sánh; huyết áp lấy số trên. */
    public BigDecimal number() {
        return new BigDecimal(value.split("/")[0]);
    }

    public Long getId() { return id; }

    public Long getUserId() { return userId; }

    public HealthMetricKind getKind() { return kind; }

    public String getValue() { return value; }

    public void setValue(String value) { this.value = value; }

    public String getPerson() { return person; }

    public void setPerson(String person) { this.person = person; }

    public long getMeasuredAt() { return measuredAt; }

    public void setMeasuredAt(long measuredAt) { this.measuredAt = measuredAt; }
}
