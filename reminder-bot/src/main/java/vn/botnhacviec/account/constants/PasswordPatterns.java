package vn.botnhacviec.account.constants;

import java.util.regex.Pattern;

/** Mẫu câu PasswordService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class PasswordPatterns {

    // name
    public static final Pattern NAME_PATTERN_2_39 = Pattern.compile("[a-z0-9][a-z0-9._-]{2,39}");

    private PasswordPatterns() {
    }
}
