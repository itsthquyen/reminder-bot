package vn.botnhacviec.rent.constants;

/** Một điều khoản của phòng mà người dùng có thể khai hoặc sửa. */
public enum RentField {
    RENT("rent", "tiền phòng"),
    ELECTRIC_PRICE("electric_price", "điện mỗi số"),
    WATER_PRICE("water_price", "nước mỗi khối"),
    WATER_PER_PERSON("water_per_person", "nước mỗi người"),
    SERVICE_FEE("service_fee", "phí dịch vụ"),
    INTERNET("internet", "tiền mạng"),
    TRASH("trash", "tiền rác"),
    DEPOSIT("deposit", "tiền cọc"),
    PEOPLE("people", "số người"),
    DUE_DAY("due_day", "ngày đóng"),
    /** Số công tơ của kỳ này. */
    ELECTRIC("electric", "số điện"),
    WATER("water", "số nước"),
    /** Số công tơ đầu kỳ. */
    OLD_ELECTRIC("old_electric", "số điện cũ"),
    OLD_WATER("old_water", "số nước cũ");

    private final String code;
    private final String label;

    RentField(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public String code() { return code; }

    public String label() { return label; }

    public boolean reading() {
        return this == ELECTRIC || this == WATER || this == OLD_ELECTRIC || this == OLD_WATER;
    }

    /** Giá trị là tiền, để câu “à 4 nghìn” sửa được điều khoản vừa khai. */
    public boolean money() {
        return !reading() && this != PEOPLE && this != DUE_DAY;
    }
}
