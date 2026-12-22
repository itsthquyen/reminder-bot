package vn.botnhacviec.expense.utils;

import vn.botnhacviec.expense.service.ExpenseConversationService;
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

    public static Optional<ExpenseConversationService.TitleEdit> titleEdit(String input) {
        String text=TextNormalizer.nfc(input.strip()).replaceAll("[ \\t]+"," ");
        var m=TITLE.matcher(ChatLanguage.fold(text));
        if(!m.matches() || text.endsWith("?") || text.matches("(?iuU)^(?:sữa|đợi|đói) .*")) return Optional.empty();
        String type=m.group(1)==null?"":m.group(1);
        String value=text.substring(m.start(3)).replaceFirst("(?iuU)^(?:thành|thanh|sang|là|la) +","").strip();
        if(value.isEmpty() || ChatLanguage.fold(value).matches("thanh|sang|la") ||
                MONEY.matcher(ChatLanguage.fold(normalizeMoney(value))).matches()) return Optional.empty();
        return Optional.of(new ExpenseConversationService.TitleEdit(Long.parseLong(m.group(2)),value,type));
    }

    /** Lệnh sửa tiền: có chữ “khoản”, hoặc mã # kèm số tiền (để không lấn sang “/sua 2 9h” của lịch nhắc). */
    public static Optional<ExpenseConversationService.Fix> fixCommand(String raw) {
        String f = ChatLanguage.fold(TextNormalizer.nfc(raw)).replaceAll("\\s+", " ").replaceFirst("[.!?]+$", "").strip();
        var m = FIX.matcher(f);
        if (!m.matches() || m.group(1) == null && (m.group(2) == null || !MONEY.matcher(m.group(4)).matches()))
            return Optional.empty();
        return Optional.of(new ExpenseConversationService.Fix(Long.parseLong(m.group(3)), m.group(4)));
    }

    /** Có đúng cụm tiền rõ ràng, dùng để mô tả mẫu câu người dùng dạy. */
    public static boolean moneyStatement(String text) { return MoneyIntent.money(ChatLanguage.fold(normalizeMoney(text))); }

    private ExpenseCommandParser() {
    }
}
