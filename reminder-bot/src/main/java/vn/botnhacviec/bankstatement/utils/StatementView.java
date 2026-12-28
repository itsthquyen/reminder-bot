package vn.botnhacviec.bankstatement.utils;

import vn.botnhacviec.bankstatement.constants.StatementConstants;
import vn.botnhacviec.bankstatement.constants.StatementMessages;
import vn.botnhacviec.bankstatement.constants.StatementRowKind;
import vn.botnhacviec.bankstatement.constants.StatementRowState;
import vn.botnhacviec.bankstatement.domain.StatementImport;
import vn.botnhacviec.bankstatement.domain.StatementRow;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static vn.botnhacviec.language.utils.SpendingText.money;

public final class StatementView {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter FULL_DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private StatementView() {
    }

    public static String day(LocalDate day) {
        return FULL_DAY.format(day);
    }

    private static long count(List<StatementRow> rows, Predicate<StatementRow> when) {
        return rows.stream().filter(when).count();
    }

    private static long total(List<StatementRow> rows, Predicate<StatementRow> when) {
        return rows.stream().filter(when).mapToLong(StatementRow::getAmount).sum();
    }

    public static boolean unknown(StatementRow row) {
        return row.ready() && row.isOutgoing() && row.getKind() == StatementRowKind.NORMAL && row.getCategory() == null;
    }

    public static String preview(StatementImport draft, List<StatementRow> rows) {
        String notes = note(StatementMessages.PREVIEW_DUPLICATE, count(rows, r -> r.getState() == StatementRowState.DUPLICATE))
                + note(StatementMessages.PREVIEW_OWN, count(rows, r -> r.getState() == StatementRowState.EXCLUDED
                        && r.getKind() == StatementRowKind.OWN_TRANSFER))
                + note(StatementMessages.PREVIEW_EXCLUDED,
                        count(rows, r -> r.getState() == StatementRowState.EXCLUDED && r.getKind() != StatementRowKind.OWN_TRANSFER))
                + note(StatementMessages.PREVIEW_UNKNOWN, count(rows, StatementView::unknown));
        Predicate<StatementRow> out = StatementRow::isOutgoing;
        return StatementMessages.PREVIEW.formatted(day(draft.getFirstDay()), day(draft.getLastDay()), rows.size(), money(total(rows, out)),
                count(rows, out), money(total(rows, out.negate())), count(rows, out.negate()),
                notes, rows(rows.stream().filter(StatementRow::ready).toList()), StatementMessages.NEXT);
    }

    private static String note(String text, long count) {
        return count == 0 ? "" : text.formatted(count);
    }

    public static String rows(List<StatementRow> rows) {
        String shown = rows.stream().limit(StatementConstants.PREVIEW_ROWS)
                .map(r -> StatementMessages.ROW.formatted(r.getRowNo(), DAY.format(r.getDay()), r.isOutgoing() ? StatementMessages.OUT
                : StatementMessages.IN, money(r.getAmount()), r.getMerchant(), what(r))).collect(Collectors.joining());
        return rows.size() <= StatementConstants.PREVIEW_ROWS ? shown
                : shown + StatementMessages.ROW_MORE.formatted(rows.size() - StatementConstants.PREVIEW_ROWS);
    }

    private static String what(StatementRow row) {
        return switch (row.getKind()) {
            case OWN_TRANSFER -> StatementMessages.OWN;
            case REFUND -> StatementMessages.REFUND;
            case DEBT_PAYMENT -> StatementMessages.DEBT;
            case NORMAL -> row.getCategory() != null ? row.getCategory() : row.isOutgoing() ? StatementMessages.UNKNOWN_CATEGORY : "";
        };
    }
}
