package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu BriefingSettingService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class BriefingSettingPatterns {

    public static final Pattern RANGE = Pattern.compile("^(.+?)\\s*(?:-|–|đến|toi|tới)\\s*(.+)$");

    private BriefingSettingPatterns() {
    }
}
