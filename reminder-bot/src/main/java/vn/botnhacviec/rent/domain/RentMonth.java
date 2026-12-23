package vn.botnhacviec.rent.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

/** Số công tơ của một tháng. */
@Entity
@Table(name = "rent_month")
public class RentMonth {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_id", nullable = false)
    private Long roomId;

    /** Ngày 1 của tháng. */
    @Column(name = "bill_month", nullable = false)
    private LocalDate month;

    @Column(name = "electric_reading")
    private Integer electricReading;

    /** Người dùng nói thẳng số đã dùng thì khỏi trừ số cũ. */
    @Column(name = "electric_used")
    private Integer electricUsed;

    @Column(name = "water_reading")
    private Integer waterReading;

    @Column(name = "landlord_paid_on")
    private LocalDate landlordPaidOn;

    protected RentMonth() {
    }

    public RentMonth(Long roomId, LocalDate month) {
        this.roomId = roomId;
        this.month = month;
    }

    public Long getId() { return id; }

    public Long getRoomId() { return roomId; }

    public LocalDate getMonth() { return month; }

    public Integer getElectricReading() { return electricReading; }

    public void setElectricReading(Integer electricReading) { this.electricReading = electricReading; }

    public Integer getElectricUsed() { return electricUsed; }

    public void setElectricUsed(Integer electricUsed) { this.electricUsed = electricUsed; }

    public Integer getWaterReading() { return waterReading; }

    public void setWaterReading(Integer waterReading) { this.waterReading = waterReading; }

    public LocalDate getLandlordPaidOn() { return landlordPaidOn; }

    public void setLandlordPaidOn(LocalDate landlordPaidOn) { this.landlordPaidOn = landlordPaidOn; }
}
