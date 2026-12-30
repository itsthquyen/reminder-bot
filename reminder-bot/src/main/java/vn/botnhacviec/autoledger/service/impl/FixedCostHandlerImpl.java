package vn.botnhacviec.autoledger.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.autoledger.constants.AutoLedgerCodes;
import vn.botnhacviec.autoledger.constants.FixedCostConstants;
import vn.botnhacviec.autoledger.constants.FixedCostMessages;
import vn.botnhacviec.autoledger.dto.FixedCost;
import vn.botnhacviec.autoledger.dto.FixedWish;
import vn.botnhacviec.autoledger.service.FixedCostService;
import vn.botnhacviec.autoledger.utils.FixedCostReader;
import vn.botnhacviec.autoledger.utils.FixedCostView;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ItemWordPatterns;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.feature.utils.MoneyWordsReader;

import java.util.Optional;
import java.util.OptionalLong;
import java.util.function.Supplier;

import static vn.botnhacviec.autoledger.constants.FixedCostPatterns.*;
import static vn.botnhacviec.language.utils.SpendingText.money;

/** “Tiền nhà 3tr ngày 5 hằng tháng tự ghi”, xem và chỉnh các khoản đó. */
@Service
public class FixedCostHandlerImpl implements FeatureHandler {

    private final FixedCostService costs;
    private final FeatureContextService contexts;

    public FixedCostHandlerImpl(FixedCostService costs, FeatureContextService contexts) {
        this.costs = costs;
        this.contexts = contexts;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.FIXED_COST;
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        String said = message.folded();
        if (LIST.matcher(said).matches()) return Optional.of(list(message));
        var wish = FixedCostReader.read(message);
        if (wish.isPresent()) {
            if (wish.get().day() == 0) return Optional.of(askDay(message, wish.get()));
            return Optional.of(wish.get().auto() ? save(message, wish.get(), true) : ask(message, wish.get()));
        }
        if (FixedCostReader.income(message)) return Optional.of(FeatureResult.ask(FixedCostMessages.INCOME));
        var off = TURN_OFF.matcher(said);
        if (off.matches()) return turnOff(message, message.original(off, 1));
        var on = TURN_ON.matcher(said);
        if (!on.matches()) return Optional.empty();
        return costs.named(message.userId(), message.original(on, 1)).map(c -> turnOn(message, c.itemId()));
    }

    private FeatureResult ask(FeatureMessage message, FixedWish wish) {
        open(message, FixedCostConstants.ASK_STEP, wish.pack());
        return FeatureResult.of(AutoLedgerCodes.ACK).say(FixedCostView.ask(wish));
    }

    private FeatureResult askDay(FeatureMessage message, FixedWish wish) {
        open(message, FixedCostConstants.DAY_STEP, wish.pack());
        return FeatureResult.ask(FixedCostMessages.ASK_DAY.formatted(wish.title(), money(wish.amount())));
    }

    private FeatureResult save(FeatureMessage message, FixedWish wish, boolean auto) {
        return safely(() -> {
            FixedCost cost = costs.save(message.userId(), wish, auto);
            open(message, FixedCostConstants.ITEM_STEP, Long.toString(cost.itemId()));
            return FeatureResult.of(AutoLedgerCodes.FIXED_ADD).with(ResultFields.TEXT, cost.title()).with(ResultFields.AMOUNT, cost.amount())
                    .with(ResultFields.DAY, cost.day()).say(FixedCostView.made(cost, message.today()));
        });
    }

    private FeatureResult list(FeatureMessage message) {
        open(message, FixedCostConstants.LIST_STEP, "");
        return FeatureResult.of(AutoLedgerCodes.FIXED_LIST).say(FixedCostView.list(costs.list(message.userId()), message.today()));
    }

