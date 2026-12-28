package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu ReminderCommandService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class ReminderCommandPatterns {

    // answerSchedule
    public static final Pattern ENDING_PUNCTUATION = Pattern.compile("[?!.]+$");
    public static final Pattern XEM_LICH_HOM_NAY = Pattern.compile("^(?:xem )?(?:lich )?(hom nay|ngay mai|mai|ngay kia|mot)(?: (.+))?$");
    public static final Pattern MINH_TOI_TUI_CO = 
            Pattern.compile("\\b(?:minh|toi|tui|co|lich|viec|gi|j|nao|khong|ko|k|may gio|may h|luc|nhi|phai|lam)\\b");
    public static final Pattern LICH_MAY_GIO_CO = Pattern.compile(".*\\b(?:lich|may gio|may h|co .+ (?:khong|ko|k))\\b.*");

    // createReminder
    public static final Pattern NHO_NHAC = Pattern.compile("^(?:nho )?nhac .*");

    // delete
    public static final Pattern LIST_OF_NUMBERS = Pattern.compile("\\d{1,4}(?:[\\s,]+\\d{1,4})*");

    // edit
    public static final Pattern LIST_NUMBER = Pattern.compile("\\d{1,4}");

    // completeTask
    public static final Pattern ID_NUMBER = Pattern.compile("\\d{1,9}");

    // numbers
    public static final Pattern BETWEEN_NUMBERS = Pattern.compile("[\\s,]+");

    private ReminderCommandPatterns() {
    }
}
