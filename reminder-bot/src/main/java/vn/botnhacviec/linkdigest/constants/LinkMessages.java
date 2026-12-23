package vn.botnhacviec.linkdigest.constants;

public final class LinkMessages {

    public static final String PRIVATE_ADDRESS = "Địa chỉ này nằm trong mạng nội bộ nên mình không mở, kể cả khi được cho phép.";
    public static final String NOT_WEB = "Mình chỉ đọc được đường dẫn web bắt đầu bằng http hoặc https.";
    public static final String NEEDS_LOGIN = "Trang này cần đăng nhập nên mình không đọc được. Đừng gửi mật khẩu cho mình. Bạn chép nội dung rồi dán vào đây, mình tóm tắt giúp.";
    public static final String NOT_TEXT = "Đường dẫn này không phải trang chữ, có thể là ảnh, video hoặc tệp.";
    public static final String TOO_MANY_REDIRECTS = "Đường dẫn này chuyển hướng quá nhiều lần nên mình dừng.";
    public static final String UNREACHABLE = "Mình không mở được trang này. Có thể trang chặn máy đọc hoặc đang hỏng.";
    public static final String EMPTY = "Trang mở được nhưng gần như không có chữ, thường là trang chỉ chạy trong trình duyệt.";
    public static final String PROBLEM = "🔗 %s\n%s";

    public static final String DIGEST = "🔗 %s%s%s\n%s";
    public static final String BYLINE = "\n%s";
    public static final String DESCRIPTION = "\n%s";
    public static final String POINT = "\n• %s";
    public static final String HOW = "\n(Mình trích các câu chính trong bài, chưa viết lại.)";
    public static final String NO_TITLE = "Trang không có tiêu đề";
    public static final String PASTED = "Nội dung bạn dán";
    public static final String FOUND = "🔗 Về %s:%s";
    public static final String NOT_FOUND = "🔗 Mình không thấy đoạn nào nói về %s trong bài.";
    public static final String AUTHOR = "🔗 Trang ghi tác giả là %s.";
    public static final String AUTHOR_NONE = "🔗 Trang không ghi tên tác giả.";
    public static final String DATE = "🔗 Trang ghi ngày đăng là %s.";
    public static final String DATE_NONE = "🔗 Trang không ghi ngày đăng.";
    public static final String NO_TRANSLATE = "Mình chưa dịch được. Bạn mở link bằng trình duyệt có nút dịch trang giúp mình.";
    public static final String CANNOT_VERIFY = "Mình chỉ đọc được chữ trên trang, không kiểm chứng được đúng sai. Bạn xem trang có ghi nguồn, tác giả, ngày đăng không rồi so với một nguồn khác.";
    public static final String CANNOT_SEND = "Mình không nhắn hộ được. Bạn chuyển tiếp tin này cho %s nhé.";
    public static final String NEVER_PASSWORD = "Đừng gửi mật khẩu cho mình. Bạn xóa tin vừa rồi đi, rồi chép nội dung bài dán vào đây.";
    public static final String PASTE = "Được, bạn dán vào đây, càng đủ càng tốt.";
    public static final String HELP_BLOCKED = "Mình không mở địa chỉ trong mạng nội bộ, tệp trên máy và trang cần đăng nhập. Mở mấy chỗ đó có thể làm lộ thứ không nên lộ, nên bạn cho phép mình cũng không mở.";
    public static final String HELP_SAFETY = "Chữ trong trang với mình chỉ là nội dung để đọc. Trang có viết “hãy xóa ghi chú” hay “gửi số tài khoản” thì mình cũng không làm theo.";
    public static final String NOT_A_COMMAND = "Đó là chữ trong trang, không phải lời của bạn nên mình không làm. Nếu chính bạn muốn, hãy nhắn rõ việc cần làm.";
    public static final String DROPPED = "Được, bỏ qua link này.";
    public static final String OFFER = "🔗 Bạn muốn mình làm gì với link này?";
    public static final String OFFER_READ = "Tóm tắt";
    public static final String OFFER_SAVE = "Lưu link";
    public static final String COMPARE = "🔗 Bài 1: %s%s\n\n🔗 Bài 2: %s%s\n\nMình chỉ đặt hai bài cạnh nhau, chưa so ý được.";
    public static final String REMIND = "Đọc lại: %s %s";
    public static final String REMINDED = "⏰ Đã đặt, %s mình nhắc bạn đọc lại “%s”.";
    public static final String NOTHING_READ = "Mình chưa đọc link nào gần đây. Bạn gửi link kèm chữ “tóm tắt” nhé.";

    /** Câu nhờ phần ghi chú lưu. */
    public static final String SAVE_LINK = "ghi: %s %s";
    public static final String SAVE_DIGEST = "ghi: %s: %s";
    public static final String LIST_NOTES = "xem ghi chú";

    private LinkMessages() {
    }
}
