package vn.botnhacviec.flashcard.constants;

public final class FlashcardMessages {

    public static final String DEFAULT_DECK = "Từ mới";
    public static final String ADDED_ONE = "🗂️ Đã thêm vào bộ %s: %s = %s.";
    public static final String ADDED_MANY = "🗂️ Đã thêm %d thẻ vào bộ %s.%s";
    public static final String SKIPPED_KNOWN = " %d thẻ có sẵn rồi nên bỏ qua.";
    public static final String DUPLICATE = "🗂️ Thẻ “%s” đã có trong bộ %s, nghĩa là “%s”.";
    public static final String FULL = "Bộ %s đã đủ %d thẻ. Bạn tạo bộ mới bằng “tạo bộ thẻ …” nhé.";
    public static final String HOW_TO_ADD = "Bạn nhắn dạng “thêm từ: apple = quả táo”. Dán nhiều dòng một lần cũng được.";
    public static final String DECK_CREATED = "🗂️ Đã tạo bộ %s. Gửi thẻ theo dạng “apple = quả táo”.";
    public static final String DECK_USED = "🗂️ Đang dùng bộ %s, có %d thẻ.";
    public static final String DECK_NONE = "Chưa có bộ thẻ nào tên “%s”.";
    public static final String DECK_RENAMED = "🗂️ Đã đổi tên bộ thành %s.";
    public static final String DECK_COUNT = "🗂️ Bộ %s có %d thẻ, đã học %d, chưa học %d.";
    public static final String CARD_MOVED = "🗂️ Đã chuyển thẻ “%s” sang bộ %s.";
    public static final String CARD_EDITED = "🗂️ Đã sửa: %s = %s.";
    public static final String CARD_DELETED = "Đã xóa thẻ “%s”.";
    public static final String CARD_MEANING = "🗂️ %s = %s.%s";
    public static final String EXAMPLE = " Ví dụ: %s";
    public static final String EXAMPLE_SET = "🗂️ Đã thêm ví dụ cho “%s”: %s";
    public static final String REVERSED = "🗂️ Bộ %s sẽ hỏi ngược: cho nghĩa, bạn nhớ từ.";
    public static final String NOTHING = "Bạn chưa có thẻ nào. " + HOW_TO_ADD;
    public static final String ASK_EDIT = "Nghĩa đúng của “%s” là gì? Nhắn “sửa thành %s = …”.";
    public static final String ASK_DELETE = "Xóa bộ %s cùng %d thẻ? Nhắn “đồng ý” để xóa, “thôi” để giữ.";
    public static final String DECK_DELETED = "Đã xóa bộ %s.";
    public static final String KEPT = "Được, mình giữ nguyên.";

    public static final String QUESTION = "🗂️ %s\nNhớ lại rồi bấm chấm, hoặc xem đáp án. Còn %d thẻ.";
    public static final String ANSWER = "🗂️ %s = %s.%s\nBạn nhớ tới đâu?";
    public static final String HINT = "💡 Đáp án bắt đầu bằng “%s”, dài %d ký tự.";
    public static final String GRADED = "%s = %s · %s, gặp lại %s.";
    public static final String AGAIN_TODAY = "trong hôm nay";
    public static final String AFTER_DAYS = "sau %d ngày";
    public static final String REGRADED = "Đã chấm lại “%s” thành %s, gặp lại %s.";
    public static final String SKIPPED = "Để “%s” sang mai.";
    public static final String FINISHED = "🎉 Hôm nay ôn xong rồi. Đã ôn %d thẻ, nhớ %d.";
    public static final String NOTHING_DUE = "🗂️ Hôm nay không còn thẻ nào tới lượt. Thẻ gần nhất: %s.";
    public static final String NO_WEAK = "🗂️ Chưa có thẻ nào bạn hay quên.";
    public static final String STOPPED = "Được, nghỉ. Còn %d thẻ, mai nhắn “ôn bài” để học tiếp.";
    public static final String STATUS = "🗂️ Hôm nay còn %d thẻ: %d thẻ cũ tới lượt, %d thẻ mới.";
    public static final String SPREAD = "🗂️ Đã giãn: hôm nay ôn %d thẻ, %d thẻ còn lại chia sang các ngày sau, mỗi ngày %d thẻ.";
    public static final String SPREAD_NONE = "🗂️ Hôm nay chỉ có %d thẻ tới lượt nên không cần chia ra.";
    public static final String WELCOME_BACK = "Bạn nghỉ một thời gian nên dồn %d thẻ. Mình chia ra, hôm nay chỉ ôn %d thẻ.\n\n";

    public static final String PER_DAY = "🗂️ Bộ %s: mỗi ngày học %d thẻ mới.";
    public static final String PAUSED = "🗂️ Đã tạm dừng bộ %s. Khi nào học lại, nhắn “học lại đi”.";
    public static final String RESUMED = "🗂️ Học lại bộ %s.%s";
    public static final String REMIND_TEXT = "Ôn bài, nhắn “ôn bài” để bắt đầu";
    public static final String REMIND_ON = "⏰ Đã đặt nhắc ôn bài mỗi ngày lúc %s.";
    public static final String WEEK = "📊 Tuần này học %d thẻ mới, ôn %d lượt, nhớ %d%%.";
    public static final String WEEK_NONE = "📊 Tuần này chưa ôn thẻ nào.";
    public static final String WEAK = "📊 Hay quên nhất:%s";
    public static final String WEAK_LINE = "\n• %s = %s (quên %d lần)";
    public static final String STREAK = "🔥 Chuỗi ôn bài: %d ngày liền.";
    public static final String STREAK_NONE = "Chuỗi ôn bài đang là 0 ngày. Ôn một thẻ hôm nay là bắt đầu lại được.";
    public static final String FINISH = "📊 Bộ %s còn %d thẻ chưa học. Mỗi ngày %d thẻ thì khoảng %s học hết.";
    public static final String FINISH_DONE = "📊 Bộ %s đã học hết thẻ mới, giờ chỉ còn ôn lại.";
    public static final String SHARE = "🗂️ Bộ %s để gửi %s:%s\n\nBạn chuyển tiếp tin này. Người nhận dán lại sau chữ “thêm từ:” là dùng được.";
    public static final String EXPORT = "🗂️ Bộ %s:%s";
    public static final String CARD_LINE = "\n%s = %s";
    public static final String MORE = "\n… và %d thẻ nữa. Tải hết trong tệp dữ liệu cá nhân ở Cài đặt trên web.";
    public static final String IMPORT = "Bot chưa đọc thẳng tệp Excel cho thẻ. Bạn chép hai cột từ và nghĩa trong Excel rồi dán vào sau chữ “thêm từ:”, tối đa %d dòng một lần.";
    public static final String MIXED = "Đã thêm bộ %s vào lượt ôn.\n\n";
    public static final String SHOW_BUTTON = "Xem đáp án";

    private FlashcardMessages() {
    }
}
