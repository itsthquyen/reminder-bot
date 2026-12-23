package vn.botnhacviec.shopping.utils;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.FeatureRouterService;
import vn.botnhacviec.shopping.constants.ShoppingMessages;
import vn.botnhacviec.shopping.dto.ShoppingItem;
import vn.botnhacviec.shopping.dto.ShoppingList;

import java.util.ArrayList;
import java.util.List;
import java.util.function.LongFunction;

/** Viết danh sách đi chợ ra tin nhắn, mỗi món chưa mua một nút để gạch. */
public final class ShoppingView {

    public static final String TOGGLE = "t";
    public static final String ALL = "a";
    private static final String BUTTON = FeatureRouterService.BUTTON_PREFIX + FeatureKind.SHOPPING.key() + ":";
    private static final int MAX_BUTTONS = 20;
    private static final int BUTTONS_PER_ROW = 2;
    private static final int MAX_LABEL = 28;

    private ShoppingView() {
    }

    public static String text(ShoppingList list, LongFunction<String> nameOf) {
        int open = list.openItems().size();
        int total = list.items().size();
        if (total == 0) return ShoppingMessages.EMPTY;
        var out = new StringBuilder(open == 0 ? ShoppingMessages.ALL_DONE_HEADER.formatted(list.title(), total)
                : ShoppingMessages.HEADER.formatted(list.title(), open, total));
        for (var item : list.items()) out.append(line(item, nameOf));
        return out.toString();
    }

    private static String line(ShoppingItem item, LongFunction<String> nameOf) {
        var out = new StringBuilder((item.open() ? ShoppingMessages.OPEN_LINE : ShoppingMessages.DONE_LINE).formatted(item.title()));
        if (item.quantity() != null) out.append(ShoppingMessages.QUANTITY.formatted(item.quantity()));
        if (item.note() != null) out.append(ShoppingMessages.NOTE.formatted(item.note()));
        if (nameOf == null) return out.toString();
        if (!item.open()) out.append(ShoppingMessages.CHECKED_BY.formatted(nameOf.apply(item.checkedBy())));
        else if (item.assignedTo() != null) out.append(ShoppingMessages.ASSIGNED.formatted(nameOf.apply(item.assignedTo())));
        return out.toString();
    }

    public static OutgoingMessage message(ShoppingList list, String before) {
        String text = text(list, null);
        return new OutgoingMessage(before == null ? text : ShoppingMessages.CHANGED.formatted(before, text), buttons(list));
    }

    private static List<List<Button>> buttons(ShoppingList list) {
        var rows = new ArrayList<List<Button>>();
        var row = new ArrayList<Button>();
        for (var item : list.openItems().stream().limit(MAX_BUTTONS).toList()) {
            String title = item.title().length() > MAX_LABEL ? item.title().substring(0, MAX_LABEL) : item.title();
            row.add(new Button(ShoppingMessages.OPEN_BUTTON.formatted(title), BUTTON + TOGGLE + item.id()));
            if (row.size() == BUTTONS_PER_ROW) {
                rows.add(List.copyOf(row));
                row.clear();
            }
        }
        if (!row.isEmpty()) rows.add(List.copyOf(row));
        if (list.openItems().size() > 1) rows.add(List.of(new Button(ShoppingMessages.DONE_ALL_BUTTON, BUTTON + ALL + list.id())));
        return rows;
    }
}
