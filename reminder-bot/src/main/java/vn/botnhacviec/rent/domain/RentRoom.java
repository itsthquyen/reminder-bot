package vn.botnhacviec.rent.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.common.repository.EncryptedTextConverter;
import vn.botnhacviec.rent.constants.RentConstants;

import java.time.LocalDate;

/** Một phòng đang thuê và cách tính tiền. */
@Entity
@Table(name = "rent_room")
public class RentRoom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 60)
    private String name;

    @Column(nullable = false)
    private long rent;

    /** Giá mới, áp dụng từ nextRentFrom. */
    @Column(name = "next_rent")
    private Long nextRent;

    @Column(name = "next_rent_from")
    private LocalDate nextRentFrom;

    @Column(name = "electric_price")
    private Long electricPrice;

    /** Giá mỗi khối; chỉ một trong hai cách tính nước có giá trị. */
    @Column(name = "water_price")
    private Long waterPrice;

    @Column(name = "water_per_person")
    private Long waterPerPerson;

    @Column(name = "service_fee", nullable = false)
    private long serviceFee;

    @Column(name = "internet_fee", nullable = false)
    private long internetFee;

    @Column(name = "trash_fee", nullable = false)
    private long trashFee;

    /** 0 là chưa biết. */
    @Column(name = "people_count", nullable = false)
    private int peopleCount;

    private Long deposit;

    @Column(name = "due_day")
    private Integer dueDay;

    @Column(name = "remind_before", nullable = false)
    private int remindBefore = RentConstants.REMIND_BEFORE_DAYS;

    @Column(name = "reminded_for")
    private LocalDate remindedFor;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "landlord_enc", length = 400)
    private String landlord;

    @Column(name = "used_at", nullable = false)
    private long usedAt;

    protected RentRoom() {
    }

    public RentRoom(Long userId, String name, long rent, long usedAt) {
        this.userId = userId;
        this.name = name;
        this.rent = rent;
        this.usedAt = usedAt;
    }

    /** Tiền phòng của một tháng, tính cả lần đổi giá. */
    public long rentIn(LocalDate month) {
        return nextRent != null && nextRentFrom != null && !month.isBefore(nextRentFrom) ? nextRent : rent;
    }

    public Long getId() { return id; }

    public Long getUserId() { return userId; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public long getRent() { return rent; }

    public void setRent(long rent) { this.rent = rent; }

    public Long getNextRent() { return nextRent; }

    public void setNextRent(Long nextRent) { this.nextRent = nextRent; }

    public LocalDate getNextRentFrom() { return nextRentFrom; }

    public void setNextRentFrom(LocalDate nextRentFrom) { this.nextRentFrom = nextRentFrom; }

    public Long getElectricPrice() { return electricPrice; }

    public void setElectricPrice(Long electricPrice) { this.electricPrice = electricPrice; }

    public Long getWaterPrice() { return waterPrice; }

    public void setWaterPrice(Long waterPrice) { this.waterPrice = waterPrice; }

    public Long getWaterPerPerson() { return waterPerPerson; }

    public void setWaterPerPerson(Long waterPerPerson) { this.waterPerPerson = waterPerPerson; }

    public long getServiceFee() { return serviceFee; }

    public void setServiceFee(long serviceFee) { this.serviceFee = serviceFee; }

    public long getInternetFee() { return internetFee; }

    public void setInternetFee(long internetFee) { this.internetFee = internetFee; }

    public long getTrashFee() { return trashFee; }

    public void setTrashFee(long trashFee) { this.trashFee = trashFee; }

    public int getPeopleCount() { return peopleCount; }

    public void setPeopleCount(int peopleCount) { this.peopleCount = peopleCount; }

    public Long getDeposit() { return deposit; }

    public void setDeposit(Long deposit) { this.deposit = deposit; }

    public Integer getDueDay() { return dueDay; }

    public void setDueDay(Integer dueDay) { this.dueDay = dueDay; }

    public int getRemindBefore() { return remindBefore; }

    public void setRemindBefore(int remindBefore) { this.remindBefore = remindBefore; }

    public LocalDate getRemindedFor() { return remindedFor; }

    public void setRemindedFor(LocalDate remindedFor) { this.remindedFor = remindedFor; }

    public String getLandlord() { return landlord; }

    public void setLandlord(String landlord) { this.landlord = landlord; }

    public long getUsedAt() { return usedAt; }

    public void setUsedAt(long usedAt) { this.usedAt = usedAt; }
}
