package vn.botnhacviec.wallet.constants;

import java.util.regex.Pattern;

/** Mẫu câu WalletService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class WalletPatterns {

    public static final Pattern SUFFIX=Pattern.compile(" (?:tu|bang|vao|qua|trong) vi (.+)$");

    // cleanName
    public static final Pattern CLEAN_NAME_PATTERN_0_39 = Pattern.compile("[\\p{L}][\\p{L}\\d _-]{0,39}");

    private WalletPatterns() {
    }
}
