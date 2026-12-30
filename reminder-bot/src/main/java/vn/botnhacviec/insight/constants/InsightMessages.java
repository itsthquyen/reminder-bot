package vn.botnhacviec.insight.constants;

import java.util.List;

public final class InsightMessages {
    public static final String LARGEST_DAY = "📊 Ngày chi nhiều nhất tháng này là %s, tổng %s.";
    public static final String NO_DAYS = "Chưa có khoản chi trong tháng này.";

    // tiêu được bao nhiêu
    public static final String DAILY = "💡 %s còn tiêu được khoảng %s mỗi ngày%s.\nHạn mức %s · đã chi %s · còn %s cho %d ngày.";
    public static final String ASK_CATEGORY_LIMIT = "Được. Riêng nhóm đó một tháng bạn muốn chi tối đa bao nhiêu? Ví dụ “ngân sách ăn uống 3tr”.";
    public static final String DAILY_NO_CATEGORY = "Chưa có hạn mức riêng cho %s. Tháng này nhóm này đã chi %s. Đặt bằng “ngân sách %s 2tr”.";
    public static final String DAILY_BILLS = "\nĐã trừ %s hóa đơn chưa đóng.";
    public static final String DAILY_OVER = "🔴 Tháng này đã vượt hạn mức %s, tức là vượt %s. Muốn nới thì nhắn “nâng lên” kèm số tiền.";
    public static final String DAILY_NO_LIMIT = "Bạn chưa đặt hạn mức tháng nên mình chưa tính được. Một tháng bạn muốn tiêu tối đa bao nhiêu? Ví dụ “5 triệu một tháng”, hoặc “lấy theo tháng trước”.";
    public static final String CHECK_OK = "💡 Khoản %s nằm trong hạn mức. Chi xong thì mỗi ngày còn khoảng %s.";
    public static final String CHECK_OVER = "🟠 Khoản %s sẽ làm bạn vượt hạn mức %s. Mình chưa ghi gì.";
    public static final String WHAT_IF = "Nếu trừ thêm %s thì mỗi ngày còn khoảng %s. Chỉ tính thử, chưa ghi chi.";
    public static final String EXPLAIN = "Mình lấy phần còn lại của hạn mức (%s)%s rồi chia cho %d ngày còn lại của tháng.";
    public static final String EXPLAIN_BILLS = ", trừ %s hóa đơn chưa đóng,";
    public static final String NOTED = "👌";
    public static final String HELP_BILLS = "Có. Hóa đơn tháng này chưa đóng được trừ ra trước khi chia theo ngày.";
    public static final String HELP_CARRY = "Chưa. Mỗi tháng tính lại từ đầu, phần vượt không chuyển sang tháng sau.";
    public static final String SUGGEST = "Ba tháng gần đây bạn chi trung bình %s một tháng. Thử đặt %s xem sao: nhắn “%s một tháng”.";
    public static final String SUGGEST_NONE = "Mình chưa có đủ dữ liệu các tháng trước để gợi ý. Bạn thử một con số rồi chỉnh dần, ví dụ “5 triệu một tháng”.";
    public static final String LAST_MONTH_NONE = "Tháng trước mình không thấy khoản chi nào để lấy theo.";
    public static final String KEEP_NONE = "Được, chưa đặt hạn mức. Khi nào cần thì nhắn “5 triệu một tháng”.";
    public static final String PERIOD_NOTE = "Hiện hạn mức tính theo tháng dương lịch, bắt đầu từ ngày 1. Bạn đặt theo tháng giúp mình nhé, ví dụ “6 triệu một tháng”.";
    public static final String MONTH = "Tháng này";
    public static final String CATEGORY = "%s tháng này";
    public static final String FROM_DAY = " tính từ %s";

    // mức cảnh báo
    public static final String ALERT_PERCENT = "🔔 Từ %d%% hạn mức trở lên mình sẽ báo mỗi khi bạn ghi khoản chi.";
    public static final String ALERT_OFF = "Đã tắt báo hạn mức %s tới hết tháng. Bật lại bằng “80%% thì báo mình”.";
    public static final String ALERT_STATUS = "🔔 Đang báo khi chi từ %d%% hạn mức. Tháng này: %s";
    public static final String ALERT_STATUS_NONE = "chưa có hạn mức nào chạm mức báo.";
    public static final String ALERT_ONCE = "Được, mỗi hạn mức mình chỉ báo một lần khi sắp hết và một lần khi hết.";
    public static final String REPEATED = "Đã đặt luôn hạn mức tháng sau: %s %s. Các tháng sau nữa bạn đặt lại giúp mình.";
    public static final String RAISE_COMMAND = "đặt ngân sách %s %d đồng";
    /** Đơn vị ghép sau số tiền trong câu lệnh. */
    public static final String DONG = " đồng";
    public static final String TOTAL_COMMAND = "đặt ngân sách tất cả %s";
    public static final String NO_LIMIT_TO_RAISE = "Chưa có hạn mức nào để nâng. Ví dụ “đặt ngân sách ăn uống 3tr”.";

