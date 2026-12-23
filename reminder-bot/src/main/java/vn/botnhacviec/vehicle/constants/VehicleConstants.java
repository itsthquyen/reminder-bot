package vn.botnhacviec.vehicle.constants;

import java.time.LocalTime;

public final class VehicleConstants {

    public static final int MAX_VEHICLES = 10;
    public static final String DEFAULT_NAME = "xe";
    public static final String PAPER_BEFORE_DAYS = "14,1";
    public static final String SERVICE_BEFORE_DAYS = "7";
    /** Còn chừng này km thì nhắc. */
    public static final int NEAR_KM = 200;
    /** Chưa biết mỗi tháng chạy bao nhiêu thì đoán theo số này. */
    public static final int GUESS_MONTHLY_KM = 600;
    public static final int DAYS_PER_MONTH = 30;
    public static final LocalTime NOTIFY_FROM = LocalTime.of(8, 0);
    public static final LocalTime NOTIFY_UNTIL = LocalTime.of(20, 0);
    /** Giấy tờ sắp hết hạn trong bấy nhiêu ngày thì hiện trong danh sách. */
    public static final int SOON_DAYS = 90;

    // bước ngữ cảnh, giá trị kèm theo là “mã xe|việc”
    public static final String ASK_VEHICLE_STEP = "WHICH";
    public static final String REMOVE_STEP = "REMOVE";

    private VehicleConstants() {
    }
}
