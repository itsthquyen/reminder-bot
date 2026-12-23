package vn.botnhacviec.vehicle.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.common.repository.EncryptedTextConverter;
import vn.botnhacviec.vehicle.constants.VehicleConstants;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "vehicle")
public class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "name_enc", nullable = false, length = 1000)
    private String name;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "plate_enc", length = 400)
    private String plate;

    /** Số km lần cuối người dùng báo. */
    private Integer odometer;

    @Column(name = "odometer_on")
    private LocalDate odometerOn;

    @Column(name = "monthly_km")
    private Integer monthlyKm;

    @Column(name = "ask_monthly", nullable = false)
    private boolean askMonthly;

    @Column(name = "last_asked_on")
    private LocalDate lastAskedOn;

    protected Vehicle() {
    }

    public Vehicle(Long userId, String name) {
        this.userId = userId;
        this.name = name;
    }

    /** Số km đoán cho hôm nay, null nếu chưa bao giờ báo số km. */
    public Integer estimate(LocalDate today) {
        if (odometer == null) return null;
        long days = Math.max(0, ChronoUnit.DAYS.between(odometerOn, today));
        return odometer + (int) (days * (monthlyKm == null ? VehicleConstants.GUESS_MONTHLY_KM : monthlyKm) / VehicleConstants.DAYS_PER_MONTH);
    }

    public void drive(int km, LocalDate day) {
        odometer = km;
        odometerOn = day;
    }

    public Long getId() { return id; }

    public Long getUserId() { return userId; }

    public String getName() { return name; }

    public String getPlate() { return plate; }

    public void setPlate(String plate) { this.plate = plate; }

    public Integer getOdometer() { return odometer; }

    public void setMonthlyKm(Integer monthlyKm) { this.monthlyKm = monthlyKm; }

    public boolean isAskMonthly() { return askMonthly; }

    public void setAskMonthly(boolean askMonthly) { this.askMonthly = askMonthly; }

    public LocalDate getLastAskedOn() { return lastAskedOn; }

    public void setLastAskedOn(LocalDate lastAskedOn) { this.lastAskedOn = lastAskedOn; }
}