    private FeatureResult turnOn(FeatureMessage message, long itemId) {
        costs.turnAuto(message.userId(), itemId, true);
        open(message, FixedCostConstants.ITEM_STEP, Long.toString(itemId));
        return FeatureResult.of(AutoLedgerCodes.FIXED_ADD).say(FixedCostView.made(costs.find(message.userId(), itemId).orElseThrow(), message.today()));
    }

    /** Người chưa có khoản cố định nào thì câu này là của phần khác. */
    private Optional<FeatureResult> turnOff(FeatureMessage message, String title) {
        var found = costs.named(message.userId(), title);
        if (found.isEmpty()) return costs.list(message.userId()).isEmpty() ? Optional.empty()
                : Optional.of(FeatureResult.ask(FixedCostMessages.NOT_FOUND.formatted(title)));
        return Optional.of(turnOff(message, found.get()));
    }

    private FeatureResult turnOff(FeatureMessage message, FixedCost cost) {
        costs.turnAuto(message.userId(), cost.itemId(), false);
        return FeatureResult.of(AutoLedgerCodes.FIXED_OFF).say(FixedCostMessages.TURNED_OFF.formatted(cost.title()));
    }

    /** Lỗi do dữ liệu người dùng đưa, ví dụ trùng tên, thì nói lại bằng lời. */
    private static FeatureResult safely(Supplier<FeatureResult> work) {
        try {
            return work.get();
        } catch (ApiException e) {
            return FeatureResult.ask(e.getMessage());
        }
    }

    private void open(FeatureMessage message, String step, String value) {
        contexts.open(message.accountId(), kind(), step, value);
    }

