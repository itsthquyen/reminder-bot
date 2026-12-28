package vn.botnhacviec.expense.utils;

import vn.botnhacviec.language.utils.Rewrite;
import vn.botnhacviec.expense.constants.ExpenseCommandParserMessages;
import vn.botnhacviec.expense.constants.ExpenseCommandParserPatterns;
import vn.botnhacviec.expense.dto.EntryFix;
import vn.botnhacviec.expense.dto.TitleEdit;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.ledger.constants.ExpenseCategory;
import vn.botnhacviec.ledger.constants.IncomeSource;
import vn.botnhacviec.ledger.constants.ReportScope;
import vn.botnhacviec.ledger.utils.MoneyIntent;

import java.util.Optional;

import static vn.botnhacviec.language.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.language.utils.SpendingText.*;

public final class ExpenseCommandParser {

    public static Optional<TitleEdit> titleEdit(String input) {
        String text=ExpenseCommandParserPatterns.TITLE_EDIT_PATTERN.matcher(TextNormalizer.nfc(input.strip())).replaceAll(" ");
        var m=ExpenseCommandParserPatterns.TITLE.matcher(ChatLanguage.fold(text));
        if(!m.matches() || text.endsWith("?") || ExpenseCommandParserPatterns.SUA_DOI.matcher(text).matches()) return Optional.empty();
        String type=m.group(1)==null?"":m.group(1);
        String value=ExpenseCommandParserPatterns.THANH_SANG_LA.matcher(text.substring(m.start(3))).replaceFirst("").strip();
        if(value.isEmpty() || ExpenseCommandParserPatterns.THANH_SANG_LA_2.matcher(ChatLanguage.fold(value)).matches() ||
                MONEY.matcher(ChatLanguage.fold(normalizeMoney(value))).matches()) return Optional.empty();
        return Optional.of(new TitleEdit(Long.parseLong(m.group(2)),value,type));
    }

    /** Lệnh sửa tiền: có chữ “khoản”, hoặc mã # kèm số tiền (để không lấn sang “/sua 2 9h” của lịch nhắc). */
    public static Optional<EntryFix> fixCommand(String raw) {
        String f = ExpenseCommandParserPatterns.FIX_COMMAND_PATTERN.matcher(ChatLanguage.fold(TextNormalizer.nfc(raw))
                .replaceAll("\\s+", " ")).replaceFirst("").strip();
        var m = ExpenseCommandParserPatterns.FIX.matcher(f);
        if (!m.matches() || m.group(1) == null && (m.group(2) == null || !MONEY.matcher(m.group(4)).matches()))
            return Optional.empty();
        return Optional.of(new EntryFix(Long.parseLong(m.group(3)), m.group(4)));
    }

    /** Có đúng cụm tiền rõ ràng, dùng để mô tả mẫu câu người dùng dạy. */
    public static boolean moneyStatement(String text) { return MoneyIntent.money(ChatLanguage.fold(normalizeMoney(text))); }

    public static ExpenseCategory expenseFilter(String f) {
        var meal = ExpenseCommandParserPatterns.MEAL.matcher(f);
        if (meal.find()) return ExpenseCategory.find("an " + meal.group(1));
        var item = ExpenseCategory.find(f);
        if (item != null) return item;
        return foodFilter(f).isEmpty() ? null : new ExpenseCategory(ExpenseCommandParserMessages.AN_UONG, "");
    }

    public static String period(String text) {
        var pair = ExpenseCommandParserPatterns.MONTH_PAIR.matcher(text);
        if (pair.find()) return pair.group();
        var m=ExpenseCommandParserPatterns.HOM_NAY_QUA_KIA.matcher(text);
        return m.find()?m.group():"";
    }

    public static String foodFilter(String f) {
        f = f.replace("du an", "");
        var meal = ExpenseCommandParserPatterns.MEAL.matcher(f);
        if (meal.find()) return "an " + meal.group(1);
        if (ExpenseCommandParserPatterns.FOOD_QUERY.matcher(f).find() && ExpenseCommandParserPatterns.COST_QUERY.matcher(f).find()
                && !ExpenseCommandParserPatterns.CALO_KCAL_GAM_KILOGRAM.matcher(f).matches()) return "an uong";
        return "";
    }

    public static ReportScope reportScope(String f) {
        if (ExpenseCommandParserPatterns.NET.matcher(f).find()) return ReportScope.BOTH;
        return ExpenseCommandParserPatterns.RECEIPTS.matcher(f).find() || IncomeSource.query(f) ? ReportScope.INCOME : ReportScope.EXPENSE;
    }

    public static String reportLanguage(String f) {
        if (MoneyIntent.money(f)) return f;
        return Rewrite.apply(f,
                Rewrite.every(ExpenseCommandParserPatterns.THG_0_1, "thang $1"),
                Rewrite.every(ExpenseCommandParserPatterns.THANG_ROI_VUA, "thang truoc"),
                Rewrite.every(ExpenseCommandParserPatterns.TU_DAU_THANG_NAY, "thang nay"),
                Rewrite.every(ExpenseCommandParserPatterns.NAY_BUA_CHAY_KIEM, "hom nay "),
                Rewrite.every(ExpenseCommandParserPatterns.QUA_BUA_CHAY_KIEM, "hom qua "),
                Rewrite.every(ExpenseCommandParserPatterns.BNH_BNHIU_BAO_NHIU, "bao nhieu"));
    }

    public static String reportFilter(ReportScope scope, String f) {
        if (scope == ReportScope.INCOME) {
            var source = IncomeSource.find(f);
            return source == null ? "" : ChatLanguage.fold(source.title);
        }
        var item = scope == ReportScope.EXPENSE ? expenseFilter(f) : null;
        return item == null ? "" : ChatLanguage.fold(item.name());
    }

    private ExpenseCommandParser() {
    }
}
