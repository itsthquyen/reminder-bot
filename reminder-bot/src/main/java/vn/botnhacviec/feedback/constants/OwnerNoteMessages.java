package vn.botnhacviec.feedback.constants;

/** Câu chữ của phần góp ý gửi tới chủ bot. Chỗ %s được điền bằng formatted(). */
public final class OwnerNoteMessages {

    public static final String ASK = "📮 Bạn muốn %s điều gì? Nhắn luôn trong tin sau, mình chuyển tới người làm bot.";
    public static final String SENT = "📮 Đã chuyển %s của bạn tới người làm bot, cảm ơn bạn:\n“%s”";
    public static final String SENT_BY_OWNER = "📮 Đã ghi lại %s của bạn:\n“%s”\nXem lại bằng “xem góp ý”.";
    public static final String MASKED = "\nTên người, số dài và đường dẫn đã được che.";
    public static final String NEVER_MIND = "Được, lúc nào cần thì nhắn “góp ý: …” nhé.";
    public static final String TOO_SHORT = "📮 Bạn viết rõ hơn một chút giúp mình, ví dụ “góp ý: nút Hoàn tác khó thấy quá”.";
    public static final String TOO_LONG = "📮 Lời nhắn dài quá %d chữ cái nên chưa gửi. Bạn tách thành vài tin giúp mình.";
    public static final String ENOUGH = "📮 Hôm nay bạn đã gửi đủ %d lời nhắn. Mai bạn gửi tiếp nhé.";
    public static final String PASSWORD = "🔒 Câu này có mật khẩu nên mình không gửi đi. Bạn xóa tin vừa rồi nhé.";
    public static final String TO_OWNER = "%s Người dùng số %d %s:\n“%s”";
    public static final String LIST = "📮 Các lời nhắn gần đây:";
    public static final String LINE = "\n%s %s · người dùng số %d: %s";
    public static final String LIST_NONE = "📮 Chưa có lời nhắn nào.";

    private OwnerNoteMessages() {
    }
}
