package vn.botnhacviec.rent.constants;

public final class RentConstants {

    public static final long MIN_RENT = 300_000;
    public static final long MAX_RENT = 200_000_000;
    /** Khoảng hợp lý của đơn giá điện, để phân biệt “điện 3.500” với “tiền điện 350k”. */
    public static final long MIN_ELECTRIC_PRICE = 500;
    public static final long MAX_ELECTRIC_PRICE = 20_000;
    /** Nước dưới mức này là giá một khối, từ mức này là khoán theo đầu người. */
    public static final long WATER_PER_PERSON_FROM = 50_000;
    public static final int MAX_READING = 999_999;
    public static final int MAX_PEOPLE = 20;
    public static final int REMIND_BEFORE_DAYS = 1;
    public static final int REMIND_FROM_HOUR = 9;
    public static final int REMIND_UNTIL_HOUR = 21;
    /** Làm tròn phần mỗi người tới nghìn đồng; phần lẻ dồn cho người đứng đầu. */
    public static final long ROUND_TO = 1000;
    public static final int FULL_RATIO = 100;
    public static final int HALF_RATIO = 50;

    public static final String REMOVE_STEP = "REMOVE";
    /** Đang đợi người dùng xác nhận số công tơ nhỏ hơn số cũ. */
    public static final String LOWER_STEP = "LOWER";
    public static final String TALK_STEP = "TALK";

    private RentConstants() {
    }
}
