package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu ItemDeletionService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class ItemDeletionPatterns {

    // askNote
    public static final Pattern ASK_NOTE_PATTERN = Pattern.compile("#?\\d{1,12}");

    private ItemDeletionPatterns() {
    }
}
