package vn.botnhacviec.reminder.constants;

/** Câu chữ của lời nhắc: lúc đặt, lúc tới giờ, danh sách, tóm tắt buổi sáng. */
public final class ReminderReplyMessages {

    public static final String DA_DAT_NHAC = "✅ Đã đặt nhắc: ";
    public static final String LAP_LAI = "\n🔁 Lặp lại ";
    public static final String NHAC_TRUOC = "\n🔔 Nhắc trước ";
    public static final String SAT_GIO_ROI_NEN_MINH = " (sát giờ rồi nên mình nhắc ngay)";
    public static final String BAN_CHUA_NOI_GIO_NEN = "\nℹ️ Bạn chưa nói giờ nên mình chọn ";
    public static final String DOI_GIO_SUA = ". Đổi giờ: /sua ";
    public static final String BAN_CHUA_CO_VIEC_NAO = "📭 Bạn chưa có việc nào sắp tới.";
    public static final String HET_DANH_SACH_XEM_LAI = "Hết danh sách. Xem lại bằng /list.";
    public static final String VIEC_SAP_TOI_2 = "📋 Việc sắp tới (%s)\n";
    public static final String REPEAT_MARK = "🔁 ";
    public static final String DEN_GIO = "⏰ Đến giờ: ";
    public static final String DUE_TIME_MARK = "\n🕗 ";
    public static final String CON = "\n📌 Còn ";
    public static final String NUA_LA_DEN_GIO = " nữa là đến giờ";
    public static final String LAN_TOI = "\n🔁 Lần tới: ";
    public static final String XONG = "✔️ Xong";
    public static final String SNOOZE_15 = "⏰ +15 phút";
    public static final String TONIGHT = "🌙 Tối nay";
    public static final String MORNING = "🌅 Sáng mai";
    public static final String DUE_TEXT_1_GIO = "⏰ +1 giờ";
    public static final String MAI = "📅 Mai";
    public static final String CHAO_BUOI_SANG_HOM_NAY = "☀️ Chào buổi sáng! Hôm nay ";
    public static final String CHUA_CO_VIEC_NAO = " bạn chưa có việc nào.";
    public static final String BAN_CO = " bạn có ";
    public static final String VIEC = " việc:\n";
    public static final String XEM_TAT_CA_LIST = "\n\nXem tất cả: /list";

    // Luân phiên, bị bỏ qua nhiều lần
    public static final String TURN = "\n👤 Tới lượt: %s";
    public static final String IGNORED = "\n\n🤔 %s lần gần đây bạn chưa bấm gì ở lời nhắc này. Bạn muốn đổi giờ, dừng hẳn hay cứ giữ?";
    public static final String CHANGE_TIME = "🕐 Đổi giờ";
    public static final String STOP = "🛑 Dừng hẳn";
    public static final String KEEP = "👌 Giữ";

    // Nhiều lời nhắc trong một tin
    public static final String MERGED_TITLE = "⏰ Đến giờ %s việc:";
    public static final String MERGED_LINE = "\n• %s · %s";
    public static final String MERGED_DONE = "✔️ %s";
    public static final String MERGED_FINISHED = "\n✔️ Xong: %s";
    public static final String MERGED_LATER = "\n⏰ %s: nhắc lại lúc %s";
    /** Tên việc trên nút dài hơn thì cắt bớt. */
    public static final int BUTTON_LENGTH = 24;

    private ReminderReplyMessages() {
    }
}
