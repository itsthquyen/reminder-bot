package vn.botnhacviec.autoledger.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.autoledger.constants.AutoLedgerConstants;
import vn.botnhacviec.autoledger.constants.AutoSource;
import vn.botnhacviec.autoledger.constants.FixedCostConstants;
import vn.botnhacviec.autoledger.dto.FixedCost;
import vn.botnhacviec.autoledger.dto.FixedWish;
import vn.botnhacviec.autoledger.dto.LedgerMatch;
import vn.botnhacviec.autoledger.repository.AutoEntryRepository;
import vn.botnhacviec.autoledger.repository.FixedCostRepository;
import vn.botnhacviec.autoledger.service.FixedCostService;
import vn.botnhacviec.autoledger.utils.FixedCostReader;
import vn.botnhacviec.autoledger.utils.FixedCostView;
import vn.botnhacviec.autoledger.utils.SameEntry;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.ledger.service.FinancePolicyService;
import vn.botnhacviec.personalitem.constants.PersonalItemKind;
import vn.botnhacviec.personalitem.dto.PersonalItemInput;
import vn.botnhacviec.personalitem.dto.PersonalItemView;
import vn.botnhacviec.personalitem.service.BillPaymentService;
import vn.botnhacviec.personalitem.service.PersonalItemService;
import vn.botnhacviec.user.repository.AppUserRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Stream;

@Service
public class FixedCostServiceImpl implements FixedCostService {

    private static final Logger log = LoggerFactory.getLogger(FixedCostServiceImpl.class);
    private static final int USUAL_PRIORITY = 2;

    private final FixedCostRepository costs;
    private final AutoEntryRepository entries;
    private final PersonalItemService items;
    private final BillPaymentService bills;
    private final FinancePolicyService policy;
    private final UserNotificationService notifications;
    private final AppUserRepository users;
    private final TimeProvider time;
    private final TransactionTemplate transactions;

    public FixedCostServiceImpl(FixedCostRepository costs, AutoEntryRepository entries, PersonalItemService items, BillPaymentService bills,
            FinancePolicyService policy, UserNotificationService notifications, AppUserRepository users, TimeProvider time, TransactionTemplate transactions) {
        this.costs = costs;
        this.entries = entries;
        this.items = items;
        this.bills = bills;
        this.policy = policy;
        this.notifications = notifications;
        this.users = users;
        this.time = time;
        this.transactions = transactions;
    }

    @Override
    public List<FixedCost> list(long userId) {
        return costs.find(userId);
    }

    @Override
    public Optional<FixedCost> find(long userId, long itemId) {
        return costs.find(userId, itemId);
    }

    @Override
    public Optional<FixedCost> named(long userId, String title) {
        String wanted = FixedCostReader.bare(title);
        return costs.find(userId).stream().filter(c -> FixedCostReader.bare(c.title()).equals(wanted)).findFirst();
    }

    // ------------------------------------------------------------------ tạo và sửa

    @Override
    @Transactional
    public FixedCost save(long userId, FixedWish wish, boolean auto) {
        var old = named(userId, wish.title());
        PersonalItemView saved = old.isEmpty() ? items.save(userId, null, input(wish, USUAL_PRIORITY, "", null)) : update(userId, old.get(), wish);
        costs.delete(userId, saved.id());
        if (auto) costs.save(userId, saved.id(), firstPeriod(userId, costs.find(userId, saved.id()).orElseThrow()));
        return costs.find(userId, saved.id()).orElseThrow();
    }

    private PersonalItemView update(long userId, FixedCost old, FixedWish wish) {
        if (old.amount() != wish.amount()) bills.reprice(userId, old.itemId(), wish.amount());
        var item = items.get(userId, old.itemId());
        return items.save(userId, item.id(), input(wish, item.priority(), item.detail(), item.revision()));
    }

    private static PersonalItemInput input(FixedWish wish, int priority, String detail, Long revision) {
        return new PersonalItemInput(PersonalItemKind.BILL, wish.title(), detail, null, null, null, priority, wish.amount(), wish.day(), revision);
    }

    /** Ngày của tháng này đã qua thì bắt đầu từ tháng sau, không tự ghi lùi. */
    private LocalDate firstPeriod(long userId, FixedCost cost) {
        LocalDate today = items.today(userId);
        LocalDate period = cost.nextPeriod(today);
        return cost.dueIn(period).isBefore(today) ? period.plusMonths(1) : period;
    }

    @Override
    @Transactional
    public void turnAuto(long userId, long itemId, boolean on) {
        if (on) costs.save(userId, itemId, firstPeriod(userId, costs.find(userId, itemId).orElseThrow()));
        else costs.delete(userId, itemId);
    }

    @Override
    public void changeAmount(long userId, long itemId, long amount) {
        bills.reprice(userId, itemId, amount);
    }

