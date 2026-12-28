package vn.botnhacviec.note.constants;

import java.util.regex.Pattern;

/** Mẫu câu AssistantService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class AssistantPatterns {

    public static final Pattern PHOTO_MARKER = Pattern.compile("\\[\\s*ANH\\s*:\\s*#?(\\d+)\\s*]", Pattern.CASE_INSENSITIVE);

    // search
    public static final Pattern WIFI_MANG = Pattern.compile(".*\\b(?:wifi|mang)\\b.*");

    // deliver
    public static final Pattern EXTRA_BLANK_LINES = Pattern.compile("\\n{3,}");

    private AssistantPatterns() {
    }
}
