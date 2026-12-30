package vn.botnhacviec.autoledger.utils;

import vn.botnhacviec.autoledger.constants.AutoLedgerConstants;
import vn.botnhacviec.autoledger.constants.AutoLedgerMessages;
import vn.botnhacviec.autoledger.dto.AutoRow;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.FeatureRouterService;
import vn.botnhacviec.ledger.constants.ExpenseCategory;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static vn.botnhacviec.language.utils.SpendingText.money;

/** Cách trình bày bảng buổi tối và từng khoản trong bảng. */
public final class EveningView {

    private static final String BUTTON = FeatureRouterService.BUTTON_PREFIX + FeatureKind.AUTO_LEDGER.key() + ":";

    private EveningView() {
    }

    /** Chỉ các khoản bot ghi mới có số thứ tự; khoản người dùng tự gõ thì chỉ đếm. */
    public static List<AutoRow> numbered(List<AutoRow> rows) {
        return rows.stream().filter(AutoRow::byBot).toList();
    }

    public static OutgoingMessage table(List<AutoRow> all, LocalDate day, LocalDate today, String extra) {
        var rows = numbered(all);
        String sums = sum(rows, false, AutoLedgerMessages.SPENT) + sum(rows, true, AutoLedgerMessages.RECEIVED);
        var text = new StringBuilder(day.equals(today) ? AutoLedgerMessages.TITLE.formatted(rows.size(), sums)
                : AutoLedgerMessages.TITLE_DAY.formatted(date(day), rows.size(), sums));
        int listed = Math.min(rows.size(), AutoLedgerConstants.MAX_LISTED);
        for (int i = 0; i < listed; i++) text.append(line(i + 1, rows.get(i), day));
        if (rows.size() > listed) text.append(AutoLedgerMessages.MORE.formatted(rows.size() - listed));
        long matched = all.stream().filter(r -> !r.byBot() && r.onBank()).count();
        if (matched > 0) text.append(AutoLedgerMessages.MATCHED.formatted(matched));
        text.append(extra).append(AutoLedgerMessages.HINT);
        List<List<Button>> buttons = new ArrayList<>();
        for (int from = 0; from < listed; from += AutoLedgerConstants.NUMBERS_PER_ROW) {
            List<Button> row = new ArrayList<>();
            for (int i = from; i < Math.min(from + AutoLedgerConstants.NUMBERS_PER_ROW, listed); i++)
                row.add(button(Integer.toString(i + 1), AutoLedgerConstants.OPEN, rows.get(i).entryId()));
            buttons.add(row);
        }
        buttons.add(List.of(button(AutoLedgerMessages.FINE_BUTTON, AutoLedgerConstants.FINE, day.toEpochDay())));
        return new OutgoingMessage(text.toString(), buttons);
    }

    private static String sum(List<AutoRow> rows, boolean income, String words) {
        long total = rows.stream().filter(r -> r.income() == income).mapToLong(AutoRow::amount).sum();
        return total == 0 ? "" : words.formatted(money(total));
    }

    private static String line(int no, AutoRow row, LocalDate day) {
        String more = (row.itemId() == null ? "" : AutoLedgerMessages.OF_FIXED)
                + (row.day().equals(day) ? "" : AutoLedgerMessages.OF_DAY.formatted(date(row.day())));
        return AutoLedgerMessages.LINE.formatted(no, name(row), sign(row), money(row.amount()), group(row) + more)
                + (row.twin() == null ? "" : AutoLedgerMessages.TWIN.formatted(row.twin().label(), date(row.twin().day())));
    }

    /** Một khoản được mở ra để sửa. back là ngày của bảng để quay lại. */
    public static OutgoingMessage detail(AutoRow row, LocalDate back) {
        String text = AutoLedgerMessages.DETAIL.formatted(name(row), sign(row), money(row.amount()), group(row), date(row.day()),
                row.bank() == null ? "" : AutoLedgerMessages.DETAIL_BANK.formatted(row.bank()));
        List<List<Button>> buttons = new ArrayList<>();
        long id = row.entryId();
        if (row.twin() != null) buttons.add(List.of(button(AutoLedgerMessages.MERGE_BUTTON, AutoLedgerConstants.MERGE, id),
                button(AutoLedgerMessages.KEEP_BUTTON, AutoLedgerConstants.KEEP_BOTH, id)));
        var drop = button(AutoLedgerMessages.DROP_BUTTON, AutoLedgerConstants.DROP, id);
        buttons.add(row.income() ? List.of(drop) : List.of(button(AutoLedgerMessages.CHANGE_BUTTON, AutoLedgerConstants.CATEGORIES, id), drop));
        if (row.itemId() == null) buttons.add(List.of(button(AutoLedgerMessages.MOVED_BUTTON, AutoLedgerConstants.MOVED, id)));
        buttons.add(List.of(button(AutoLedgerMessages.BACK_BUTTON, AutoLedgerConstants.BACK, back.toEpochDay())));
        return new OutgoingMessage(row.twin() == null ? text : text + AutoLedgerMessages.TWIN.formatted(row.twin().label(), date(row.twin().day())), buttons);
    }

    public static OutgoingMessage categories(AutoRow row) {
        List<List<Button>> buttons = new ArrayList<>();
        var groups = ExpenseCategory.GROUPS;
        for (int from = 0; from < groups.size(); from += AutoLedgerConstants.CATEGORIES_PER_ROW) {
            List<Button> line = new ArrayList<>();
            for (int i = from; i < Math.min(from + AutoLedgerConstants.CATEGORIES_PER_ROW, groups.size()); i++)
                line.add(new Button(groups.get(i), BUTTON + AutoLedgerConstants.SET + row.entryId() + ":" + i));
            buttons.add(line);
        }
        buttons.add(List.of(button(AutoLedgerMessages.BACK_BUTTON, AutoLedgerConstants.OPEN, row.entryId())));
        return new OutgoingMessage(AutoLedgerMessages.PICK.formatted(name(row), money(row.amount())), buttons);
    }

    /** Bảng đã được xem: bỏ nút, giữ nội dung. */
    public static OutgoingMessage seen(OutgoingMessage table) {
        return OutgoingMessage.of(table.text().replace(AutoLedgerMessages.HINT, "") + AutoLedgerMessages.FINE_DONE);
    }

    public static OutgoingMessage under(String said, OutgoingMessage table) {
        return new OutgoingMessage(said + "\n\n" + table.text(), table.buttons());
    }

    public static String name(AutoRow row) {
        return row.label().length() <= AutoLedgerConstants.MAX_LABEL ? row.label() : row.label().substring(0, AutoLedgerConstants.MAX_LABEL).strip() + "…";
    }

    private static String group(AutoRow row) {
        return row.income() ? AutoLedgerMessages.INCOME : row.group();
    }

    private static String sign(AutoRow row) {
        return row.income() ? AutoLedgerMessages.PLUS : "";
    }

    public static String date(LocalDate day) {
        return VnFormat.dayMonth(day);
    }

    private static Button button(String label, String action, long value) {
        return new Button(label, BUTTON + action + value);
    }
}
