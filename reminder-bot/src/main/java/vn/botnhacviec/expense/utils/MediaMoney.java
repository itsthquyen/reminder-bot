package vn.botnhacviec.expense.utils;

import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.NaturalVietnamese;

import java.time.*;
import java.util.*;
import java.util.regex.Pattern;

import static vn.botnhacviec.expense.utils.SpendingText.*;

/** Dữ liệu nhận dạng chỉ tạo dòng nháp, không đi qua bộ xử lý lệnh. */
public final class MediaMoney {
    public record Row(String label, long amount, boolean income, LocalDate day) {}
    private static final String VALUE = "([0-9]{1,3}(?:[., ]\\d{3})+|\\d{4,12})\\s*(?:d|vnd|dong|₫)?$";
    private static final Pattern TOTAL = Pattern.compile(
            "^(tong cong|tong tien|thanh tien|can thanh toan|total|tong thanh toan|so tien(?: chuyen)?|gia tri giao dich)\\s*[:=]?\\s*" + VALUE);
    private static final Pattern PRODUCT = Pattern.compile("^(.{2,80}?)\\s+" + VALUE);

    public static List<Row> receipt(String text, LocalDate today, String direction) {
        var totals = new HashSet<Long>();
        var items = new ArrayList<Row>();
        boolean transfer = false;
        for (String raw : text.split("\\R")) {
            String line = raw.strip().replaceAll("\\s+", " ");
            String f = ChatLanguage.fold(line);
            var total = TOTAL.matcher(f);
            if (f.contains("chuyen khoan") || f.contains("chuyen tien")) transfer = true;
            if (total.matches()) {
                transfer |= total.group(1).startsWith("so tien") || total.group(1).startsWith("gia tri");
                totals.add(digits(total.group(2)));
                continue;
            }
            var item = PRODUCT.matcher(f);
            if (!item.matches() || items.size() > 20) continue;
            String label = line.substring(0,item.end(1));
            if (!label.matches(".*\\p{L}.*") || ChatLanguage.sensitive(label)
                    || item.group(1).matches(".*\\b(?:vat|thue|tong|giam|chiet khau|khach dua|tien thua|tien mat|thanh toan|ma gd|stk|tai khoan|hotline)\\b.*")) continue;
            long price = digits(item.group(2));
            if (price > 0) items.add(new Row(label,price,false,today));
        }
        if (totals.size() != 1 || totals.contains(0L)) return List.of();
        long total = totals.iterator().next();
        if (transfer && direction.isEmpty()) return List.of();
        if (!transfer && !direction.equals("thu") && !items.isEmpty() && items.size() <= 20
                && items.stream().mapToLong(Row::amount).sum() == total) return List.copyOf(items);
        return List.of(new Row(transfer ? "Chuyển khoản" : "Hóa đơn",total,direction.equals("thu"),today));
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
            if (row.size() != 1 || rows.size() == 20) return List.of();
            rows.add(row.getFirst());
        }
        return List.copyOf(rows);
    }

    private static List<Row> line(String text, LocalDateTime now) {
        if (text.contains("?") || ChatLanguage.sensitive(text)) return List.of();
        String input = NaturalVietnamese.expand(text.replaceFirst("[.!]+$","")).strip();
        String f = ChatLanguage.fold(ChatLanguage.maskProducts(input));
        if (!f.matches("^(?:(?:minh|toi|tui|em|hom nay|hom qua|sang nay|trua nay|chieu nay|toi nay|toi qua|nay|vua|moi|da) )*(?:chi|thu|an|uong|ca phe|tra|mua|do|luong|thuong|tien|dong|nop|gui xe|taxi|grab|di|cat toc|sua|kham|bia|com|pho|bun|banh) .+")
                || f.matches(".*\\b(?:sua lai|xoa|huy|nhac|doi thanh|khong|chua|neu|vay|tra no|chuyen khoan|se|mai|dinh)\\b.*")
                || NaturalVietnamese.hypothetical(input)) return List.of();
        try {
            var intent = MoneyIntent.detect(input,now.toLocalDate(),now.toLocalTime(),false);
            if (intent != MoneyIntent.EXPENSE && intent != MoneyIntent.INCOME) return List.of();
            var entry = parse(MoneyIntent.prepare(input),now.toLocalDate());
            if (entry == null || entry.day().isAfter(now.toLocalDate())) return List.of();
            return List.of(new Row(entry.label().isBlank() ? "Ghi bằng giọng nói" : entry.label(),
                    entry.amount(),intent == MoneyIntent.INCOME,entry.day()));
        } catch (IllegalArgumentException | DateTimeException | ArithmeticException ex) {
            return List.of();
        }
    }
}
