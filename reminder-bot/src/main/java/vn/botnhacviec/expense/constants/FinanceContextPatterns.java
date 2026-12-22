package vn.botnhacviec.expense.constants;

import java.util.regex.Pattern;

/** Mẫu câu FinanceContextService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class FinanceContextPatterns {

    // record
    public static final Pattern DA_GHI_TRA_CAP = Pattern.compile("(?s)^(?:💸 |💰 )?Đã (?:ghi|trả|cập nhật|sửa).*");

    private FinanceContextPatterns() {
    }
}