    // ------------------------------------------------------------------ nói tiếp

    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        if (context.at(FixedCostConstants.ASK_STEP)) return choose(message, FixedWish.unpack(context.value()));
        if (context.at(FixedCostConstants.DAY_STEP)) {
            int day = FixedCostReader.answeredDay(message.folded());
            return day == 0 ? Optional.empty() : Optional.of(save(message, FixedWish.unpack(context.value()).on(day), true));
        }
        if (context.value().isEmpty()) return Optional.empty();
        var cost = costs.find(message.userId(), Long.parseLong(context.value()));
        if (cost.isEmpty() || context.at(FixedCostConstants.LIST_STEP)) return Optional.empty();
        String said = message.folded();
        boolean ahead = context.at(FixedCostConstants.AHEAD_STEP);
        if (cost.get().auto() && SKIP.matcher(said).matches()) return Optional.of(skip(message, cost.get()));
        if (ahead && FINE.matcher(said).matches()) return Optional.of(FeatureResult.of(AutoLedgerCodes.ACK).say(FixedCostMessages.FINE));
        boolean fromNow = FROM_NOW.matcher(said).find();
        boolean once = THIS_MONTH.matcher(said).find();
        OptionalLong amount = fromNow || once ? MoneyWordsReader.first(message.text()) : MoneyWordsReader.only(message.text());
        if (amount.isEmpty() || message.question()) return Optional.empty();
        boolean onlyNext = cost.get().auto() && !fromNow && (once || ahead || context.at(FixedCostConstants.ONCE_STEP));
        return Optional.of(onlyNext ? changeOnce(message, cost.get(), amount.getAsLong()) : changeAmount(message, cost.get(), amount.getAsLong()));
    }

    private Optional<FeatureResult> choose(FeatureMessage message, FixedWish wish) {
        String said = message.folded();
        if (WANT_AUTO.matcher(said).matches() || ItemWordPatterns.YES.matcher(said).matches()) return Optional.of(save(message, wish, true));
        if (WANT_REMIND.matcher(said).matches()) return Optional.of(save(message, wish, false));
        if (!ItemWordPatterns.NO.matcher(said).matches()) return Optional.empty();
        contexts.close(message.accountId());
        return Optional.of(FeatureResult.of(AutoLedgerCodes.ACK).say(FixedCostMessages.DROPPED));
    }

    private FeatureResult skip(FeatureMessage message, FixedCost cost) {
        String period = FixedCostView.period(cost.nextPeriod(message.today()));
        costs.skip(message.userId(), cost.itemId());
        return FeatureResult.of(AutoLedgerCodes.FIXED_SET).say(FixedCostMessages.SKIPPED.formatted(period, cost.title()));
    }

    private FeatureResult changeOnce(FeatureMessage message, FixedCost cost, long amount) {
        return safely(() -> {
            costs.changeOnce(message.userId(), cost.itemId(), amount);
            return FeatureResult.of(AutoLedgerCodes.FIXED_SET).with(ResultFields.AMOUNT, amount).say(FixedCostMessages.ONCE_SET
                    .formatted(FixedCostView.period(cost.nextPeriod(message.today())), cost.title(), money(amount), money(cost.amount())));
        });
    }

    private FeatureResult changeAmount(FeatureMessage message, FixedCost cost, long amount) {
        return safely(() -> {
            costs.changeAmount(message.userId(), cost.itemId(), amount);
            open(message, FixedCostConstants.ITEM_STEP, Long.toString(cost.itemId()));
            return FeatureResult.of(AutoLedgerCodes.FIXED_SET).with(ResultFields.AMOUNT, amount)
                    .say(FixedCostMessages.AMOUNT_SET.formatted(cost.title(), money(amount)));
        });
    }

    // ------------------------------------------------------------------ nút

    @Override
    public Optional<FeatureResult> press(FeatureMessage message, String data) {
        var pressed = PRESSED.matcher(data);
        if (!pressed.matches()) return Optional.empty();
        String action = pressed.group(1);
        if (action.equals(FixedCostConstants.LIST)) return Optional.of(list(message));
        if (action.equals(FixedCostConstants.FINE)) return Optional.of(FeatureResult.of(AutoLedgerCodes.ACK).say(FixedCostMessages.FINE));
        if (pressed.group(2).isEmpty()) return Optional.of(contexts.current(message.accountId())
                .filter(c -> c.kind() == kind() && c.at(FixedCostConstants.ASK_STEP))
                .map(c -> save(message, FixedWish.unpack(c.value()), action.equals(FixedCostConstants.AUTO)))
                .orElseGet(() -> FeatureResult.ask(FixedCostMessages.EXPIRED)));
        return Optional.of(costs.find(message.userId(), Long.parseLong(pressed.group(2))).map(c -> act(message, action, c))
                .orElseGet(() -> FeatureResult.ask(FixedCostMessages.GONE)));
    }

    private FeatureResult act(FeatureMessage message, String action, FixedCost cost) {
        String id = Long.toString(cost.itemId());
        return switch (action) {
            case FixedCostConstants.ONCE -> {
                open(message, FixedCostConstants.ONCE_STEP, id);
                yield FeatureResult.ask(FixedCostMessages.ASK_ONCE.formatted(FixedCostView.period(cost.nextPeriod(message.today())), cost.title(),
                        money(cost.amount())));
            }
            case FixedCostConstants.AMOUNT -> {
                open(message, FixedCostConstants.AMOUNT_STEP, id);
                yield FeatureResult.ask(FixedCostMessages.ASK_AMOUNT.formatted(cost.title(), money(cost.amount())));
            }
            case FixedCostConstants.SKIP -> skip(message, cost);
            case FixedCostConstants.REMIND_ONLY -> turnOff(message, cost);
            case FixedCostConstants.AUTO -> turnOn(message, cost.itemId());
            case FixedCostConstants.REMOVE -> safely(() -> {
                costs.remove(message.userId(), cost.itemId());
                return FeatureResult.of(AutoLedgerCodes.FIXED_OFF).say(FixedCostMessages.REMOVED.formatted(cost.title()));
            });
            default -> {
                open(message, FixedCostConstants.ITEM_STEP, id);
                yield FeatureResult.of(AutoLedgerCodes.FIXED_LIST).say(FixedCostView.detail(cost, message.today()));
            }
        };
    }
}
