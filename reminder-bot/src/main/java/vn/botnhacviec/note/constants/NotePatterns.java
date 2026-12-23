package vn.botnhacviec.note.constants;

import java.util.regex.Pattern;

/** Mẫu câu NoteService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class NotePatterns {

    // lookup
    public static final Pattern ANH_HINH_PHOTO = Pattern.compile("(?isuU).*\\b(?:ảnh|hình|photo)\\b.*");
    public static final Pattern ANH_HINH_PHOTO_2 = Pattern.compile("^(?:anh|hinh|photo)\\b.*");
    public static final Pattern GUI_XEM_TIM_MO = Pattern.compile("(?iuU)^(?:gửi|xem|tìm|mở)(?: lại)? (?:ảnh|hình|photo)\\b.*");
    public static final Pattern HINH_ANH_PHOTO = Pattern.compile("(?iuU)^(?:hình ảnh|hinh anh|ảnh|anh|hình|hinh|photo)\\s*");
    public static final Pattern TIM_XEM_LIET_KE = Pattern.compile("^(?:tim|xem|liet ke|gui).*");
    public static final Pattern SO = Pattern.compile("(?:#|so )\\d{1,18}");
    public static final Pattern SO_2 = Pattern.compile("^(?:#|so )");

    private NotePatterns() {
    }
}