    @Override
    @Transactional
    public void changeOnce(long userId, long itemId, long amount) {
        costs.find(userId, itemId).filter(FixedCost::auto).ifPresent(c -> costs.saveOnce(itemId, c.nextPeriod(items.today(userId)), amount));
    }

    @Override
    @Transactional
    public void skip(long userId, long itemId) {
        costs.find(userId, itemId).filter(FixedCost::auto).ifPresent(c -> costs.claimDone(itemId, c.nextPeriod(items.today(userId))));
    }

    @Override
    public void remove(long userId, long itemId) {
        items.remove(userId, itemId, items.get(userId, itemId).revision());
    }

    // ------------------------------------------------------------------ theo giờ

    private Optional<LocalDateTime> localNow(long userId) {
        return users.findById(userId).map(u -> time.nowIn(u.zone()));
    }

    @Override
    public int tellAhead() {
        Map<Long, List<FixedCost>> tomorrow = new TreeMap<>();
        for (FixedCost cost : costs.findAuto()) {
            var now = localNow(cost.userId());
            if (now.isEmpty() || now.get().toLocalTime().isBefore(FixedCostConstants.TELL_AT)
                    || !now.get().toLocalTime().isBefore(FixedCostConstants.TELL_UNTIL)) continue;
            LocalDate period = cost.nextPeriod(now.get().toLocalDate());
            if (!cost.dueIn(period).equals(now.get().toLocalDate().plusDays(1)) || !costs.claimTold(cost.itemId(), period)) continue;
            tomorrow.computeIfAbsent(cost.userId(), k -> new ArrayList<>()).add(cost);
        }
        int sent = 0;
        for (var group : tomorrow.entrySet()) {
            var due = group.getValue();
            String step = due.size() == 1 ? FixedCostConstants.AHEAD_STEP : FixedCostConstants.LIST_STEP;
            if (notifications.send(group.getKey(), FixedCostView.ahead(due, localNow(group.getKey()).orElseThrow().toLocalDate()), FeatureKind.FIXED_COST,
                    step, Long.toString(due.getFirst().itemId()))) sent++;
        }
        return sent;
    }

    @Override
    public int recordDue() {
        int handled = 0;
        for (FixedCost cost : costs.findAuto()) {
            var now = localNow(cost.userId());
            if (now.isEmpty() || !policy.writable(cost.userId())) continue;
            LocalDate period = cost.nextPeriod(now.get().toLocalDate());
            if (now.get().isBefore(cost.dueIn(period).atTime(FixedCostConstants.PAY_AT))) continue;
            if (recorded(cost, period, now.get().toLocalDate())) handled++;
        }
        return handled;
    }

    /** Giành quyền và ghi trong cùng một giao dịch: ghi hỏng thì lần sau làm lại, và không cản khoản của người khác. */
    private boolean recorded(FixedCost cost, LocalDate period, LocalDate today) {
        try {
            return Boolean.TRUE.equals(transactions.execute(tx -> costs.claimDone(cost.itemId(), period) && record(cost, period, today)));
        } catch (RuntimeException e) {
            log.error("Không tự ghi được khoản cố định {}", cost.itemId(), e);
            return false;
        }
    }

    /** Đã trả sớm và đã có trong sổ thì gắn vào khoản đó, không ghi thêm. */
    private boolean record(FixedCost cost, LocalDate period, LocalDate today) {
        long userId = cost.userId();
        LocalDate due = cost.dueIn(period);
        long amount = cost.amountIn(period);
        LocalDate from = due.minusDays(AutoLedgerConstants.FIXED_DAYS);
        var typed = entries.findTyped(userId, amount, false, from, today);
        var paid = typed.stream().filter(t -> SameEntry.similar(t.label(), cost.title())).findFirst();
        if (paid.isPresent()) {
            bills.settleWith(userId, cost.itemId(), due, amount, paid.get().id(), false);
            entries.insert(userId, paid.get().id(), AutoSource.FIXED, null, false, false, null, null);
            return true;
        }
        var banked = entries.findBanked(userId, amount, from, today);
        var moved = banked.stream().filter(b -> SameEntry.fixed(cost.title(), b.label(), amount)).findFirst();
        if (moved.isPresent()) {
            bills.settleWith(userId, cost.itemId(), due, amount, moved.get().id(), true);
            return true;
        }
        // Bằng tiền mà không chắc là một thì vẫn ghi, và hỏi trong bảng buổi tối
        Long twin = Stream.concat(typed.stream(), banked.stream()).map(LedgerMatch::id).findFirst().orElse(null);
        entries.insert(userId, bills.settle(userId, cost.itemId(), due, amount), AutoSource.FIXED, null, true, false, twin, null);
        return true;
    }
}
