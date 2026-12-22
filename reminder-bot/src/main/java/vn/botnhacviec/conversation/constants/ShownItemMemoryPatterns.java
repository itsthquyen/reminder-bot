package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu ShownItemMemoryService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class ShownItemMemoryPatterns {

    // noteReference
    public static final Pattern NOTE_REFERENCE_PATTERN = Pattern.compile("[.!?]+$");
    public static final Pattern DOC_XEM_MO_GUI = 
            Pattern.compile("^(?:(?:doc|xem|mo|gui)(?: lai)? )?(?:ghi chu|note|cai|muc) (?:thu |so )?(dau tien|dau|cuoi|cuoi cung|nhat|hai|ba|tu|bon|nam|sau|bay|tam|chin|muoi|[1-9]\\d?)$");

    private ShownItemMemoryPatterns() {
    }
}
