package vn.botnhacviec.expense.utils;

import vn.botnhacviec.expense.constants.ExpenseCategory;
import vn.botnhacviec.expense.constants.IncomeSource;
import vn.botnhacviec.expense.constants.ReportScope;
import vn.botnhacviec.expense.dto.EntryFix;
import vn.botnhacviec.expense.dto.TitleEdit;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;

import java.util.Optional;
import java.util.regex.Pattern;

import static vn.botnhacviec.expense.utils.SpendingText.*;

public final class ExpenseCommandParser {

    public static final Pattern FIX = Pattern.compile(
            "^(?:/sua(?:@\\w+)?|/edit(?:@\\w+)?|sua(?: lai)?|chinh(?: sua)?(?: lai)?|doi(?: lai)?|cap nhat(?: lai)?)"
            + "( khoan(?: chi| thu)?)? (#)?(\\d{1,18}) (?:(?:thanh|sang|la) )?(.+)$");

    public static final Pattern TITLE = Pattern.compile(
            "^(?:sua(?: lai)?|chinh sua|doi(?: ten)?|cap nhat) (?:tieu de )?"
            + "(?:(khoan(?: chi| thu)?|giao dich|ghi chu|anh) )?#(\\d{1,18})(?: *: *| +)(.+)$");

    public static Optional<TitleEdit> titleEdit(String input) {
        String text=TextNormalizer.nfc(input.strip()).replaceAll("[ \\t]+"," ");
        var m=TITLE.matcher(ChatLanguage.fold(text));
        if(!m.matches() || text.endsWith("?") || text.matches("(?iuU)^(?:sữa|đợi|đói) .*")) return Optional.empty();
        String type=m.group(1)==null?"":m.group(1);
        String value=text.substring(m.start(3)).replaceFirst("(?iuU)^(?:thành|thanh|sang|là|la) +","").strip();
        if(value.isEmpty() || ChatLanguage.fold(value).matches("thanh|sang|la") ||
                MONEY.matcher(ChatLanguage.fold(normalizeMoney(value))).matches()) return Optional.empty();
        return Optional.of(new TitleEdit(Long.parseLong(m.group(2)),value,type));
    }

    /** Lệnh sửa tiền: có chữ “khoản”, hoặc mã # kèm số tiền (để không lấn sang “/sua 2 9h” của lịch nhắc). */
    public static Optional<EntryFix> fixCommand(String raw) {
        String f = ChatLanguage.fold(TextNormalizer.nfc(raw)).replaceAll("\\s+", " ").replaceFirst("[.!?]+$", "").strip();
        var m = FIX.matcher(f);
        if (!m.matches() || m.group(1) == null && (m.group(2) == null || !MONEY.matcher(m.group(4)).matches()))
            return Optional.empty();
        return Optional.of(new EntryFix(Long.parseLong(m.group(3)), m.group(4)));
    }

    /** Có đúng cụm tiền rõ ràng, dùng để mô tả mẫu câu người dùng dạy. */
    public static boolean moneyStatement(String text) { return MoneyIntent.money(ChatLanguage.fold(normalizeMoney(text))); }

    public static final Pattern MEAL = Pattern.compile("\\b(?:an|bua|com) (sang|trua|toi)\\b");

    public static final Pattern FOOD_QUERY = Pattern.compile("\\b(?:an uong|tien an|do an|tien com|an|uong|bua an|com)\\b");

    public static final Pattern COST_QUERY = Pattern.compile("\\b(?:bao nhieu|bao nhiu|bn|bnh|may tien|het may|tong chi|tong tien|chi tiet|thong ke|het nhiu)\\b");

    public static ExpenseCategory expenseFilter(String f) {
        var meal = MEAL.matcher(f);
        if (meal.find()) return ExpenseCategory.find("an " + meal.group(1));
        var item = ExpenseCategory.find(f);
        if (item != null) return item;
        return foodFilter(f).isEmpty() ? null : new ExpenseCategory("Ăn uống", "");
    }

    public static String period(String text) {
        var pair = MONTH_PAIR.matcher(text);
        if (pair.find()) return pair.group();
        var m=Pattern.compile("\\b(?:hom (?:nay|qua|kia)|(?:tuan|thang) (?:nay|truoc)|thang \\d{1,2}(?:/\\d{4})?)\\b").matcher(text);
        return m.find()?m.group():"";
    }

    public static String foodFilter(String f) {
        f = f.replace("du an", "");
        var meal = MEAL.matcher(f);
        if (meal.find()) return "an " + meal.group(1);
        if (FOOD_QUERY.matcher(f).find() && COST_QUERY.matcher(f).find()
                && !f.matches(".*\\b(?:calo|kcal|gam|kilogram|kg|may bua|bao nhieu bua|bao nhieu lan)\\b.*")) return "an uong";
        return "";
    }

    public static final Pattern MONTH_PAIR = Pattern.compile("\\bthang (\\d{1,2})(?:\\s*[-–,]\\s*| (?:va |den |toi )?)(?:thang )?(\\d{1,2})(?:/(\\d{4}))?\\b(?!/)");

    public static final Pattern NET =Pattern.compile("\\b(?:thu chi|chi thu|so du|con lai|con bao nhieu tien|du bao nhieu|tiet kiem duoc|chenh lech|dong tien)\\b");

    public static final Pattern RECEIPTS = Pattern.compile("\\b(?:thu nhap|tong thu|khoan thu|tien vao|thu ve|thu duoc|kiem duoc|nhan (?:duoc )?(?:bao nhieu|bn|may tien)|thu bao nhieu|luong (?:bao nhieu|bn))\\b");

    public static ReportScope reportScope(String f) {
        if (NET.matcher(f).find()) return ReportScope.BOTH;
        return RECEIPTS.matcher(f).find() || IncomeSource.query(f) ? ReportScope.INCOME : ReportScope.EXPENSE;
    }

    public static String reportLanguage(String f) {
        if (MoneyIntent.money(f)) return f;
        return f.replaceAll("\\b(?:thg ?|t)(0?[1-9]|1[0-2])\\b", "thang $1")
                .replaceAll("\\b(?:thang roi|thang vua roi)\\b", "thang truoc")
                .replaceAll("\\b(?:tu )?dau thang(?: nay)?(?: (?:den|toi) (?:gio|nay))?\\b", "thang nay")
                .replaceAll("^(?:nay|bua nay) (?=chay |kiem |thu |luong )", "hom nay ")
                .replaceAll("^(?:qua|bua qua) (?=chay |kiem |thu |luong )", "hom qua ")
                .replaceAll("\\b(?:bnh|bnhiu|bao nhiu|duoc nhieu|dc nhieu|may dong)\\b", "bao nhieu");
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
