package vn.botnhacviec.phraseguess.constants;

public final class PhraseGuessMessages {

    public static final String ASK_ONE = "🤔 Ý bạn là “%s”?";
    public static final String ASK_MANY = "🤔 Mình chưa chắc ý bạn. Bạn muốn:";
    public static final String YES = "Đúng, làm đi";
    public static final String NONE_OF_THESE = "Không phải";
    /** Câu sẽ chạy khi người dùng bấm “Không phải”. */
    public static final String STOP = "thôi";
    public static final String NEED_DETAILS = "🤔 Ý bạn là %s? Bạn nhắn rõ hơn giúp mình, ví dụ “%s”.";
    public static final String NOT_POSSIBLE = "🤔 Mình hiểu là bạn muốn %s, nhưng chưa tìm thấy gì để làm với câu này. Thử nhắn: “%s”.";
    public static final String IN_GROUP = "👥 Việc “%s” làm trong nhóm chat có thêm mình vào. Ở đó bạn nhắn: “%s”.";
    public static final String HELLO = "😊 Mình đây. Bạn cần gì cứ nhắn nhé.";
    public static final String SORRY = "Xin lỗi, mình hiểu sai ý bạn. Bạn nói lại ngắn gọn giúp mình nhé, hoặc nhắn /help để xem câu mẫu.";
    public static final String INSTALL_WEB = "📱 Mở trang web của bot trên điện thoại, bấm Chia sẻ (iPhone) hoặc nút ba chấm (Android), rồi chọn “Thêm vào màn hình chính”.";
    public static final String NO_UNDO = "↩️ Mình chưa hoàn tác được mọi việc. Khoản vừa ghi thì nhắn “xóa khoản vừa rồi”, trả nợ nhầm thì nhắn “hoàn tác” ngay sau đó. Ghi chú hay lịch đã xóa thì mình không lấy lại được.";

    private PhraseGuessMessages() {
    }
}
