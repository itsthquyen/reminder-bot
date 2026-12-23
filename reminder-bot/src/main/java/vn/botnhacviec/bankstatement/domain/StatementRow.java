package vn.botnhacviec.bankstatement.domain;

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
import vn.botnhacviec.bankstatement.constants.StatementRowKind;
import vn.botnhacviec.bankstatement.constants.StatementRowState;
import vn.botnhacviec.common.repository.EncryptedTextConverter;

import java.time.LocalDate;

/** Một dòng sao kê. */
@Entity
@Table(name = "statement_row")
public class StatementRow {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "import_id", nullable = false)
    private Long importId;

    @Column(name = "row_no", nullable = false)
    private int rowNo;

    @Column(name = "booked_on", nullable = false)
    private LocalDate day;

    @Column(nullable = false)
    private long amount;

    @Column(nullable = false)
    private boolean outgoing;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "description_enc", nullable = false, length = 2800)
    private String description;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "merchant_enc", nullable = false, length = 600)
    private String merchant;

    /** null là chưa rõ nhóm. */
    @Column(length = 40)
    private String category;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private StatementRowKind kind = StatementRowKind.NORMAL;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 12)
    private StatementRowState state = StatementRowState.READY;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "person_enc", length = 400)
    private String person;

    @Column(nullable = false, length = 64)
    private String fingerprint;

    @Column(name = "entry_id")
    private Long entryId;

    protected StatementRow() {
    }

    public StatementRow(Long importId, int rowNo, LocalDate day, long amount, boolean outgoing, String description, String merchant, String fingerprint) {
        this.importId = importId;
        this.rowNo = rowNo;
        this.day = day;
        this.amount = amount;
        this.outgoing = outgoing;
        this.description = description;
        this.merchant = merchant;
        this.fingerprint = fingerprint;
    }

    public boolean ready() {
        return state == StatementRowState.READY;
    }

    public Long getId() { return id; }

    public Long getImportId() { return importId; }

    public int getRowNo() { return rowNo; }

    public LocalDate getDay() { return day; }

    public long getAmount() { return amount; }

    public boolean isOutgoing() { return outgoing; }

    public String getDescription() { return description; }

    public String getMerchant() { return merchant; }

    public String getCategory() { return category; }

    public void setCategory(String category) { this.category = category; }

    public StatementRowKind getKind() { return kind; }

    public void setKind(StatementRowKind kind) { this.kind = kind; }

    public StatementRowState getState() { return state; }

    public void setState(StatementRowState state) { this.state = state; }

    public String getPerson() { return person; }

    public void setPerson(String person) { this.person = person; }

    public String getFingerprint() { return fingerprint; }

    public Long getEntryId() { return entryId; }

    public void setEntryId(Long entryId) { this.entryId = entryId; }
}
