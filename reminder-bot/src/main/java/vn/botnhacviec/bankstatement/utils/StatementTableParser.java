package vn.botnhacviec.bankstatement.utils;

import vn.botnhacviec.bankstatement.constants.StatementColumn;
import vn.botnhacviec.bankstatement.constants.StatementConstants;
import vn.botnhacviec.bankstatement.dto.ColumnLayout;
import vn.botnhacviec.bankstatement.dto.StatementLine;
import vn.botnhacviec.bankstatement.dto.StatementTable;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;
import java.util.regex.Matcher;

import static vn.botnhacviec.bankstatement.constants.StatementTablePatterns.*;

/** Tìm dòng tiêu đề, nhận cột rồi đọc từng giao dịch. */
public final class StatementTableParser {

    private static final LocalDate EXCEL_EPOCH = LocalDate.of(1899, 12, 30);
    private static final int CENTURY = 2000;
    private static final int FIRST_SERIAL = 36_526;
    private static final int LAST_SERIAL = 73_050;

    private StatementTableParser() {
    }

    /** chosen là các cột người dùng tự chỉ, null nếu chưa chỉ. */
    public static StatementTable parse(List<List<String>> rows, ColumnLayout chosen) {
        List<String> titles = List.of();
        for (int i = 0; i < Math.min(rows.size(), StatementConstants.HEADER_WITHIN); i++) {
            var layout = layout(rows.get(i));
            if (layout.usable()) return new StatementTable(lines(rows.subList(i + 1, rows.size()), layout), true, rows.get(i));
            if (layout.date() >= 0 && rows.get(i).stream().filter(c -> !c.isBlank()).count() > 2) titles = rows.get(i).stream()
                    .filter(c -> !c.isBlank()).toList();
        }
        if (chosen != null) {
            var lines = lines(rows, chosen);
            return new StatementTable(lines, !lines.isEmpty(), titles);
        }
        return new StatementTable(List.of(), false, titles);
    }

    private static ColumnLayout layout(List<String> row) {
        return new ColumnLayout(find(row, StatementColumn.DATE), find(row, StatementColumn.CONTENT), find(row, StatementColumn.OUT),
                find(row, StatementColumn.IN), find(row, StatementColumn.AMOUNT));
    }

    /** Cột đầu tiên có tiêu đề hợp; tiêu đề dài như cả câu thì không phải tiêu đề. */
    private static int find(List<String> row, StatementColumn column) {
        for (int i = 0; i < row.size(); i++) {
            String title = ChatLanguage.fold(row.get(i)).replaceAll("\\s+", " ").strip();
            if (!title.isEmpty() && title.length() <= 60 && column.titled(title)) return i;
        }
        return -1;
    }

    private static List<StatementLine> lines(List<List<String>> rows, ColumnLayout layout) {
        var lines = new ArrayList<StatementLine>();
        for (var row : rows) {
            if (lines.size() >= StatementConstants.MAX_ROWS) break;
            LocalDate day = day(cell(row, layout.date()));
            if (day == null) continue;
            long out = amount(cell(row, layout.out())).orElse(0);
            long in = amount(cell(row, layout.in())).orElse(0);
            if (out == 0 && in == 0) {
                long signed = amount(cell(row, layout.amount())).orElse(0);
                if (signed < 0) out = signed;
                else in = signed;
            }
            if (out == 0 && in == 0) continue;
            String content = cell(row, layout.content()).replaceAll("\\s+", " ").strip();
            long value = Math.abs(out != 0 ? out : in);
            if (value <= StatementConstants.MAX_AMOUNT) lines.add(new StatementLine(day, value, out != 0,
                    content.length() > StatementConstants.MAX_DESCRIPTION ? content.substring(0, StatementConstants.MAX_DESCRIPTION)
                    : content));
        }
        return lines;
    }

    private static String cell(List<String> row, int column) {
        return column < 0 || column >= row.size() ? "" : row.get(column).strip();
    }

    /** 16/12/2026, 2026-12-16 hoặc số ngày của Excel. */
    public static LocalDate day(String text) {
        try {
            Matcher m = DAY_FIRST.matcher(text);
            if (m.matches()) {
                int year = Integer.parseInt(m.group(3));
                return LocalDate.of(year < 100 ? CENTURY + year : year, Integer.parseInt(m.group(2)), Integer.parseInt(m.group(1)));
            }
            m = YEAR_FIRST.matcher(text);
            if (m.matches()) return LocalDate.of(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)));
            m = SERIAL_DAY.matcher(text);
            if (!m.matches()) return null;
            int serial = Integer.parseInt(m.group(1));
            return serial < FIRST_SERIAL || serial > LAST_SERIAL ? null : EXCEL_EPOCH.plusDays(serial);
        } catch (DateTimeException e) {
            return null;
        }
    }

    /** 1,250,000 · 1.250.000 · -50000 · 50,000.00 · 1.25E6. */
    public static OptionalLong amount(String text) {
        String s = CURRENCY.matcher(text).replaceAll("");
        boolean negative = s.startsWith("-") || s.startsWith("(") && s.endsWith(")");
        s = s.replaceAll("^[-+(]+|\\)$", "");
        if (s.isEmpty()) return OptionalLong.empty();
        long value;
        if (GROUPED.matcher(s).matches()) value = Long.parseLong(s.replaceAll("[.,]\\d{1,2}$", "").replaceAll("[.,]", ""));
        else if (PLAIN.matcher(s).matches()) value = new BigDecimal(s.replace(',', '.')).setScale(0, RoundingMode.HALF_UP).longValue();
        else return OptionalLong.empty();
        return OptionalLong.of(negative ? -value : value);
    }
}
