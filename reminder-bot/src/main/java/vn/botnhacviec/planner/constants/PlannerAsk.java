package vn.botnhacviec.planner.constants;

/** Loại câu trả lời mà một bước trong menu /plan đang chờ. */
public enum PlannerAsk {
    TEXT(false, "Mình cần một tên ngắn, tối đa 100 chữ."),
    /** Tên nằm trong danh sách có dấu phẩy và hai chấm. */
    NAME(false, "Mình cần một tên ngắn, không có dấu phẩy."),
    /** Các mục cách nhau bằng dấu phẩy, giữ nguyên như đã gõ. */
    ITEMS(false, "Gõ các mục cách nhau bằng dấu phẩy nhé."),
    /** Các cặp tên và số, vd “gạo 400g, thịt 300g”. */
    PAIRS(false, "Mỗi mục cần tên và số, cách nhau bằng dấu phẩy."),
    CHOICE(false, "Bạn bấm một nút ở trên giúp mình nhé."),
    DAY(false, "Mình chưa đọc được ngày. Thử “mai”, “thứ 6” hoặc “20/12”."),
    PAST_DAY(false, "Mình chưa đọc được ngày. Thử “hôm qua” hoặc “20/12”."),
    TIME(false, "Mình chưa đọc được giờ. Thử “14:30”, “9h” hoặc “3h chiều”."),
    MINUTES(false, "Mình chưa đọc được thời lượng. Thử “45 phút” hoặc “1 tiếng rưỡi”."),
    COUNT(false, "Mình cần một số lớn hơn 0."),
    MONEY(false, "Mình chưa đọc được số tiền. Thử “80k”, “1tr5” hoặc “500.000”."),
    AMOUNT(false, "Gõ số kèm đơn vị, như “5kg”, “500ml” hoặc “3 hộp”."),
    MONTH(false, "Mình chưa đọc được tháng. Thử “9/2026”."),

    REMINDER_ONCE(true, null), REMINDER_ANY(true, null), REMINDER_REPEATING(true, null), REMINDER_OVERDUE(true, null),
    JOB(true, null), JOB_WAITING(true, null), PROJECT(true, null), TEMPLATE(true, null),
    CLAIM_DEPOSIT(true, null), CLAIM_COMPANY(true, null), ENTRY(true, null), DUPLICATE(true, null), FLOW(true, null), TRIP(true, null),
    STOCK(true, null), RECIPE(true, null), BOXED(true, null), BAG(true, null), BAG_ITEM(true, null),
    MEMBER(true, null), SHIFT(true, null), SHIFT_MINE(true, null), SWAP(true, null), POLL(true, null), DECISION(true, null),
    PAYMENT(true, null), SHARED_LIST(true, null), HISTORY(true, null), DEVICE(true, null);

    /** Chọn trong dữ liệu đang có của người dùng hoặc nhóm. */
    public final boolean pick;
    public final String problem;

    PlannerAsk(boolean pick, String problem) {
        this.pick = pick;
        this.problem = pick ? "Không có mục nào tên như vậy. Bạn chọn một nút hoặc gõ vài chữ trong tên." : problem;
    }
}
