package vn.botnhacviec.insight.constants;

/** Câu chữ của tổng kết tháng. */
public final class MonthlyReportMessages {

    public static final String TITLE = "📅 Tổng kết tháng %d";
    public static final String TITLE_RUNNING = "📅 Tháng %d tới hôm nay";
    public static final String EXPENSE = "\nChi %s";
    public static final String SAME = " · bằng %s";
    public static final String MORE = " · nhiều hơn %s %s";
    public static final String LESS = " · ít hơn %s %s";
    public static final String MONTH = "tháng %d";
    public static final String SAME_DAYS = "cùng số ngày tháng %d";
    public static final String INCOME = "\nThu %s · còn lại %s";
    public static final String INCOME_SHORT = "\nThu %s · chi nhiều hơn thu %s";
    public static final String TOP = "\nNhiều nhất: %s";
    public static final String AMOUNT_OF = "%s %s";
    public static final String RISING = "\n📈 Tăng mạnh: %s";
    public static final String FALLING = "\n📉 Giảm: %s";
    public static final String CHANGE = "%s %s%s";
    public static final String PLUS = "+";
    public static final String MINUS = "−";
    public static final String LARGEST = "\nKhoản lớn nhất: %s · %s, ngày %s";
    public static final String OVER = "\n🔴 Vượt hạn mức: %s";
    public static final String KEEP_HINT = "\n\nTháng này chưa có hạn mức. Bấm nút dưới để giữ như tháng trước.";
    public static final String SUGGEST_HINT = "\n\nMấy tháng gần đây bạn chi trung bình %s một tháng. Muốn mình báo khi sắp vượt thì đặt hạn mức cho tháng này.";
    public static final String KEEP_BUTTON = "📌 Giữ hạn mức như tháng trước";
    public static final String SUGGEST_BUTTON = "📌 Đặt hạn mức %s";
    public static final String KEPT = "📌 Đã đặt hạn mức tháng này như tháng trước: %s.";
    public static final String KEPT_NONE = "Tháng này đã có hạn mức rồi, mình không đổi gì.";
    public static final String HEADER = "Nhóm";
    public static final String HEADER_MONTH = "Tháng %d";
    public static final String NOTHING = "📅 Tháng %d chưa ghi khoản nào nên chưa có gì để tổng kết.";
    public static final String ON = "📅 Sáng mùng 1 hằng tháng, lúc %s, mình gửi tổng kết tháng vừa qua: thu, chi, nhóm tăng mạnh và hạn mức. Tắt bằng “tắt tổng kết tháng”.";
    public static final String OFF = "Đã tắt tổng kết tháng.";

    private MonthlyReportMessages() {
    }
}
