package vn.botnhacviec.expense.utils;

import vn.botnhacviec.expense.constants.ExpenseLimits;
import vn.botnhacviec.expense.constants.ExpenseWords;
import vn.botnhacviec.expense.constants.MediaMoneyMessages;
import vn.botnhacviec.expense.constants.MediaMoneyPatterns;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.NaturalVietnamese;
import vn.botnhacviec.ledger.utils.MoneyIntent;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static vn.botnhacviec.language.utils.SpendingText.*;

/** Dữ liệu nhận dạng chỉ tạo dòng nháp, không đi qua bộ xử lý lệnh. */
public final class MediaMoney {
    public record Row(String label, long amount, boolean income, LocalDate day) {}

    public static List<Row> receipt(String text, LocalDate today, String direction) {
        LocalDate day = receiptDay(text, today);
        String shop = shop(text);
        var totals = new HashSet<Long>();
        var items = new ArrayList<Row>();
        boolean transfer = false;
        for (String raw : text.split("\\R")) {
            String line = raw.strip().replaceAll("\\s+", " ");
            String f = ChatLanguage.fold(line);
            var total = MediaMoneyPatterns.TOTAL.matcher(f);
            if (f.contains(ExpenseWords.CHUYEN_KHOAN) || f.contains(ExpenseWords.CHUYEN_TIEN)) transfer = true;
            if (total.matches()) {
                transfer |= total.group(1).startsWith(ExpenseWords.SO_TIEN) || total.group(1).startsWith(ExpenseWords.GIA_TRI);
                totals.add(digits(total.group(2)));
                continue;
            }
            var item = MediaMoneyPatterns.PRODUCT.matcher(f);
            if (!item.matches() || items.size() > ExpenseLimits.MAX_BATCH) continue;
            String label = line.substring(0,item.end(1));
            if (!MediaMoneyPatterns.HAS_LETTER.matcher(label).matches() || ChatLanguage.sensitive(label)
                    || MediaMoneyPatterns.VAT_THUE_TONG_GIAM.matcher(item.group(1)).matches()) continue;
            long price = digits(item.group(2));
            if (price > 0) items.add(new Row(label,price,false,day));
        }
        if (totals.size() != 1 || totals.contains(0L)) return List.of();
        long total = totals.iterator().next();
        if (transfer && direction.isEmpty()) return List.of();
        if (!transfer && !direction.equals(ExpenseWords.THU) && !items.isEmpty() && items.size() <= ExpenseLimits.MAX_BATCH
                && items.stream().mapToLong(Row::amount).sum() == total) return List.copyOf(items);
        return List.of(new Row(transfer ? MediaMoneyMessages.CHUYEN_KHOAN : shop,total,direction.equals(ExpenseWords.THU),day));
    }

    /** Ngày in trên hóa đơn. Không có, đọc sai hoặc quá xa thì coi như hôm nay; người dùng còn xem lại trước khi lưu. */
    private static LocalDate receiptDay(String text, LocalDate today) {
        var match = MediaMoneyPatterns.PRINTED_DAY.matcher(text);
        while (match.find()) {
            int year = Integer.parseInt(match.group(3));
            try {
                var day = LocalDate.of(year < 100 ? 2000 + year : year, Integer.parseInt(match.group(2)), Integer.parseInt(match.group(1)));
                if (!day.isAfter(today) && day.isAfter(today.minusDays(ExpenseLimits.RECEIPT_DAYS))) return day;
            } catch (DateTimeException ex) {
                // số trông giống ngày nhưng không phải, xem tiếp
            }
        }
        return today;
    }

    /** Tên nơi bán thường nằm ở vài dòng đầu, không có số và không phải chữ “hóa đơn”. */
    private static String shop(String text) {
        return text.lines().map(l -> l.strip().replaceAll("\\s+", " ")).filter(l -> !l.isEmpty()).limit(ExpenseLimits.RECEIPT_HEADER_LINES)
                .filter(l -> MediaMoneyPatterns.SHOP.matcher(l).matches() && !ChatLanguage.sensitive(l)
                        && !MediaMoneyPatterns.NOT_SHOP.matcher(ChatLanguage.fold(l)).find())
                .findFirst().orElse(MediaMoneyMessages.HOA_DON);
    }

    private static long digits(String text) {
        String n = text.replaceAll("\\D","");
        return n.length() > 12 ? 0 : Long.parseLong(n);
    }

    public static List<Row> voice(String text, LocalDateTime now) {
        if (!text.contains("\n")) return line(text,now);
        // Nhiều khoản trong một câu nói: khoản nào không chắc thì bỏ cả câu, không ghi thiếu
        var rows = new ArrayList<Row>();
        for (String part : text.split("\\n")) {
            var row = line(part,now);
            if (row.size() != 1 || rows.size() == ExpenseLimits.MAX_BATCH) return List.of();
            rows.add(row.getFirst());
        }
        return List.copyOf(rows);
    }

    private static List<Row> line(String text, LocalDateTime now) {
        if (text.contains("?") || ChatLanguage.sensitive(text)) return List.of();
        String input = NaturalVietnamese.expand(MediaMoneyPatterns.ENDING_STOPS.matcher(text).replaceFirst("")).strip();
        String f = ChatLanguage.fold(ChatLanguage.maskProducts(input));
        if (!MediaMoneyPatterns.MINH_TOI_TUI_EM.matcher(f).matches()
                || MediaMoneyPatterns.SUA_LAI_XOA_HUY.matcher(f).matches()
                || NaturalVietnamese.hypothetical(input)) return List.of();
        try {
            var intent = MoneyIntent.detect(input,now.toLocalDate(),now.toLocalTime(),false);
            if (intent != MoneyIntent.EXPENSE && intent != MoneyIntent.INCOME) return List.of();
            var entry = parse(MoneyIntent.prepare(input),now.toLocalDate());
            if (entry == null || entry.day().isAfter(now.toLocalDate())) return List.of();
            return List.of(new Row(entry.label().isBlank() ? MediaMoneyMessages.GHI_BANG_GIONG_NOI : entry.label(),
                    entry.amount(),intent == MoneyIntent.INCOME,entry.day()));
        } catch (IllegalArgumentException | DateTimeException | ArithmeticException ex) {
            return List.of();
        }
    }
}