    public static final String ALERT_ALL = "của mọi nhóm";
    public static final String NO_LIMIT_TO_REPEAT = "Tháng này chưa có hạn mức nào để lặp lại. Ví dụ “đặt ngân sách ăn uống 3tr”.";
    public static final String EXCLUDED = "Đã bỏ khoản %s · %s ra khỏi hạn mức. Khoản này vẫn còn trong sổ thu chi.";
    public static final String EXCLUDED_LARGEST = "Đã bỏ khoản lớn nhất của nhóm này (%s) ra khỏi hạn mức. Khoản vẫn còn trong sổ thu chi.";
    public static final String EXCLUDE_UNDO = "Tính lại";
    public static final String INCLUDED = "Đã tính lại khoản đó vào hạn mức.";
    public static final String EXCLUDE_NONE = "Tháng này chưa có khoản chi nào để bỏ ra.";
    public static final String LAST_MONTH_OVER = "Tháng trước:%s";
    public static final String LAST_MONTH_LINE = "\n%s · chi %s / %s · %s";
    public static final String OVER_BY = "vượt %s";
    public static final String UNDER_BY = "còn dư %s";
    public static final String LAST_MONTH_NO_LIMIT = "Tháng trước bạn chưa đặt hạn mức nên không có mức để so.";

    // tổng kết tuần
    public static final String WEEKLY_ON = "📊 Mình sẽ gửi tổng kết tiền vào %s lúc %s hằng tuần. Nhắn “xem thử” để xem ngay.";
    public static final String WEEKLY_OFF = "Đã tắt tổng kết tuần.";
    public static final String WEEKLY_SKIP = "Được, tuần này mình không gửi.";
    public static final String WEEKLY_SET = "Đã ghi. Tổng kết tuần gồm: tổng chi, so với tuần trước, nhóm chi nhiều, khoản lớn nhất, hóa đơn sắp tới và nợ chưa thu.";
    public static final String WEEKLY_SHORT = "Đã đổi: tổng kết tuần chỉ gồm tổng chi, so với tuần trước và tổng thu. Muốn đủ như cũ thì nhắn “đầy đủ như cũ”.";
    public static final String WEEKLY_COMPARED = "Tổng kết tuần luôn có phần so với tuần trước rồi.";
    public static final String WEEKLY_CHART = "Biểu đồ có trên web. Nhắn /dangnhap để mở trang Biểu đồ.";
    public static final String WEEKLY_TITLE = "📊 Tổng kết tuần %s – %s";
    public static final String WEEKLY_EXPENSE = "\nChi %s";
    public static final String WEEKLY_SAME = " · bằng tuần trước";
    public static final String WEEKLY_MORE = " · nhiều hơn tuần trước %s";
    public static final String WEEKLY_LESS = " · ít hơn tuần trước %s";
    public static final String WEEKLY_INCOME = "\nThu %s";
    public static final String WEEKLY_TOP = "\nNhiều nhất: %s";
    public static final String WEEKLY_LARGEST = "\nKhoản lớn nhất: %s %s";
    public static final String WEEKLY_BILLS = "\nHóa đơn 7 ngày tới: %s";
    public static final String WEEKLY_DEBTS = "\nCòn phải thu %s từ %d người";
    public static final String WEEKLY_UNUSUAL = "\n🟠 %s cao hơn hẳn mọi tháng: %s, bình thường khoảng %s";
    public static final String WEEKLY_EMPTY = "\nTuần này chưa ghi khoản nào.";
    public static final String AMOUNT_OF = "%s %s";

