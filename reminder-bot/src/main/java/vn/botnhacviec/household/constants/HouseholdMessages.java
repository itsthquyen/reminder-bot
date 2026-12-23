package vn.botnhacviec.household.constants;

public final class HouseholdMessages {

    public static final String DEFAULT_NAME = "ví chung";
    public static final String CREATED = "👪 Đã tạo %s. Ví này tách hẳn ví riêng: người trong ví chỉ thấy những khoản ghi vào đây.\nMời người khác bằng “cho mình mã mời”. Lúc này bạn nhắn “tiền chợ 200k” là ghi vào %s. Muốn lúc nào cũng vậy thì nhắn “từ giờ mặc định ghi ví chung”.";
    public static final String INVITE = "🔑 Mã mời vào %s: %s\n%s nhắn cho mình “vào ví %s” là xong. Mã dùng một lần, hết hạn sau 24 giờ. Đừng gửi mã vào nhóm đông người.";
    public static final String INVITE_ANYONE = "Người kia";
    public static final String INVITE_VIEWER = " Người này chỉ xem, không ghi được.";
    public static final String REVOKED = "Đã hủy mã mời. Muốn mời lại thì nhắn “cho mình mã mời”.";
    public static final String FULL = "Ví đã đủ %d người.";
    public static final String JOINED = "👪 Bạn đã vào %s cùng %s. Nhắn “tiền chợ 200k” là ghi vào ví này. Ví riêng của bạn vẫn riêng.";
    public static final String JOINED_NOTICE = "👪 %s vừa vào %s.";
    public static final String BAD_CODE = "Mã này sai, đã dùng hoặc hết hạn. Bạn xin mã mới nhé.";
    public static final String ALREADY_IN = "Bạn đang ở trong %s rồi.";
    public static final String MEMBERS = "👪 %s có %s.";
    public static final String NOT_YET = "👪 %s chưa nhập mã nên chưa vào. Trong ví đang có %s.";
    public static final String ROLE_VIEWER = "👪 %s chỉ xem, không ghi được.";
    public static final String ROLE_MEMBER = "👪 %s ghi được vào ví.";
    public static final String ROLE_LATER = "👪 %s chưa vào ví. Mình đưa mã mời có sẵn quyền này:\n\n%s";
    public static final String RENAMED = "👪 Đã đổi tên ví thành %s.";
    public static final String OPENING = "👪 Đã ghi số dư ban đầu của %s là %s.";
    public static final String CANCELLED = "Được, đã bỏ %s.";
    public static final String NOT_FOUND = "Bạn chưa có ví chung nào. Nhắn “tạo ví gia đình” để bắt đầu.";
    public static final String SELECTED = "👪 Đang ghi vào %s. Mười lăm phút không nói tới thì mình trở về ví riêng, hoặc bạn nhắn “quay lại ví riêng”.";
    public static final String PERSONAL = "👛 Được, từ giờ ghi vào ví riêng.";
    public static final String STATUS_SHARED = "👪 Đang ghi vào %s.";
    public static final String STATUS_PERSONAL = "👛 Đang ghi vào ví riêng.";
    public static final String DEFAULT = "👪 Được, câu chi trơn mình ghi vào %s. Khoản riêng thì thêm chữ “ví riêng”.";

    public static final String ADDED = "👪 %s · %s −%s%s\n%s";
    public static final String LEFT_OVER = "Ví còn %s.";
    public static final String SPENT = "Tổng đã chi từ ví này %s.";
    public static final String PAID_BY = " (%s trả)";
    public static final String CONTRIBUTED = "👪 %s góp %s vào %s. Ví còn %s.";
    public static final String MOVED = "👛 Đã lấy “%s” %s ra khỏi %s, ghi sang ví riêng.";
    public static final String PAYER = "👪 Đã ghi %s trả khoản “%s”.";
    public static final String EDITED = "👪 Đã sửa “%s” thành %s. %s";
    public static final String DELETED = "👪 Đã xóa “%s” %s. %s";
    public static final String OTHERS_ENTRY = "Khoản này do %s ghi nên %s phải tự xóa hoặc sửa. Chủ ví cũng làm được.";
    public static final String NOTHING = "Ví chưa có khoản nào để sửa.";
    public static final String NO_WRITE_VIEWER = "Bạn chỉ có quyền xem %s. Nhờ chủ ví cho quyền ghi nhé.";
    public static final String NO_WRITE_LOCKED = "%s đang khóa, chỉ chủ ví ghi được.";
    public static final String ALERT = "👪 %s vừa ghi %s %s vào %s.";
    public static final String ALERT_SET = "👪 Được, ai trong ví ghi khoản từ %s mình báo bạn.";

