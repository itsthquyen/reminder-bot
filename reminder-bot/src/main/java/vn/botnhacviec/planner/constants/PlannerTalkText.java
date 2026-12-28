package vn.botnhacviec.planner.constants;

/** Câu chữ của menu /plan. Chỗ %s được điền bằng formatted(). */
public final class PlannerTalkText {

    public static final String MENU = "📅 Kế hoạch\nBạn muốn làm gì? Bấm nút, mình hỏi từng bước.";
    public static final String AREA = "%s\nChọn một việc:";
    public static final String AREA_IN_GROUP = "%s · %s\nChọn một việc:";
    public static final String PICK_GROUP = "👥 Nhóm nào?";
    public static final String NO_GROUP = "Bạn chưa có nhóm nào với mình. Thêm mình vào một nhóm rồi nhắn /plan trong nhóm đó nhé.";
    public static final String GROUP = "nhóm";

    public static final String STEP = "%s · bước %d/%d\n%s";
    public static final String OPTIONAL = "\nKhông cần thì bấm Bỏ qua.";
    public static final String TYPE_NAME = "\nKhông thấy? Gõ vài chữ trong tên.";
    public static final String TYPE_IN_GROUP = "\nTrong nhóm, mở đầu câu trả lời bằng “bot ơi” hoặc /plan.";
    public static final String NOTHING_TO_PICK = "Chưa có mục nào để chọn ở bước “%s”.";
    public static final String STOPPED = "Đã dừng. Chưa có gì thay đổi.";
    public static final String STALE = "Nút này đã dùng rồi hoặc hết hạn. Không có gì thay đổi thêm.";

    public static final String BACK = "⬅️ Menu";
    public static final String MORE = "Xem thêm ➡️";
    public static final String TYPED = "⌨️ Gõ lệnh";
    public static final String SKIP = "Bỏ qua";
    public static final String ENOUGH = "Vậy đủ rồi";
    public static final String STOP = "✖️ Dừng";
    public static final String SAVE = "✅ Lưu";
    public static final String RETIME = "🕒 Đổi giờ";
    public static final String DISCARD = "✖️ Hủy";
    public static final String REVIEW = "🔄 Xem lại";
    public static final String AGAIN = "🔄 Làm lại";
    public static final String UNDO = "↩️ Hoàn tác";

    public static final String TODAY = "Hôm nay";
    public static final String TOMORROW = "Mai";
    public static final String AFTER_TOMORROW = "Ngày kia";
    public static final String NEXT_WEEK = "Tuần sau";
    public static final String YESTERDAY = "Hôm qua";
    public static final String DAY_BEFORE = "Hôm kia";
    public static final String YESTERDAY_FOLDED = "hom qua";
    public static final String DAY_BEFORE_FOLDED = "hom kia";
    public static final String DAY_LABEL = "%s %d/%d";
    public static final String MONTH_LABEL = "Tháng %d/%d";
    public static final String MINUTE_LABEL = "%d phút";
    public static final String HOUR_LABEL = "%d tiếng";
    public static final String HOUR_HALF_LABEL = "%d tiếng rưỡi";
    public static final String AT_LABEL = "%s · %s";
    public static final String MONEY = "%,dđ";
    public static final String DAY_PROBE = "họp %s";
    public static final String TIME_PROBE = "họp ngày mai lúc %s";

    public static final String RANGE = "$4 → $5 $3/$2/$1";
    public static final String MOMENT = "$4 $3/$2/$1";
    public static final String DATE = "$3/$2/$1";

    public static final String UNDONE = "↩️ Đã hoàn tác. Mọi thứ trở lại như trước khi lưu.";
    public static final String UNDO_LOG = "hoàn tác";
    public static final String UNDO_GONE = "Hết hạn hoàn tác rồi. Không có gì thay đổi thêm.";
    public static final String UNDO_CHANGED = "Dữ liệu đã đổi sau lần lưu đó nên mình không hoàn tác được. Không có gì thay đổi thêm.";
    public static final String UNDO_PAST = "Giờ nhắc cũ đã qua nên mình không hoàn tác được. Không có gì thay đổi thêm.";

    private PlannerTalkText() {
    }
}
