package vn.botnhacviec.autoledger.utils;

import vn.botnhacviec.autoledger.constants.FixedCostConstants;
import vn.botnhacviec.autoledger.constants.FixedCostMessages;
import vn.botnhacviec.autoledger.dto.FixedCost;
import vn.botnhacviec.autoledger.dto.FixedWish;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.FeatureRouterService;
import vn.botnhacviec.ledger.constants.ExpenseCategory;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static vn.botnhacviec.language.utils.SpendingText.money;

/** Câu trả lời và nút của khoản cố định hằng tháng. */
public final class FixedCostView {

    private static final String BUTTON = FeatureRouterService.BUTTON_PREFIX + FeatureKind.FIXED_COST.key() + ":";

    private FixedCostView() {
    }

    public static String day(int day) {
        return day >= FixedCostConstants.LAST_DAY ? FixedCostMessages.LAST_DAY : FixedCostMessages.ON_DAY.formatted(day);
    }

    public static String period(LocalDate period) {
        return FixedCostMessages.PERIOD.formatted(period.getMonthValue());
    }

    public static OutgoingMessage ask(FixedWish wish) {
        return new OutgoingMessage(FixedCostMessages.ASK.formatted(wish.title(), money(wish.amount()), day(wish.day())),
                List.of(List.of(button(FixedCostMessages.AUTO_BUTTON, FixedCostConstants.AUTO, null),
                        button(FixedCostMessages.REMIND_BUTTON, FixedCostConstants.REMIND_ONLY, null))));
    }

    public static OutgoingMessage made(FixedCost cost, LocalDate today) {
        LocalDate first = cost.nextDue(today);
        String text = cost.auto() ? FixedCostMessages.MADE.formatted(cost.title(), money(cost.amount()), day(cost.day()),
                ExpenseCategory.classify(cost.title(), null).group(), first.equals(today) ? FixedCostMessages.TODAY : VnFormat.dayMonth(first))
                : FixedCostMessages.REMIND_MADE.formatted(cost.title(), money(cost.amount()), day(cost.day()), cost.title().toLowerCase());
        return new OutgoingMessage(text, List.of(List.of(button(FixedCostMessages.AMOUNT_BUTTON, FixedCostConstants.AMOUNT, cost.itemId()),
                button(FixedCostMessages.REMOVE_BUTTON, FixedCostConstants.REMOVE, cost.itemId()))));
    }

    /** Tối hôm trước. Một khoản thì có nút chỉnh ngay, nhiều khoản thì mỗi khoản một nút để mở ra. */
    public static OutgoingMessage ahead(List<FixedCost> due, LocalDate today) {
        if (due.size() == 1) {
            FixedCost cost = due.getFirst();
            return new OutgoingMessage(FixedCostMessages.AHEAD.formatted(cost.title(), money(cost.amountIn(cost.nextPeriod(today)))),
                    List.of(List.of(button(FixedCostMessages.FINE_BUTTON, FixedCostConstants.FINE, null)),
                            List.of(button(FixedCostMessages.ONCE_BUTTON, FixedCostConstants.ONCE, cost.itemId()),
                                    button(FixedCostMessages.SKIP_BUTTON, FixedCostConstants.SKIP, cost.itemId()))));
        }
        String lines = due.stream().map(c -> FixedCostMessages.AHEAD_LINE.formatted(c.title(), money(c.amountIn(c.nextPeriod(today)))))
                .collect(Collectors.joining());
        long total = due.stream().mapToLong(c -> c.amountIn(c.nextPeriod(today))).sum();
        List<List<Button>> buttons = new ArrayList<>(openers(due));
        buttons.add(List.of(button(FixedCostMessages.FINE_BUTTON, FixedCostConstants.FINE, null)));
        return new OutgoingMessage(FixedCostMessages.AHEAD_MANY.formatted(due.size(), money(total), lines), buttons);
    }

    public static OutgoingMessage list(List<FixedCost> costs, LocalDate today) {
        if (costs.isEmpty()) return OutgoingMessage.of(FixedCostMessages.LIST_NONE);
        String lines = costs.stream().map(c -> FixedCostMessages.LIST_LINE.formatted(capital(day(c.day())), c.title(), money(c.amount()),
                        c.auto() ? FixedCostMessages.IS_AUTO : FixedCostMessages.IS_REMIND,
                        c.doneIn(today.withDayOfMonth(1)) ? FixedCostMessages.IS_DONE : "")).collect(Collectors.joining());
        return new OutgoingMessage(FixedCostMessages.LIST.formatted(money(costs.stream().mapToLong(FixedCost::amount).sum())) + lines, openers(costs));
    }

    public static OutgoingMessage detail(FixedCost cost, LocalDate today) {
        LocalDate period = cost.nextPeriod(today);
        String once = cost.auto() && cost.amountIn(period) != cost.amount()
                ? FixedCostMessages.DETAIL_ONCE.formatted(period(period), money(cost.amountIn(period))) : "";
        String text = FixedCostMessages.DETAIL.formatted(cost.title(), money(cost.amount()), day(cost.day()),
                cost.auto() ? FixedCostMessages.DETAIL_AUTO : FixedCostMessages.DETAIL_REMIND, once);
        List<List<Button>> buttons = new ArrayList<>();
        long id = cost.itemId();
        if (cost.auto()) buttons.add(List.of(button(FixedCostMessages.ONCE_BUTTON, FixedCostConstants.ONCE, id),
                button(FixedCostMessages.SKIP_BUTTON, FixedCostConstants.SKIP, id)));
        Button other = cost.auto() ? button(FixedCostMessages.REMIND_BUTTON, FixedCostConstants.REMIND_ONLY, id)
                : button(FixedCostMessages.AUTO_BUTTON, FixedCostConstants.AUTO, id);
        buttons.add(List.of(button(FixedCostMessages.AMOUNT_BUTTON, FixedCostConstants.AMOUNT, id), other));
        buttons.add(List.of(button(FixedCostMessages.REMOVE_BUTTON, FixedCostConstants.REMOVE, id),
                button(FixedCostMessages.BACK_BUTTON, FixedCostConstants.LIST, null)));
        return new OutgoingMessage(text, buttons);
    }

    private static List<List<Button>> openers(List<FixedCost> costs) {
        List<List<Button>> rows = new ArrayList<>();
        for (int from = 0; from < costs.size(); from += FixedCostConstants.BUTTONS_PER_ROW)
            rows.add(costs.subList(from, Math.min(from + FixedCostConstants.BUTTONS_PER_ROW, costs.size())).stream()
                    .map(c -> button(c.title(), FixedCostConstants.OPEN, c.itemId())).toList());
        return rows;
    }

    private static String capital(String text) {
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private static Button button(String label, String action, Long itemId) {
        return new Button(label, BUTTON + action + (itemId == null ? "" : itemId));
    }
}
