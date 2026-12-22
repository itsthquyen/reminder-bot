package vn.botnhacviec.debt.constants;

import java.util.regex.Pattern;

/** Mẫu câu DebtLedgerService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class DebtLedgerPatterns {

    // create
    public static final Pattern CREATE_PATTERN = Pattern.compile("[\\p{L}]+(?:[ '-][\\p{L}]+)*");

    private DebtLedgerPatterns() {
    }
}
