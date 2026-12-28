package vn.botnhacviec.personalfile.constants;

import java.util.regex.Pattern;

/** Mẫu câu PersonalFileService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class PersonalFilePatterns {

    // store
    public static final Pattern UNSAFE_NAME_CHARS = Pattern.compile("[\\p{Cntrl}\\\\/]");

    // recognize
    public static final Pattern AARCH_ARM = Pattern.compile("aarch64|arm64");

    private PersonalFilePatterns() {
    }
}
