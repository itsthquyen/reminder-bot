package vn.botnhacviec.channel.telegram.constants;

import java.util.regex.Pattern;

/** Màu nút của Telegram. Chỉ tô nút quyết định, tô hết thì không còn nút nào nổi. */
public final class TelegramFormatConstants {

    public static final String SUCCESS = "success";
    public static final String DANGER = "danger";
    /** Nút ghi dữ liệu. */
    public static final Pattern SAVE = Pattern.compile("^(?:✅ ?|💾 ?)?(?:Lưu|Đồng ý|Xong)\\b", Pattern.UNICODE_CHARACTER_CLASS);
    /** Nút xóa hẳn, sau khi bot đã hỏi lại. */
    public static final Pattern DESTROY = Pattern.compile("Xác nhận xóa");
    /** Telegram cắt thông báo ngắn ở 200 ký tự. */
    public static final int MAX_TOAST = 190;

    private TelegramFormatConstants() {
    }
}
