package vn.botnhacviec.rent.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.rent.constants.RentConstants;

import java.time.LocalDate;

/** Phần của một người trong một tháng, khi khác cách chia đều. */
@Entity
@Table(name = "rent_share")
public class RentShare {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "month_id", nullable = false)
    private Long monthId;

    @Column(name = "person_id", nullable = false)
    private Long personId;

    @Column(name = "ratio_percent", nullable = false)
    private int ratioPercent = RentConstants.FULL_RATIO;

    @Column(name = "from_day", nullable = false)
    private int fromDay = 1;

    @Column(nullable = false)
    private long extra;

    @Column(name = "paid_on")
    private LocalDate paidOn;

    @Column(name = "debt_id")
    private Long debtId;

    protected RentShare() {
    }

    public RentShare(Long monthId, Long personId) {
        this.monthId = monthId;
        this.personId = personId;
    }

    public Long getId() { return id; }

    public Long getMonthId() { return monthId; }

    public Long getPersonId() { return personId; }

    public int getRatioPercent() { return ratioPercent; }

    public void setRatioPercent(int ratioPercent) { this.ratioPercent = ratioPercent; }

    public int getFromDay() { return fromDay; }

    public void setFromDay(int fromDay) { this.fromDay = fromDay; }

    public long getExtra() { return extra; }

    public void setExtra(long extra) { this.extra = extra; }

    public LocalDate getPaidOn() { return paidOn; }

    public void setPaidOn(LocalDate paidOn) { this.paidOn = paidOn; }

    public Long getDebtId() { return debtId; }

    public void setDebtId(Long debtId) { this.debtId = debtId; }
}
