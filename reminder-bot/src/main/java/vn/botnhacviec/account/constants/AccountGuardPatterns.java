package vn.botnhacviec.account.constants;

import java.util.regex.Pattern;

/** Mẫu câu AccountGuardService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class AccountGuardPatterns {

    // setup
    public static final Pattern SETUP_PATTERN = Pattern.compile("\\s*,\\s*");

    // valid
    public static final Pattern VALID_PATTERN_6_12 = Pattern.compile("[0-9]{6,12}");

    private AccountGuardPatterns() {
    }
}
