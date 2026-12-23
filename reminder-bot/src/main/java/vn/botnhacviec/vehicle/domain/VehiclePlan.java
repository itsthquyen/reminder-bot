package vn.botnhacviec.vehicle.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.vehicle.constants.VehicleConstants;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

/** Một việc bảo dưỡng lặp lại, hoặc một loại giấy tờ có hạn. */
@Entity
@Table(name = "vehicle_plan")
public class VehiclePlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "vehicle_id", nullable = false)
    private Long vehicleId;

    @Column(nullable = false, length = 60)
    private String kind;

    @Column(nullable = false)
    private boolean papers;

    @Column(name = "every_km")
    private Integer everyKm;

    @Column(name = "every_months")
    private Integer everyMonths;

    @Column(name = "last_km")
    private Integer lastKm;

    @Column(name = "last_on")
    private LocalDate lastOn;

    @Column(name = "due_on")
    private LocalDate dueOn;

    @Column(name = "before_days", nullable = false, length = 40)
    private String beforeDays;

    @Column(name = "warned_for", length = 60)
    private String warnedFor;

    protected VehiclePlan() {
    }

    public VehiclePlan(Long vehicleId, String kind, boolean papers) {
        this.vehicleId = vehicleId;
        this.kind = kind;
        this.papers = papers;
        this.beforeDays = papers ? VehicleConstants.PAPER_BEFORE_DAYS : VehicleConstants.SERVICE_BEFORE_DAYS;
    }

    public Integer nextKm() {
        return everyKm == null || lastKm == null ? null : Integer.valueOf(lastKm + everyKm);
    }

    public LocalDate nextOn() {
        return papers ? dueOn : everyMonths == null || lastOn == null ? null : lastOn.plusMonths(everyMonths);
    }

    public List<Integer> warnDays() {
        return Arrays.stream(beforeDays.split(",")).map(Integer::valueOf).sorted(java.util.Comparator.reverseOrder()).toList();
    }

    public Long getId() { return id; }

    public Long getVehicleId() { return vehicleId; }

    public String getKind() { return kind; }

    public boolean isPapers() { return papers; }

    public Integer getEveryKm() { return everyKm; }

    public void setEveryKm(Integer everyKm) { this.everyKm = everyKm; }

    public void setEveryMonths(Integer everyMonths) { this.everyMonths = everyMonths; }

    public Integer getLastKm() { return lastKm; }

    public void setLastKm(Integer lastKm) { this.lastKm = lastKm; }

    public LocalDate getLastOn() { return lastOn; }

    public void setLastOn(LocalDate lastOn) { this.lastOn = lastOn; }

    public LocalDate getDueOn() { return dueOn; }

    public void setDueOn(LocalDate dueOn) { this.dueOn = dueOn; }

    public void setBeforeDays(String beforeDays) { this.beforeDays = beforeDays; }

    public String getWarnedFor() { return warnedFor; }

    public void setWarnedFor(String warnedFor) { this.warnedFor = warnedFor; }
}
