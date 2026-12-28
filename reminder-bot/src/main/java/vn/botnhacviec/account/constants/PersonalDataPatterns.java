package vn.botnhacviec.account.constants;

import java.util.regex.Pattern;

/** Mẫu câu PersonalDataService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class PersonalDataPatterns {

    // export
    public static final Pattern UNSAFE_FILE_NAME = Pattern.compile("[^\\p{L}0-9._ -]");

    /** Một tên đứng riêng thành chữ, đúng cả hoa thường (tên “An” không trùng “an toàn”), để bỏ tên người đã xóa tài khoản. */
    public static Pattern name(String name) {
        return Pattern.compile("(?<![\\p{L}\\d])" + Pattern.quote(name) + "(?![\\p{L}\\d])");
    }

    private PersonalDataPatterns() {
    }
}
