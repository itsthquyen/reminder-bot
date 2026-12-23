package vn.botnhacviec.medicine.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.common.repository.EncryptedTextConverter;
import vn.botnhacviec.medicine.constants.MedicineConstants;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Một loại thuốc đang uống. Giờ uống nằm ở lịch nhắc đi kèm. */
@Entity
@Table(name = "medicine")
public class Medicine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "name_enc", nullable = false, length = 1000)
    private String name;

    /** Thuốc của ai, null là của mình. */
    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "person_enc", length = 400)
    private String person;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "note_enc", length = 1000)
    private String note;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal dose = BigDecimal.ONE;

    @Column(nullable = false, length = 20)
    private String unit = MedicineConstants.DEFAULT_UNIT;

    /** null là không theo dõi số lượng còn. */
    @Column(precision = 10, scale = 2)
    private BigDecimal stock;

    @Column(name = "low_stock_days", nullable = false)
    private int lowStockDays = MedicineConstants.LOW_STOCK_DAYS;

    @Column(name = "end_on")
    private LocalDate endOn;

    @Column(name = "until_empty", nullable = false)
    private boolean untilEmpty;

    @Column(name = "every_days", nullable = false)
    private int everyDays = 1;

    @Column(name = "reminder_id")
    private Long reminderId;

    @Column(nullable = false)
    private boolean active = true;

    protected Medicine() {
    }

    public Medicine(Long userId, String name) {
        this.userId = userId;
        this.name = name;
    }

    public Long getId() { return id; }

    public Long getUserId() { return userId; }

    public String getName() { return name; }

    public String getPerson() { return person; }

    public void setPerson(String person) { this.person = person; }

    public String getNote() { return note; }

    public void setNote(String note) { this.note = note; }

    public BigDecimal getDose() { return dose; }

    public void setDose(BigDecimal dose) { this.dose = dose; }

    public String getUnit() { return unit; }

    public void setUnit(String unit) { this.unit = unit; }

    public BigDecimal getStock() { return stock; }

    public void setStock(BigDecimal stock) { this.stock = stock; }

    public int getLowStockDays() { return lowStockDays; }

    public void setLowStockDays(int lowStockDays) { this.lowStockDays = lowStockDays; }

    public LocalDate getEndOn() { return endOn; }

    public void setEndOn(LocalDate endOn) { this.endOn = endOn; }

    public boolean isUntilEmpty() { return untilEmpty; }

    public void setUntilEmpty(boolean untilEmpty) { this.untilEmpty = untilEmpty; }

    public int getEveryDays() { return everyDays; }

    public void setEveryDays(int everyDays) { this.everyDays = everyDays; }

    public Long getReminderId() { return reminderId; }

    public void setReminderId(Long reminderId) { this.reminderId = reminderId; }

    public boolean isActive() { return active; }

    public void setActive(boolean active) { this.active = active; }
}
