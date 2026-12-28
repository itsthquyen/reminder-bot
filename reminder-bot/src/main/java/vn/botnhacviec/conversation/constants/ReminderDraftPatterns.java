package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu ReminderDraftService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class ReminderDraftPatterns {

    public static final Pattern AUTO = Pattern.compile(
            "^(?:tu dong )?(?:xep lich|sap xep lich|tim gio trong)(?: cho toi| cho minh)? (hom nay|mai|ngay mai|ngay kia)(?: (.+))?$");

    // voice
    public static final Pattern ENDING_STOPS = Pattern.compile("[.!]+$");
    public static final Pattern NHAC_DAT_LICH_HEN = Pattern.compile("^(?:nhac|dat lich|hen gio|mai|ngay mai|hom nay) .*");
    public static final Pattern HUY_XOA_DUNG_NHAC = Pattern.compile(".*\\b(?:huy|xoa|dung nhac|khong nhac|chua nhac)\\b.*");

    // auto
    public static final Pattern ENDING_PUNCTUATION = Pattern.compile("[.!?]+$");
    public static final Pattern GIO_SANG_CHIEU_TOI = Pattern.compile(".*\\b(?:\\d{1,2}(?:[hg]\\d*|:\\d{2}| gio)|sang|chieu|toi|luc|truoc|sau)\\b.*");

    private ReminderDraftPatterns() {
    }
}
