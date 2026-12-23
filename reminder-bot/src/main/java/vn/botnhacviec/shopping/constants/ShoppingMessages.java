package vn.botnhacviec.shopping.constants;

public final class ShoppingMessages {

    public static final String DEFAULT_TITLE = "Đi chợ";
    public static final String HEADER = "🛒 %s · còn %d/%d món";
    public static final String ALL_DONE_HEADER = "🛒 %s · đã mua đủ %d món";
    public static final String OPEN_LINE = "\n☐ %s";
    public static final String DONE_LINE = "\n☑ %s";
    public static final String QUANTITY = " · %s";
    public static final String NOTE = " (%s)";
    public static final String ASSIGNED = " — %s lo";
    public static final String CHECKED_BY = " — %s đã mua";
    public static final String OPEN_BUTTON = "☐ %s";
    public static final String DONE_ALL_BUTTON = "✅ Mua đủ rồi";
    public static final String ADDED = "Đã thêm %s.\n\n%s";
    public static final String CHANGED = "%s\n\n%s";
    public static final String REMOVED = "Đã bỏ %s.";
    public static final String REPLACED = "Đã đổi %s thành %s.";
    public static final String QUANTITY_SET = "Đã ghi %s: %s.";
    public static final String NOTED = "Đã ghi chú cho %s: %s.";
    public static final String CHECKED = "Đã gạch %s.";
    public static final String UNCHECKED = "Đã bỏ gạch %s.";
    public static final String KEPT = "Để %s lại cho lần sau.";
    public static final String OUT_OF_STOCK = "hết hàng";
    public static final String ASK_TOTAL = "🎉 Mua đủ rồi! Hết bao nhiêu tiền? Nhắn số tiền để mình ghi vào chi tiêu, hoặc “khỏi ghi”.";
    public static final String NOT_RECORDED = "Được, mình không ghi khoản chi nào.";
    public static final String EMPTY = "🛒 Danh sách đi chợ đang trống. Nhắn “cần mua trứng, sữa” để thêm.";
    public static final String CONFIRM_CLEAR = "Xóa hết %d món trong danh sách %s? Nhắn “ừ” để xóa, “thôi” để giữ.";
    public static final String CLEARED = "Đã xóa danh sách.";
    public static final String KEPT_LIST = "Giữ nguyên danh sách.";
    public static final String TEMPLATE_SAVED = "Đã lưu làm danh sách mẫu. Lần sau nhắn “giống tuần trước” để dùng lại.";
    public static final String NOTHING_TO_REUSE = "Chưa có danh sách cũ nào để dùng lại.";
    public static final String CREATED = "Đã lập danh sách %s. Nhắn các món cần mua nhé.";
    public static final String FORWARD_THIS = "Bạn chuyển tiếp tin này cho %s nhé:\n\n%s";
    public static final String NOT_IN_LIST = "Danh sách không có “%s”, mình chưa bỏ gì.\n\n%s";
    public static final String PLACE_SET = "Đã ghi: mua ở %s.";
    public static final String HISTORY = "🛒 Lần gần nhất bạn mua: %s.";
    public static final String NO_HISTORY = "Mình chưa thấy danh sách nào đã mua xong.";
    public static final String RECORD_ITEM_COMMAND = "chi mua %s %s";
    public static final String RECORD_COMMAND = "chi đi chợ %d đồng";

    private ShoppingMessages() {
    }
}
