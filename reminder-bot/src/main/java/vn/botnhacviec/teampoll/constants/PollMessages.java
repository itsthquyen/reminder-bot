package vn.botnhacviec.teampoll.constants;

public final class PollMessages {

    public static final String BOARD = "📊 %s%s%s\n\n%s";
    public static final String DEFAULT_QUESTION = "Bình chọn";
    public static final String OPTION = "\n%d. %s%s";
    public static final String VOTES = " · %d phiếu%s";
    public static final String VOTERS = " (%s)";
    public static final String HOW = "Bấm nút hoặc nhắn số để chọn. “Chốt đi” để kết thúc.";
    public static final String HOW_MANY = "Được chọn nhiều cái. " + HOW;
    public static final String CLOSES = "\nChốt lúc %s.";
    public static final String BUTTON = "%d. %s";
    public static final String VOTED = "✅ %s chọn %s.";
    public static final String ABSTAINED = "✅ %s bỏ phiếu trắng.";
    public static final String NO_OPTION = "Chỉ có %d lựa chọn thôi, bạn nhắn từ 1 tới %d.";
    public static final String ONE_ONLY = "Bình chọn này mỗi người chọn một. Muốn cho chọn nhiều thì nhắn “chọn nhiều cái được”.";
    public static final String TOO_MANY = "Tối đa %d lựa chọn.";
    public static final String KNOWN_OPTION = "“%s” có trong danh sách rồi.";
    public static final String MULTIPLE = "Được, mỗi người chọn nhiều cái được.";
    public static final String ANONYMOUS = "Được, từ giờ không hiện ai chọn gì. Ai đã thấy từ trước thì mình không giấu lại được.";
    public static final String CLOSE_AT = "⏰ Tới %s mình chốt và báo kết quả.";
    public static final String ASK_REMOVE = "Bỏ “%s” ra khỏi bình chọn? Phiếu đã chọn món này sẽ mất. Nhắn “đồng ý” để bỏ, “thôi” để giữ.";
    public static final String CANCELLED = "Đã hủy bình chọn.";
    public static final String ASK_RECREATE = "Đổi câu hỏi giữa chừng dễ làm sai ý phiếu đã chọn. Bạn nhắn “hủy bình chọn” rồi tạo lại giúp mình.";
    public static final String REMIND = "📊 Còn chờ %s chọn: %s";
    public static final String REMIND_NONE = "📊 Những người mình biết trong nhóm đã chọn hết. Ai chưa từng nhắn với bot thì mình không thấy tên.";
    public static final String MISSING = "📊 Chưa chọn: %s. Mình chỉ biết những người từng nhắn hoặc bấm nút với bot.";
    public static final String WINNER = "🏁 Chốt: %s (%d/%d phiếu).%s\nĐặt nhắc cho cả nhóm thì nhắn giờ, ví dụ “đặt lịch 19h luôn”.";
    public static final String TIE = "🏁 Hòa nhau, mỗi bên %d phiếu: %s. Cả nhóm chọn thêm hoặc một người quyết giúp.";
    public static final String NO_VOTES = "🏁 Đã đóng, chưa ai chọn gì.";
    public static final String LEADING = "📊 Đang dẫn: %s (%d phiếu).%s";
    public static final String LEADING_TIE = "📊 Đang hòa: %s, mỗi bên %d phiếu.%s";
    public static final String NOBODY_YET = "📊 Chưa ai chọn.";
    public static final String WHO = "📊 Chọn %s: %s.";
    public static final String WHO_NONE = "📊 Chưa ai chọn %s.";
    public static final String HIDDEN = "Bình chọn này ẩn tên, mình không cho biết ai chọn gì.";
    public static final String TIE_HELP = "Hòa thì mình báo là hòa chứ không tự chọn. Cả nhóm có thể nhắn “mở lại bình chọn” để thêm phiếu, hoặc một người chốt.";
    public static final String TIE_NOW = "Đúng rồi, %s đang bằng phiếu nhau. Nhắn “mở lại bình chọn” nếu muốn thêm phiếu.";
    public static final String TIE_NOT = "Không hòa đâu, %s nhiều phiếu nhất.";
    public static final String REOPENED = "Đã mở lại, phiếu cũ vẫn giữ.";
    public static final String ASK_RESTART = "Xóa hết phiếu và chọn lại từ đầu? Nhắn “đồng ý” để xóa, “thôi” để giữ.";
    public static final String RESTARTED = "Đã xóa phiếu, mọi người chọn lại nhé.";
    public static final String KEPT = "Được, mình giữ nguyên.";
    public static final String HISTORY = "📊 Lần trước “%s” chốt %s.";
    public static final String HISTORY_NONE = "📊 Nhóm chưa chốt bình chọn nào.";
    public static final String NOTICE = "⏰ Nhắc cả nhóm: %s.";
    public static final String NOTICE_SET = "⏰ Đã đặt, %s mình nhắc cả nhóm: %s.";
    public static final String SHARED_BILL = "🧾 %s chia %d người, mỗi người %s.%s Con số này chưa ghi vào sổ của ai.";
    public static final String SHARED_REST = " Dư %s, một người trả thêm.";
    public static final String SHARED_UNKNOWN = "🧾 Chia cho mấy người? Ví dụ “%s chia 4 người”.";
    public static final String VOTED_HIDDEN = "✅ Đã nhận phiếu của %s.";
    public static final String NOTHING = "không có gì, chưa ai chọn";

    private PollMessages() {
    }
}
