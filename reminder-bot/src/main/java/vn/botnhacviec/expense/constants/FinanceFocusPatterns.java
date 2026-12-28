package vn.botnhacviec.expense.constants;

import java.util.regex.Pattern;

/** Mẫu câu FinanceFocusService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class FinanceFocusPatterns {

    // lastDebtWasPayment
    public static final Pattern PAY_CORRECT_UNDO = Pattern.compile("PAY|CORRECT|UNDO");

    // debtForReminder
    public static final Pattern ENDING_STOPS = Pattern.compile("[.!]+$");

    private FinanceFocusPatterns() {
    }
}
