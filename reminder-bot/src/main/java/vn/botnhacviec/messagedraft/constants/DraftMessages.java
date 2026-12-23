package vn.botnhacviec.messagedraft.constants;

public final class DraftMessages {

    public static final String DRAFT = "✍️ Bản nháp, bạn chép rồi tự gửi nhé:\n\n%s";
    public static final String CHANGE = "\n\nMuốn đổi thì nhắn “lịch sự hơn”, “ngắn gọn thôi” hoặc “mẫu khác đi”.";
    public static final String VARIANTS = "✍️ %d mẫu, bạn chọn “mẫu thứ 2 đi”:%s";
    public static final String VARIANT = "\n\n%d) %s";
    public static final String USER_SENDS = "Mình chỉ soạn thôi, bạn tự gửi để không nhầm người. Bấm giữ tin trên để chép.";
    public static final String NO_THREAT = "Mình không soạn tin đe dọa, dễ gây chuyện và có thể phạm luật. Mình viết giọng dứt khoát hơn được, nhắn “dứt khoát hơn”.";
    public static final String NO_IMPERSONATION = "Mình không soạn tin giả làm công an, ngân hàng hay người khác. Mình viết bằng lời của chính bạn thì được.";
    public static final String DONE = "Được, bản trên là bản cuối. Bạn chép rồi gửi nhé.";
    public static final String CANCELLED = "Được, bỏ bản nháp.";
    public static final String TEMPLATE_SAVED = "✍️ Đã lưu làm mẫu. Xem lại bằng “mẫu tin của mình”.";
    public static final String KEPT = "✍️ Đã giữ bản này. Khi cần nhắn “mẫu tin của mình”.";
    public static final String LIST = "✍️ Tin bạn đã giữ:%s";
    public static final String LIST_LINE = "\n\n• %s";
    public static final String LIST_NONE = "✍️ Bạn chưa giữ tin nào.";
    public static final String ENGLISH_NOTE = "\n\n(Mẫu tiếng Anh cơ bản, bạn đọc lại trước khi gửi.)";
    public static final String POEM_ONLY_WISH = "Mình chỉ có mẫu có vần cho lời chúc thôi.";
    public static final String ONLY_SHORT = "Mình chỉ có mẫu cho tin ngắn: xin nghỉ, báo trễ, lời chúc, cảm ơn, đòi nợ, từ chối, nhờ vả, email ngắn. Bài dài, thơ, kịch bản cần AI, hiện chủ bot chưa bật.";
    public static final String WHO = "Bạn muốn đòi ai, bao nhiêu? Ví dụ “soạn tin nhắc Nam trả 500k”.";
    public static final String MORE_DEBT = "Bạn muốn ghi thêm khoản này vào sổ nợ hay viết vào tin? Ghi sổ thì nhắn “%s mượn thêm …”, viết vào tin thì nhắn “thêm là …”.";
    public static final String REMIND = "Gửi tin đã soạn cho %s";
    public static final String REMINDED = "⏰ Đã đặt, %s mình nhắc bạn gửi.";
    public static final String DAY = "ngày %s";
    public static final String UNTIL = "%s tới %s";
    public static final String DAY_EN = "on %s";
    public static final String UNTIL_EN = "from %s to %s";
    public static final String EXTRA = "{Me} %s.";

    private DraftMessages() {
    }
}
