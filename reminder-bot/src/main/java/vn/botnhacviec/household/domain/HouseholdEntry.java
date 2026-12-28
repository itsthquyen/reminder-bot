package vn.botnhacviec.household.domain;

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
import vn.botnhacviec.household.constants.HouseholdEntryKind;

import java.time.LocalDate;

/** Một khoản chi hoặc góp vào ví chung. */
@Entity
@Table(name = "household_entry")
public class HouseholdEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "household_id", nullable = false)
    private Long householdId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 12)
    private HouseholdEntryKind kind;

    @Column(nullable = false)
    private long amount;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "label_enc", length = 800)
    private String label;

    @Column(length = 40)
    private String category;

    @Column(name = "booked_on", nullable = false)
    private LocalDate day;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    /** Giữ tên cả khi người ghi đã rời ví. */
    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "author_enc", nullable = false, length = 400)
    private String author;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "payer_enc", nullable = false, length = 400)
    private String payer;

    protected HouseholdEntry() {
    }

    public HouseholdEntry(Long householdId, HouseholdEntryKind kind, long amount, String label, String category, LocalDate day,
            Long createdBy, String author, String payer) {
        this.householdId = householdId;
        this.kind = kind;
        this.amount = amount;
        this.label = label;
        this.category = category;
        this.day = day;
        this.createdBy = createdBy;
        this.author = author;
        this.payer = payer;
    }

    public Long getId() { return id; }

    public Long getHouseholdId() { return householdId; }

    public HouseholdEntryKind getKind() { return kind; }

    public long getAmount() { return amount; }

    public void setAmount(long amount) { this.amount = amount; }

    public String getLabel() { return label; }

    public void setLabel(String label) { this.label = label; }

    public String getCategory() { return category; }

    public void setCategory(String category) { this.category = category; }

    public LocalDate getDay() { return day; }

    public Long getCreatedBy() { return createdBy; }

    public String getAuthor() { return author; }

    public String getPayer() { return payer; }

    public void setPayer(String payer) { this.payer = payer; }
}
