package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu ItemDeletionService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class ItemDeletionPatterns {

    // askNote
    public static final Pattern NUMBERED_ID = Pattern.compile("#?\\d{1,12}");

    private ItemDeletionPatterns() {
    }
}
