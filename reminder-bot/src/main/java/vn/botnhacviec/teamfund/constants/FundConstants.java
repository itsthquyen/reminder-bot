package vn.botnhacviec.teamfund.constants;

public final class FundConstants {

    public static final int REMIND_BEFORE_DAYS = 1;
    public static final int REMIND_FROM_HOUR = 9;
    public static final int REMIND_UNTIL_HOUR = 21;
    public static final int MAX_NAME = 60;
    public static final int MAX_LOG_SHOWN = 12;
    public static final int MAX_EXPENSES_SHOWN = 20;

    public static final String TALK_STEP = "TALK";
    public static final String CANCEL_STEP = "CANCEL";
    /** Vừa ghi một khoản chi; giá trị là mã khoản. */
    public static final String EXPENSE_STEP = "EXPENSE";
    public static final String EXPENSE_DELETE_STEP = "EXPENSE_DELETE";
    /** Vừa xác nhận một người đóng; giá trị là mã khoản. */
    public static final String PAID_STEP = "PAID";

    private FundConstants() {
    }
}
