package vn.botnhacviec.expense.constants;

import java.util.regex.Pattern;

/** Mẫu câu ExpenseEntryService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class ExpenseEntryPatterns {

    // correct
    public static final Pattern SUA_KHOAN_CHI_THANH = Pattern.compile("^sua khoan(?: chi)? #?(\\d{1,18}) (?:thanh )?(.+)$");

    private ExpenseEntryPatterns() {
    }
}
