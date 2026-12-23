package vn.botnhacviec.conversation.constants;

public final class PlainQuestionMessages {

    public static final String NO_DEBT_WITH = "Sổ nợ đang mở không có ai tên %s. Nhắn “sổ nợ” để xem tất cả.";
    public static final String SPENT_COMMAND = "chi %s %s";
    public static final String SPLIT_SALARY = "Mình chưa ghi gì, vì bạn đang tính cách chia chứ chưa báo lương về. Mình chưa có phần chia lương vào từng hũ. Bạn có thể nhắn “lương về 12tr” để ghi lương, hoặc “đặt hạn mức ăn uống 3tr” để giữ mức chi từng nhóm.";
    public static final String GIFTS_COMMAND = "tổng thu quà tặng";
    public static final String WALLETS_COMMAND = "danh sách ví";

    public static final String CANCEL_ALARM_COMMAND = "hủy lịch";
    public static final String AGENDA_COMMAND = "xem lịch%s";
    public static final String ASK_ALARM_TIME = "Bạn muốn báo thức lúc mấy giờ? Nhắn giờ, ví dụ “6h sáng mai”.";
    public static final String NO_REMINDER = "Bạn chưa có lịch nào sắp tới nên không có gì để hủy.";
    public static final String NO_REMINDER_ON = "Bạn không có lịch nào vào %s nên không có gì để hủy.";
    public static final String WEEKEND = "cuối tuần";
    public static final String ASK_EVENT_TIME = "“%s” lúc mấy giờ, ngày nào? Nhắn thời gian, ví dụ “9h sáng mai”.";
    public static final String TODAY = "📅 Hôm nay là %s, ngày %s.";
    public static final String TIME_HERE = "🕐 Bây giờ là %s, %s %s.";
    public static final String TIME_THERE = "🕐 Ở %s bây giờ là %s, %s %s%s.";
    public static final String AHEAD = " (sớm hơn bạn %s)";
    public static final String BEHIND = " (chậm hơn bạn %s)";
    public static final String UNKNOWN_PLACE = "🕐 Mình chưa biết múi giờ của nơi này. Bạn thử tên thành phố lớn, ví dụ “bây giờ ở Tokyo mấy giờ”.";
    public static final String WEATHER_COMMAND = "thời tiết %s";
    public static final String RENAME_COMMAND = "sửa khoản #%d thành %s";
    public static final String ALARM = "Báo thức";

    private PlainQuestionMessages() {
    }
}
