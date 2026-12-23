package vn.botnhacviec.webapp.constants;

/** Lời hướng dẫn cài và dùng trang web như ứng dụng. */
public final class WebAppMessages {

    public static final String INSTALL = "📱 Bot có trang web cài được như ứng dụng.\n%s\nNhắn “gửi link đi” để lấy đường dẫn.";
    public static final String INSTALL_IOS = "Trên iPhone, iPad: mở trang bằng Safari › nút Chia sẻ › “Thêm vào MH chính”.";
    public static final String INSTALL_ANDROID = "Trên Android: mở trang bằng Chrome › menu ⋮ › “Cài đặt ứng dụng” hoặc “Thêm vào màn hình chính”.";
    public static final String INSTALL_DESKTOP = "Trên máy tính: mở trang bằng Chrome, Edge hoặc Cốc Cốc › biểu tượng cài đặt ở cuối thanh địa chỉ.";
    public static final String INSTALL_FIREFOX = "Firefox trên máy tính chưa cài trang web như ứng dụng được. Bạn dùng Chrome, Edge hoặc Cốc Cốc giúp mình; trên điện thoại Firefox vẫn thêm được ra màn hình.";
    public static final String INSTALL_SAFARI = "Safari trên iPhone: nút Chia sẻ › “Thêm vào MH chính”. Trên máy Mac: menu Tệp › “Thêm vào Dock”.";
    public static final String NO_BUTTON = "Không thấy nút cài thường do mở trang trong Telegram hoặc Zalo. Bạn bấm “Mở bằng trình duyệt”, rồi dùng Safari (iPhone) hoặc Chrome (Android).";
    public static final String STORE = "Chưa có trên App Store hay CH Play. Trang web cài thẳng từ trình duyệt, không qua kho ứng dụng.";
    public static final String PRICE = "Không mất tiền.";
    public static final String SIZE = "Rất nhẹ, dưới 1 MB, vì đây là trang web chứ không phải ứng dụng tải về.";
    public static final String UNINSTALL = "Giữ biểu tượng rồi chọn Xóa, như gỡ ứng dụng thường. Dữ liệu vẫn còn trong bot.";
    public static final String OTHER_DEVICE = "Được, mỗi người cài trên máy của mình và đăng nhập bằng tài khoản riêng. Đừng đưa đường dẫn đăng nhập của bạn cho người khác.";
    public static final String TELEGRAM = "Không cần mở Telegram để xem, nhưng lời nhắc vẫn gửi qua Telegram hoặc Zalo, và lần đăng nhập đầu cần lấy đường dẫn trong chat.";
    public static final String ACCOUNT = "Đúng, dùng chung tài khoản với bot. Ghi ở đâu cũng thấy ở cả hai bên.";
    public static final String REQUIREMENT = "Máy chạy được trình duyệt trong khoảng ba năm gần đây là dùng được: iOS 16.4 hoặc Android 8 trở lên.";
    public static final String TROUBLESHOOT = "Bạn thử: tải lại trang, cập nhật trình duyệt, rồi mở lại bằng đường dẫn mới từ “/dangnhap”. Vẫn lỗi thì gửi mình ảnh chụp màn hình.";
    public static final String OFFLINE = "Mất mạng thì mở được khung ứng dụng nhưng không xem được dữ liệu. Mình không lưu tiền bạc hay ghi chú trên máy để tránh lộ khi mất điện thoại.";
    public static final String REFRESH = "Kéo xuống để tải lại. Dữ liệu luôn lấy mới từ máy chủ, không có bản cũ trên máy.";
    public static final String PUSH = "Trang web chưa có thông báo riêng. Lời nhắc vẫn tới qua Telegram hoặc Zalo.";
    public static final String LOCK = "Bạn bật mã PIN bằng /pin; trang web sẽ hỏi PIN khi mở lại. Cho mượn máy thì nên bấm Đăng xuất trong Cài đặt.";
    public static final String FONT = "Phóng to bằng cỡ chữ của trình duyệt hoặc Cài đặt › Màn hình › Cỡ chữ của điện thoại, trang tự to theo.";
    public static final String DARK = "Có. Bấm biểu tượng mặt trăng ở góc trên để đổi sáng, tối.";
    public static final String UPDATE = "Không cần làm gì. Mở lại ứng dụng khi có mạng là tự dùng bản mới.";
    public static final String SYNC = "Có, hai bên dùng chung một nguồn dữ liệu. Sửa ở đâu bên kia cũng thấy ngay sau khi tải lại.";
    public static final String CHAT = "Được. Phần lớn việc xem và ghi đều làm được trong chat; web tiện hơn khi xem biểu đồ, lịch và danh sách dài.";
    public static final String LINK_ONCE = "Đường dẫn đăng nhập chỉ dùng một lần và hết hạn sau ít phút. Cần nữa thì nhắn /dangnhap.";
    public static final String DONE = "👌 Tuyệt. Lần đầu mở thì đăng nhập bằng đường dẫn từ /dangnhap.";
    public static final String PRIVATE_LINK = "Đừng gửi đường dẫn này cho người khác: ai mở cũng vào được tài khoản của bạn. Muốn chia sẻ, bạn chụp màn hình hoặc xuất tệp rồi gửi.";
    public static final String PAGE = "🌐 Trang %s nằm trong mục “%s”. Đường dẫn đăng nhập ở ngay dưới.";
    public static final String MONTH = "🌐 Trong trang Thu chi, bấm mũi tên cạnh tên tháng để xem tháng trước. Đường dẫn đăng nhập ở ngay dưới.";
    public static final String ASK_LOGOUT = "Đăng xuất trang web trên mọi máy? Chat với bot không bị ảnh hưởng. Nhắn “đồng ý” để làm, “thôi” để giữ.";
    public static final String LOST_PHONE = "Mình có thể đăng xuất trang web trên mọi máy ngay. Nhắn “đồng ý” để làm. Bạn cũng nên khóa Telegram, Zalo từ máy khác.";
    public static final String LOGGED_OUT = "Đã đăng xuất trang web trên mọi máy. Đăng nhập lại bằng /dangnhap.";
    public static final String KEPT = "Được, mình giữ nguyên.";
    public static final String SESSIONS = "Đang đăng nhập trang web ở %d nơi:%s\nMuốn thoát hết, nhắn “đăng xuất hết các máy”.";
    public static final String SESSION_LINE = "\n• từ %s, dùng gần nhất %s";
    public static final String SESSIONS_NONE = "Hiện không có máy nào đang đăng nhập trang web.";
    public static final String LOGIN_COMMAND = "/dangnhap";
    public static final String EXPORT = "📄 Xuất Excel và PDF nằm trong trang Thu chi, nút “Xuất báo cáo”. Đường dẫn đăng nhập ở ngay dưới.";

    private WebAppMessages() {
    }
}
