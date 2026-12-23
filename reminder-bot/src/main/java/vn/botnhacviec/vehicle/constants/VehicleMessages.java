package vn.botnhacviec.vehicle.constants;

public final class VehicleMessages {

    public static final String LOGGED = "🔧 Đã ghi: %s %s ngày %s%s.\nBao lâu làm lại? Ví dụ “2.000 km nữa thay tiếp” hoặc “6 tháng một lần”.";
    public static final String LOGGED_AGAIN = "🔧 Đã ghi: %s %s ngày %s%s. %s";
    public static final String AT_KM = " lúc %s km";
    public static final String PLAN_KM = "Lần tới khoảng %s km";
    public static final String PLAN_MONTHS = "Lần tới khoảng %s";
    public static final String PLAN_BOTH = "Lần tới khoảng %s km hoặc %s, cái nào tới trước";
    public static final String PLAN_SET = "🔧 %s %s: %s. Gần tới mình nhắc.";
    public static final String PAPER_SET = "📄 %s %s hết hạn ngày %s. Mình nhắc trước %s.";
    public static final String DAYS = "%d ngày";
    public static final String AND = " và ";
    public static final String ODOMETER = "🛞 %s đang ở %s km.";
    public static final String MONTHLY = "🛞 Mỗi tháng %s chạy khoảng %s km. Mình dùng số này để đoán ngày tới hạn.";
    public static final String ASK_MONTHLY_ON = "Được, mỗi tháng mình hỏi số km của %s một lần.";
    public static final String ASK_MONTHLY_OFF = "Được, mình không hỏi số km nữa. Khi nào bạn báo thì mình tính lại.";
    public static final String NOTE = "🔧 Đã ghi thêm: %s.";
    public static final String QUERY_SERVICE = "🔧 %s %s: lần cuối %s%s. %s%s.";
    public static final String QUERY_LEFT = ", còn khoảng %s km";
    public static final String QUERY_OVER = ", đã quá khoảng %s km";
    public static final String QUERY_NO_PLAN = "🔧 %s %s: lần cuối %s%s. Chưa đặt mốc làm lại; ví dụ “cứ 2.000 km thì nhắc”.";
    public static final String QUERY_NONE = "Chưa ghi lần %s nào của %s. Ví dụ “%s %s ở 12.000 km”.";
    public static final String QUERY_PAPER = "📄 %s %s: còn %d ngày, hết hạn %s.";
    public static final String QUERY_PAPER_OVER = "📄 %s %s đã hết hạn từ %s.";
    public static final String PAPERS = "📄 Giấy tờ sắp hết hạn:%s";
    public static final String PAPERS_NONE = "📄 Chưa ghi giấy tờ nào sắp hết hạn. Ví dụ “đăng kiểm ô tô hết hạn 20/3/2027”.";
    public static final String LINE = "\n• %s";
    public static final String VEHICLES = "🛞 Sổ xe:%s\nNhắn “thay nhớt xe máy ở 12.000 km” để ghi lần bảo dưỡng đầu tiên.";
    public static final String LIMIT = "Sổ xe tối đa %d chiếc.";
    public static final String WHICH = "Xe nào? %s";
    public static final String SELECTED = "🛞 Đang nói về %s.";
    public static final String ASK_REMOVE = "Bỏ %s ra khỏi sổ xe, gồm cả lịch sử bảo dưỡng? Nhắn “đồng ý” để bỏ, “thôi” để giữ.";
    public static final String REMOVED = "Đã bỏ %s khỏi sổ xe.";
    public static final String KEPT = "Được, mình giữ nguyên.";
    public static final String COST = "🔧 %s đã tốn %s cho %d lần ghi chi phí.";
    public static final String COST_NONE = "Chưa ghi chi phí nào cho %s.";
    public static final String PLATE = "🛞 Đã ghi biển số của %s: %s.";
    public static final String ASK_RENEW = "Gia hạn %s tới ngày nào? Ví dụ “gia hạn rồi, thêm một năm” hoặc “tới 20/3/2028”.";
    public static final String SAVE_PHOTO = "Được. Bạn gửi ảnh vào đây kèm chú thích, ví dụ “giấy đăng kiểm ô tô”. Mình lưu có mã hóa, sau hỏi là gửi lại.";
    public static final String LENT = "Bạn muốn ghi lại việc cho mượn xe à? Nhắn “ghi: %s” để lưu, hoặc “tối mai nhắc mình lấy xe về”.";
    public static final String EXPENSE_COMMAND = "chi %s %s %d đồng";
    public static final String NOTIFY_SERVICE = "🔧 Sắp tới lúc %s %s. %s. Làm xong nhắn “mới %s xong”.";
    public static final String NOTIFY_PAPER = "📄 %s %s còn %d ngày nữa là hết hạn (%s).";
    public static final String NOTIFY_ODOMETER = "🛞 %s đang chạy được bao nhiêu km rồi? Ví dụ “giờ nó 13.500 rồi”. Không muốn hỏi nữa thì nhắn “đừng hỏi số km nữa”.";

    private VehicleMessages() {
    }
}
