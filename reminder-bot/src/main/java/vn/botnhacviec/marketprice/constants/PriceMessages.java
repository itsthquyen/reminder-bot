package vn.botnhacviec.marketprice.constants;

public final class PriceMessages {

    public static final String QUOTE = "💱 %s: mua %s, bán %s%s.\nNguồn %s, lúc %s.";
    public static final String CROSS = "💱 1 %s ≈ %s %s, tính qua giá bán %s và %s của Vietcombank nên có thể lệch chút so với nơi đổi tiền.";
    public static final String RATES = "💱 Tỷ giá:%s\nNguồn %s, lúc %s. Hỏi riêng được, ví dụ “100 euro bằng bao nhiêu tiền Việt”.";
    public static final String PER_TAEL = " mỗi lượng";
    public static final String PER_LITRE = " mỗi lít";
    public static final String NO_SOURCE_GOLD = "Mình chưa nối nguồn giá vàng nào: trang của SJC chặn đọc tự động, còn nguồn khác cần đăng ký khóa. Chủ bot thêm khóa vào là dùng được. Hiện mình xem được tỷ giá, ví dụ “tỷ giá đô hôm nay”.";
    public static final String NO_SOURCE_FUEL = "Mình chưa có nguồn giá xăng ổn định nên chưa trả lời được. Bạn xem trên trang của Petrolimex giúp mình.";
    public static final String SOURCE_DOWN = "Nguồn tỷ giá đang không trả lời. Mình không đưa giá cũ để khỏi nhầm; bạn thử lại sau ít phút nhé.";
    public static final String COMPARE = "💱 %s: bán %s, %s so với %s (%s).";
    public static final String UP = "tăng %s";
    public static final String DOWN = "giảm %s";
    public static final String SAME = "không đổi";
    public static final String NO_HISTORY = "Mình chưa có giá của %s để so. Mình bắt đầu ghi lại từ hôm nay; giá hiện tại: %s.";
    public static final String HIGHEST = "💱 %s cao nhất trong 7 ngày qua: %s, ngày %s.";
    public static final String YESTERDAY = "💱 %s ngày %s: mua %s, bán %s.";
    public static final String EXPLAIN = "Giá mua là giá nơi đó mua vào của bạn; giá bán là giá bạn phải trả khi mua. Bạn đi mua thì xem giá bán.";
    public static final String SOURCE = "Tỷ giá lấy từ bảng công khai của Vietcombank, giá vàng từ nguồn chủ bot đã đăng ký. Chỉ để tham khảo.";
    public static final String TIME = "Giá này cập nhật lúc %s. Mình xem lại nguồn mỗi 30 phút.";
    public static final String CALCULATE = "💱 %s %s khoảng %s theo giá bán.";
    public static final String NO_ADVICE = "Mình chỉ báo giá, không khuyên mua hay bán. Bạn hỏi người có chuyên môn trước khi quyết nhé.";
    public static final String NO_FORECAST = "Mình không đoán được giá sắp tới, và không nên tin ai nói chắc điều này.";
    public static final String NO_CHART = "Mình chưa vẽ biểu đồ giá trong chat. Bạn hỏi “so với tuần trước” hoặc “tuần này cao nhất bao nhiêu” được.";

    public static final String CONVERTED = "💱 %s %s ≈ %s (giá %s %s, Vietcombank).";
    public static final String CONVERTED_BACK = "💱 %s ≈ %s %s (giá %s %s, Vietcombank).";
    public static final String SIDE_BUY = "mua";
    public static final String SIDE_SELL = "bán";
    public static final String EXPENSE_COMMAND = "chi đổi tiền %d đồng%s";
    public static final String FROM_WALLET = " từ %s";
    public static final String OWES_COMMAND = "%s nợ mình %d đồng";
    public static final String LABEL_COMMAND = "sửa khoản #%d thành %s";
    public static final String DEBT_COMMAND = "cho %s mượn %d đồng";
    public static final String NOTE_COMMAND = "ghi: tỷ giá %s ngày %s là %s";

    public static final String WATCHING = "🔔 Mỗi sáng lúc %s mình gửi giá: %s%s.";
    public static final String WEEKDAYS = ", trừ cuối tuần";
    public static final String BIG_ONLY = ", chỉ khi chênh từ 1%";
    public static final String ALERT_BELOW = "🔔 Được. %s xuống dưới %s thì mình báo%s.";
    public static final String ALERT_ABOVE = "🔔 Được. %s lên trên %s thì mình báo%s.";
    public static final String ONCE = ", một lần rồi thôi";
    public static final String WATCH_LIST = "🔔 Đang theo dõi:%s";
    public static final String WATCH_LINE = "\n• %s%s%s%s";
    public static final String LINE_DAILY = " · gửi mỗi sáng";
    public static final String LINE_BELOW = " · dưới %s thì báo";
    public static final String LINE_ABOVE = " · trên %s thì báo";
    public static final String WATCH_NONE = "Bạn chưa theo dõi giá nào. Ví dụ “theo dõi đô giúp mình”.";
    public static final String WATCH_REMOVED = "Đã bỏ %s khỏi danh sách theo dõi.";
    public static final String WATCH_OFF = "Đã tắt theo dõi giá.";
    public static final String LIMIT = "Mình theo dõi tối đa %d loại giá.";
    public static final String DAILY = "💱 Giá sáng nay:%s\nNguồn %s, lúc %s.";
    public static final String DAILY_LINE = "\n• %s: mua %s, bán %s%s";
    public static final String DAILY_CHANGE = " (%s)";
    public static final String FIRED_BELOW = "🔔 %s đã xuống %s, dưới mức %s bạn đặt.";
    public static final String FIRED_ABOVE = "🔔 %s đã lên %s, trên mức %s bạn đặt.";
    public static final String VIETCOMBANK = "Vietcombank";
    public static final String VNAPPMOB = "VNAppMob";
    public static final String PNJ = "PNJ";

    // ---- bản tin sáng và chứng khoán
    public static final String MORNING_GOLD = "💰 Giá vàng (%s, cập nhật %s, tính mỗi lượng)";
    public static final String MORNING_DOLLAR = "💵 Đô la Mỹ (Vietcombank): mua %s, bán %s%s";
    public static final String MORNING_LINE = "\n• %s: mua %s, bán %s%s";
    public static final String MORNING_CHANGE = " (%s so với hôm qua)";
    public static final String STOCKS = "📈 Chứng khoán, phiên %s (VNDirect)";
    public static final String STOCK_LINE = "\n• %s: %s %s %s (%s%%) · %d mã tăng, %d mã giảm · %s tỷ đ";
    public static final String RISING = "tăng";
    public static final String FALLING = "giảm";
    public static final String FLAT = "đứng giá";
    public static final String STOCKS_DOWN = "Chưa lấy được chỉ số chứng khoán lúc này. Bạn thử lại sau ít phút nhé.";

    public static final String BAD_GOLD_DATA = "Giá vàng đọc được không đúng dạng";
    public static final String BAD_RATE_DATA = "Bảng tỷ giá đọc được không đúng dạng";

    private PriceMessages() {
    }
}