    // chi bất thường
    public static final String UNUSUAL_ON = "🔔 Mình sẽ báo trong tổng kết tuần khi một nhóm chi cao gấp %s so với trung bình %d tháng trước và chênh từ %s.";
    public static final String UNUSUAL_OFF = "Đã tắt báo chi bất thường.";
    public static final String UNUSUAL_OFF_CATEGORY = "Được, tháng này mình không báo nhóm %s nữa.";
    public static final String UNUSUAL_SET = "Đã đổi. Báo khi gấp %s so với bình thường và chênh từ %s.";
    public static final String UNUSUAL_STATUS_ON = "Đang bật: báo khi gấp %s và chênh từ %s.";
    public static final String UNUSUAL_STATUS_OFF = "Đang tắt. Nhắn “bật báo chi bất thường” để bật.";
    public static final String UNUSUAL_HELP = "Cần ít nhất %d tháng có ghi chép thì mình mới so được. Mới dùng thì bot sẽ im lặng, không báo bừa.";
    public static final String UNUSUAL_ALERT = "🟠 %s tháng này đã %s, bình thường tới ngày này khoảng %s. Nhắn “khoản nào vậy” để xem, hoặc “đừng báo nhóm này nữa”.";
    public static final String UNUSUAL_FOUND = "🟠 %s: %s, bình thường khoảng %s";
    public static final String UNUSUAL_MONTHS_SET = "Đã đổi: so với trung bình %d tháng trước.";
    public static final String UNUSUAL_EXCLUDED = "Đã đổi: khi so sánh mình không tính các khoản có chữ %s.";
    public static final String UNUSUAL_ONLY = "Đã đổi: chỉ theo dõi %s.";
    public static final String UNUSUAL_NOW = "Đã đổi: thấy bất thường là mình báo ngay, mỗi nhóm một lần trong tháng.";
    public static final String UNUSUAL_WEEKLY = "Đã đổi: chi bất thường nằm trong tổng kết tuần.";
    public static final String UNUSUAL_ONCE = "Mỗi nhóm mình chỉ báo một lần trong tháng.";
    public static final String UNKNOWN_CATEGORY = "Mình chưa nhận ra nhóm “%s”. Các nhóm có sẵn: %s.";
    public static final String UNUSUAL_NOTED = "Được, mình hiểu là có lý do. Tháng này không báo nhóm %s nữa.";
    public static final String UNUSUAL_NOTHING = "Tháng này chưa thấy nhóm nào chi cao bất thường.";
    public static final String UNUSUAL_EXPLAIN = "Các khoản %s lớn nhất tháng này:%s";
    public static final String UNUSUAL_LINE = "\n• %s · %s · %s";
    public static final String TIMES = "%s lần";

    // các khoản của một nhóm
    public static final String ENTRIES = "📊 %s từ %s: %s · %d khoản%s";
    public static final String ENTRIES_NONE = "📊 %s từ %s: chưa có khoản nào.";
    public static final String LARGEST_ENTRY = "Khoản lớn nhất từ %s: %s · %s · ngày %s.";
    public static final String LARGEST_NONE = "Chưa có khoản chi nào từ %s.";
    public static final String LARGEST_MONTH = "📊 Tháng chi nhiều nhất năm nay: tháng %d, %s.";
    public static final String LARGEST_MONTH_NONE = "Năm nay chưa có khoản chi nào.";
    public static final String AVERAGE = "📊 Trung bình mỗi tháng gần đây bạn chi %s.";
    public static final String AVERAGE_NONE = "Chưa có tháng nào trước tháng này để tính trung bình.";
    public static final String REMIND_COMMAND = "nhắc mình tiết kiệm khoản %s 9h ngày 1/%d/%d";
    public static final String LIMITS_COMMAND = "ngân sách";

    // so sánh
    public static final List<String> COMPARE_HEADER = List.of("Nhóm", "Kỳ này", "Kỳ trước");
    public static final String OPEN_FINANCE = "🌐 Xem trên web";
    public static final String COMPARE = "📊 %s từ %s tới hôm nay: %s\nCùng số ngày trước đó (%s – %s): %s · %s";
    public static final String COMPARE_ALL = "Tổng chi";
    public static final String COMPARE_MORE = "nhiều hơn %s";
    public static final String COMPARE_LESS = "ít hơn %s";
    public static final String COMPARE_SAME = "không đổi";
    public static final String COMPARE_TOP = "\nTăng nhiều nhất: %s (+%s)";
    public static final String COMPARE_DROP = "\nGiảm nhiều nhất: %s (−%s)";
    public static final String COMPARE_NO_LAST_YEAR = "Mình chưa có dữ liệu cùng kỳ năm ngoái để so.";
    public static final String CHART = "Biểu đồ thu chi có trên web. Nhắn /dangnhap để mở.";

    private InsightMessages() {
    }
}
