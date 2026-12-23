package vn.botnhacviec.vehicle.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.common.repository.EncryptedTextConverter;

import java.time.LocalDate;

/** Một lần bảo dưỡng đã làm. */
@Entity
@Table(name = "vehicle_service_log")
public class ServiceLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "vehicle_id", nullable = false)
    private Long vehicleId;

    @Column(nullable = false, length = 60)
    private String kind;

    @Column(name = "done_on", nullable = false)
    private LocalDate doneOn;

    private Integer km;

    private Long cost;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "note_enc", length = 1000)
    private String note;

    protected ServiceLog() {
    }

    public ServiceLog(Long vehicleId, String kind, LocalDate doneOn, Integer km) {
        this.vehicleId = vehicleId;
        this.kind = kind;
        this.doneOn = doneOn;
        this.km = km;
    }

    public String getKind() { return kind; }

    public LocalDate getDoneOn() { return doneOn; }

    public Integer getKm() { return km; }

    public void setKm(Integer km) { this.km = km; }

    public Long getCost() { return cost; }

    public void setCost(Long cost) { this.cost = cost; }

    public void setNote(String note) { this.note = note; }
}
