package vn.botnhacviec.account.constants;

import java.util.regex.Pattern;

/** Mẫu câu PersonalDataService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class PersonalDataPatterns {

    // export
    public static final Pattern EXPORT_PATTERN = Pattern.compile("[^\\p{L}0-9._ -]");

    private PersonalDataPatterns() {
    }
}