    public static final String BALANCE = "👪 %s còn %s (góp %s, chi %s).";
    public static final String BY_MEMBER = "👪 Tháng này trong %s:%s";
    public static final String LINE = "\n• %s: %s";
    public static final String NONE_THIS_MONTH = "👪 Tháng này %s chưa có khoản chi nào.";
    public static final String PERSON = "👪 %s trong %s:%s";
    public static final String PERSON_NONE = "👪 %s chưa có khoản nào trong %s.";
    public static final String ENTRY_LINE = "\n• %s · %s %s";
    public static final String LATEST = "👪 Mới nhất: %s %s, %s ghi ngày %s%s.";
    public static final String AUTHOR = "👪 “%s” %s do %s ghi.";
    public static final String CONTRIBUTIONS = "👪 Đã góp vào %s:%s";
    public static final String NO_CONTRIBUTION = "👪 Chưa ai góp vào %s. Nhắn “mình góp 1tr” hoặc “Lan bỏ vào 1tr”.";
    public static final String SETTLE = "👪 Tính theo %s, mỗi người nên chịu %s:%s";
    public static final String SETTLE_BY_GIVEN = "tiền góp";
    public static final String SETTLE_BY_PAID = "tiền đã trả";
    public static final String SETTLE_LINE = "\n• %s đưa %s %s";
    public static final String SETTLE_EVEN = "👪 Mọi người đang ngang nhau, không ai phải bù.";
    public static final String SETTLE_ALONE = "👪 Ví mới có một người nên chưa chia được.";
    public static final String EXPORT = "👪 %s, %d khoản gần nhất:%s\n\nCòn %s. Xuất ra tệp Excel cho ví chung chưa có, bạn chuyển tiếp tin này giúp mình.";
    public static final String CONTRIBUTION_LABEL = "góp vào";
    public static final String NO_LABEL = "chi chung";

    public static final String HELP_PRIVACY = "Không. %s chỉ thấy khoản ghi vào ví chung. Ví riêng, sổ nợ, ghi chú, lời nhắc của bạn nằm ở chỗ khác, người trong ví không xem được bằng cách nào.";
    public static final String HELP_LIMIT = "Tối đa %d người một ví.";
    public static final String HELP_ZALO = "Bot đã nối kênh nào thì người kia dùng kênh đó: họ nhắn riêng với bot trên Zalo rồi gửi mã mời là vào được. Không dùng kênh nào thì bạn ghi hộ, ví dụ “Lan trả tiền chợ 200k”.";
    public static final String HELP_LEAVE = "Không mất. Khoản đã ghi ở lại ví chung và vẫn hiện tên người ghi, chỉ là bạn không xem được nữa.";
    public static final String ASK_LEAVE = "Rời %s? Khoản bạn đã ghi ở lại ví, nhưng bạn không xem được nữa. Nhắn “đồng ý” để rời, “thôi” để ở lại.";
    public static final String OWNER_MUST_HAND_OVER = "Bạn là chủ %s nên cần giao quyền trước: “giao quyền chủ ví cho Lan”, hoặc “giải tán ví này”.";
    public static final String LEFT = "Bạn đã rời %s.";
    public static final String ASK_REMOVE = "Cho %s ra khỏi %s? Khoản đã ghi vẫn ở lại. Nhắn “đồng ý” để làm, “thôi” để giữ.";
    public static final String REMOVED = "Đã cho %s ra khỏi %s.";
    public static final String REMOVED_NOTICE = "👪 Bạn không còn ở trong %s.";
    public static final String NOT_A_MEMBER = "%s chưa ở trong %s. Mình đã hủy các mã mời đang chờ để người này không vào được nữa.";
    public static final String ASK_DELETE = "Giải tán %s? Xóa cả %d khoản đã ghi, không lấy lại được. Nhắn “đồng ý” để xóa, “thôi” để giữ.";
    public static final String DISBANDED = "Đã giải tán %s.";
    public static final String DISBANDED_NOTICE = "👪 %s đã được chủ ví giải tán.";
    public static final String ASK_OWNER = "Giao quyền chủ %s cho %s? Sau đó bạn là thành viên thường. Nhắn “đồng ý” để giao, “thôi” để giữ.";
    public static final String OWNER_CHANGED = "👪 %s giờ là chủ %s.";
    public static final String OWNER_UNKNOWN = "%s chưa vào ví nên chưa giao được.";
    public static final String LOCKED = "🔒 Đã khóa %s, chỉ bạn ghi được. Nhắn “mở khóa ví” để mở.";
    public static final String UNLOCKED = "🔓 Đã mở %s, mọi người ghi được.";
    public static final String OWNER_ONLY = "Việc này chỉ chủ ví là %s làm được.";
    public static final String KEPT = "Được, mình giữ nguyên.";

    // câu nhờ phần thu chi cá nhân làm
    public static final String PERSONAL_EXPENSE = "chi %s %dđ";
    public static final String PERSONAL_REPORT = "tháng này chi bao nhiêu";
    public static final String PERSONAL_BALANCE = "các ví còn bao nhiêu";

    private HouseholdMessages() {
    }
}
