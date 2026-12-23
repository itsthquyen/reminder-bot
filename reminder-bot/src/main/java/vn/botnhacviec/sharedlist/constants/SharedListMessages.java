package vn.botnhacviec.sharedlist.constants;

public final class SharedListMessages {

    public static final String DEFAULT_NAME = "Danh sách chung";
    public static final String BOARD = "🛒 %s%s%s%s";
    public static final String DUE = " · xong trước %s";
    public static final String OPEN_ITEM = "\n▫️ %s%s";
    public static final String DONE_ITEM = "\n✅ %s (%s%s)";
    public static final String WHO = " · %s mua";
    public static final String COST = ", %s";
    public static final String EMPTY = "\nChưa có món nào. Nhắn “thêm sữa” là được.";
    public static final String HOW = "\n\nAi cũng thêm được. Nhận mua thì nhắn “để em mua sữa”, mua xong nhắn “mua sữa rồi” hoặc bấm nút.";
    public static final String BUTTON = "✓ %s";
    public static final String CREATED_PRIVATE = "%s\n\nDanh sách này dùng chung với người trong %s. Mời thêm bằng “mời Lan”.";
    public static final String ADDED = "🛒 Đã thêm %s.%s";
    public static final String KNOWN = " %s có trong danh sách rồi.";
    public static final String FULL = "Danh sách đủ %d món rồi, mua bớt rồi thêm nhé.";
    public static final String TAKEN = "🛒 %s nhận mua %s.";
    public static final String TAKEN_ALL = "🛒 %s nhận mua hết: %s.";
    public static final String CHECKED = "✅ %s: %s xong. Còn %s.";
    public static final String CHECKED_LAST = "✅ %s: %s xong. Đủ hết rồi 🎉";
    public static final String NOT_MINE = "%s chưa nhận món nào.";
    public static final String CONFLICT = "⚠️ %s: %s đã mua rồi. Hai người nói với nhau xem trả lại hay để dành nhé.";
    public static final String HAVE_ALREADY = "⚠️ Có %s rồi thì bỏ khỏi danh sách nhé? Nhắn “bỏ %s” nếu không cần mua nữa.";
    public static final String REMOVED = "🗑️ Đã bỏ %s. Nhầm thì nhắn “khôi phục món vừa xóa”.";
    public static final String RESTORED = "🛒 Đã lấy lại %s.";
    public static final String NOTHING_REMOVED = "Chưa có món nào bị xóa.";
    public static final String ASK_DROP = "Bỏ %s khỏi danh sách không? Nhắn “đồng ý” để bỏ, “thôi” để giữ.";
    public static final String KEPT = "Được, mình giữ nguyên.";
    public static final String QUERY_OPEN = "🛒 %s chưa ai mua%s.";
    public static final String QUERY_ASSIGNEE = ", %s nhận rồi";
    public static final String QUERY_NOBODY = ", cũng chưa ai nhận";
    public static final String QUERY_DONE = "✅ %s %s mua rồi.";
    public static final String QUERY_UNKNOWN = "Danh sách không có %s.";
    public static final String PERSON = "🛒 %s đã mua: %s. Đang nhận: %s.";
    public static final String NOTHING = "chưa có gì";
    public static final String DUE_SET = "🛒 Hạn mua xong: %s.";
    public static final String SPLIT = "🛒 Chia %d người:%s";
    public static final String SPLIT_LINE = "\n• %s: %s";
    public static final String SPLIT_PERSON = "Người %d";
    public static final String SPLIT_NONE = "Danh sách không còn món nào để chia.";
    public static final String LEFT = "🛒 Còn %s.";
    public static final String LEFT_NONE = "🎉 Mua đủ hết rồi.";
    public static final String REMIND = "🛒 Còn chờ:%s";
    public static final String REMIND_NOBODY = "chưa ai nhận";
    public static final String DROPPED_OUT = "🛒 %s rút, các món trả lại danh sách: %s.";
    public static final String COST_SET = "✅ %s mua %s hết %s. Cả danh sách đang hết %s.";
    public static final String REPLACE = "🛒 Không có %s, đổi thành %s được không? Ai đồng ý thì nhắn “thêm %s” rồi “bỏ %s”.";
    public static final String ASK_CLOSE = "Đóng %s, còn %d món chưa mua? Nhắn “đồng ý” để đóng, “thôi” để giữ.";
    public static final String CLOSED = "🏁 Đã đóng danh sách. Mua %d món%s.";
    public static final String CLOSED_COST = ", hết %s";
    public static final String TOTAL = "🧾 Cả danh sách hết %s, chia %d người, mỗi người %s.%s Con số này chưa ghi vào sổ của ai.";
    public static final String TOTAL_REST = " Lẻ %s.";
    public static final String TOTAL_NONE = "🧾 Chưa ai ghi mua hết bao nhiêu. Nhắn “mua sữa hết 50k” để mình cộng.";
    public static final String HISTORY = "📜 Các món đã bỏ:%s\nLấy lại thì nhắn “khôi phục món vừa xóa”.";
    public static final String HISTORY_LINE = "\n• %s, %s bỏ";
    public static final String MOVED_PRIVATE = "🛒 Đã chuyển %s sang danh sách riêng của bạn, người khác không thấy nữa.";
    public static final String MOVED_SHARED = "🛒 %s đang ở danh sách chung rồi.";
    public static final String NOTIFY_ON = "🔔 Được, ai đổi danh sách mình báo bạn.";
    public static final String NOTIFY_OFF = "🔕 Đã tắt báo của danh sách chung.";
    public static final String NOTICE_ADDED = "🛒 %s vừa thêm %s vào danh sách chung.";
    public static final String INVITE = "🔑 Mã mời: %s\n%s nhắn cho mình “vào ví %s” là dùng chung được. Mã dùng một lần, hết hạn sau 24 giờ. Người vào sẽ thấy cả %s.";
    public static final String OWNER_ONLY = "Chỉ chủ ví mời hoặc cho ra được.";
    public static final String ASK_REMOVE_MEMBER = "Cho %s ra khỏi danh sách chung nghĩa là ra khỏi cả %s. Nhắn “đồng ý” để làm, “thôi” để giữ.";
    public static final String MEMBER_REMOVED = "Đã cho %s ra.";
    public static final String MEMBER_UNKNOWN = "%s chưa vào nên không cần bỏ. Mình đã hủy mã mời đang chờ.";

    private SharedListMessages() {
    }
}
