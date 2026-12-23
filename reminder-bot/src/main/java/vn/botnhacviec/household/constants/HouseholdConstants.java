package vn.botnhacviec.household.constants;

import java.time.Duration;

public final class HouseholdConstants {

    public static final int MAX_MEMBERS = 10;
    public static final int MAX_NAME = 60;
    public static final int CODE_LENGTH = 8;
    /** Bỏ 0, O, 1, I, L để đọc cho nhau nghe không nhầm. */
    public static final String CODE_LETTERS = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    public static final Duration INVITE_FOR = Duration.ofHours(24);
    public static final int SHOWN = 15;

    // bước ngữ cảnh, giá trị là mã ví
    /** Đang ghi vào ví chung. */
    public static final String IN_STEP = "IN";
    /** Đang nói về ví chung nhưng câu chi thì ghi ví riêng. */
    public static final String TALK_STEP = "TALK";
    public static final String LEAVE_STEP = "LEAVE";
    public static final String DELETE_STEP = "DELETE";
    /** Giá trị là "mã ví:tên người". */
    public static final String REMOVE_STEP = "REMOVE";
    public static final String OWNER_STEP = "OWNER";
    public static final String SEPARATOR = ":";

    private HouseholdConstants() {
    }
}
