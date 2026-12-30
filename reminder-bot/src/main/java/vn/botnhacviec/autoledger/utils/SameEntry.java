package vn.botnhacviec.autoledger.utils;

import vn.botnhacviec.autoledger.constants.AutoLedgerConstants;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.ledger.constants.ExpenseCategory;

import java.util.Arrays;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

import static vn.botnhacviec.autoledger.constants.AutoLedgerPatterns.*;

/** Hai khoản bằng tiền nhau có phải là một không. Chắc thì ghép, không chắc thì ghi cả hai rồi hỏi. */
public final class SameEntry {

    private SameEntry() {
    }

    /** Khoản gõ tay và tin ngân hàng trong cùng ngày. Chỉ coi là khác khi hai bên rõ ràng thuộc hai nhóm chi. */
    public static boolean typed(String typed, String bankLabel, String bankCategory) {
        if (bankCategory == null || similar(typed, bankLabel)) return true;
        String group = ExpenseCategory.classify(typed, null).group();
        return group.equals(ExpenseCategory.GROUPS.getLast()) || group.equals(bankCategory);
    }

    /** Khoản cố định và tin ngân hàng gần ngày nhau. Nội dung chỉ là “chuyển tiền” thì số tiền phải đủ lớn. */
    public static boolean fixed(String title, String bankLabel, long amount) {
        return similar(title, bankLabel) || amount >= AutoLedgerConstants.SURE_AMOUNT && GENERIC_TRANSFER.matcher(ChatLanguage.fold(bankLabel)).find();
    }

    /** Có chung một chữ đáng kể, ví dụ “Internet” và “TT INTERNET FPT 12”. */
    public static boolean similar(String one, String two) {
        Collection<String> other = words(two);
        return words(one).stream().anyMatch(other::contains);
    }

    private static Set<String> words(String label) {
        String rest = COMMON_WORDS.matcher(ChatLanguage.fold(label)).replaceAll(" ");
        return Arrays.stream(NOT_WORDS.split(rest)).filter(w -> w.length() >= AutoLedgerConstants.MIN_SHARED_WORD && !Character.isDigit(w.charAt(0)))
                .collect(Collectors.toSet());
    }
}
