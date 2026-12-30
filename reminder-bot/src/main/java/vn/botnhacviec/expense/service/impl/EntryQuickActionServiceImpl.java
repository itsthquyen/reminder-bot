package vn.botnhacviec.expense.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.expense.constants.ExpenseConversationMessages;
import vn.botnhacviec.expense.dto.EditableEntry;
import vn.botnhacviec.expense.dto.EntryChange;
import vn.botnhacviec.expense.repository.EntryQuickActionRepository;
import vn.botnhacviec.expense.service.EditableEntryService;
import vn.botnhacviec.expense.service.EntryQuickActionService;
import vn.botnhacviec.expense.service.FinanceContextService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.ledger.constants.ExpenseCategory;
import vn.botnhacviec.ledger.constants.FinancePolicyConstants;
import vn.botnhacviec.ledger.dto.FinanceContext;
import vn.botnhacviec.ledger.service.FinancePolicyService;
import vn.botnhacviec.ledger.utils.MoneyIntent;
import vn.botnhacviec.user.domain.AppUser;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static vn.botnhacviec.expense.constants.EntryQuickActionConstants.*;
import static vn.botnhacviec.expense.constants.EntryQuickActionMessages.*;
import static vn.botnhacviec.language.utils.SpendingText.DAY;
import static vn.botnhacviec.language.utils.SpendingText.day;
import static vn.botnhacviec.language.utils.SpendingText.money;
import static vn.botnhacviec.language.utils.SpendingText.normalizeMoney;
import static vn.botnhacviec.language.utils.SpendingText.parse;

@Service
public class EntryQuickActionServiceImpl implements EntryQuickActionService {

    private final EntryQuickActionRepository repository;
    private final EditableEntryService entries;
    private final FinanceContextService memory;
    private final FinancePolicyService policy;
    private final BudgetService budgets;
    private final TimeProvider time;

    public EntryQuickActionServiceImpl(EntryQuickActionRepository repository, EditableEntryService entries, FinanceContextService memory,
            FinancePolicyService policy, BudgetService budgets, TimeProvider time) {
        this.repository = repository;
        this.entries = entries;
        this.memory = memory;
        this.policy = policy;
        this.budgets = budgets;
        this.time = time;
    }

    @Override
    public OutgoingMessage withActions(OutgoingMessage reply, FinanceContext state) {
        if (!reply.buttons().isEmpty() || state.entry == 0 || !SAVED_ONE.matcher(reply.text()).matches()) return reply;
        boolean income = reply.text().startsWith(ExpenseConversationMessages.DA_GHI_KHOAN_THU);
        return new OutgoingMessage(reply.text(), actions(state.entry, state.revision, income));
    }

    @Override
    @Transactional
    public OutgoingMessage press(long uid, String data) {
        var asked = DATA.matcher(data);
        if (!asked.matches()) return OutgoingMessage.of(GONE);
        repository.lockUser(uid);
        if (!policy.writable(uid)) return OutgoingMessage.of(FinancePolicyConstants.PAUSED);
        long id = Long.parseLong(asked.group(2));
        long revision = Long.parseLong(asked.group(3));
        var found = entries.candidates(uid, id);
        if (found.isEmpty() || found.getFirst().revision() != revision) return OutgoingMessage.of(GONE);
        if (entries.linked(uid, id)) return OutgoingMessage.of(LINKED);
        EditableEntry entry = found.getFirst();
        return switch (asked.group(1)) {
            case PICK -> pick(entry, COMMON, COMMON_PER_ROW, true);
            case ALL -> pick(entry, ExpenseCategory.GROUPS, ALL_PER_ROW, false);
            case SET -> asked.group(4) == null ? OutgoingMessage.of(GONE) : tag(uid, entry, Integer.parseInt(asked.group(4)));
            case UNDO -> OutgoingMessage.of(repository.delete(uid, id, revision) == 1 ? UNDONE.formatted(entry.label(), money(entry.amount())) : GONE);
            default -> new OutgoingMessage(line(entry), actions(id, revision, entry.income()));
        };
    }

    @Override
    @Transactional
    public Optional<OutgoingMessage> edited(AppUser user, long account, long nativeId, String raw) {
        long uid = user.getId();
        String text = normalizeMoney(TextNormalizer.nfc(raw).strip().replaceAll("\\s+", " "));
        var target = memory.target(uid, account, nativeId);
        if (target == null) return MoneyIntent.money(ChatLanguage.fold(text)) ? Optional.of(OutgoingMessage.of(EDIT_NOT_FOUND)) : Optional.empty();
        repository.lockUser(uid);
        if (!policy.writable(uid)) return Optional.of(OutgoingMessage.of(FinancePolicyConstants.PAUSED));
        var found = entries.candidates(uid, target.id());
        if (found.isEmpty()) return Optional.of(OutgoingMessage.of(GONE));
        if (entries.linked(uid, target.id())) return Optional.of(OutgoingMessage.of(LINKED));
        EditableEntry old = found.getFirst();
        var change = read(user, text, old);
        if (change.isEmpty()) return Optional.of(OutgoingMessage.of(EDIT_UNCLEAR.formatted(old.id(), old.label(), money(old.amount()))));
        EntryChange next = change.get();
        if (next.day() == null && next.amount() == old.amount() && next.label().equalsIgnoreCase(old.label())) return Optional.empty();
        if (repository.replace(uid, old.id(), old.revision(), next) != 1) return Optional.of(OutgoingMessage.of(GONE));
        String said = EDITED.formatted(old.id(), old.label(), money(old.amount()), next.label(), money(next.amount()),
                next.day() == null ? "" : EDITED_DAY.formatted(DAY.format(next.day())));
        return Optional.of(new OutgoingMessage(said, actions(old.id(), old.revision() + 1, old.income())));
    }

    /** Đọc câu đã sửa. Rỗng khi có nhiều số tiền, không có số tiền, hoặc đổi từ thu sang chi. */
    private Optional<EntryChange> read(AppUser user, String text, EditableEntry old) {
        var now = time.nowIn(user.zone());
        LocalDate today = now.toLocalDate();
        try {
            var intent = MoneyIntent.detect(text, today, now.toLocalTime(), old.trip() != null);
            if (intent != (old.income() ? MoneyIntent.INCOME : MoneyIntent.EXPENSE)) return Optional.empty();
            var entry = parse(MoneyIntent.prepare(text), today);
            if (entry == null) return Optional.empty();
            String label = entry.label().isBlank() ? old.label() : entry.label();
            return Optional.of(new EntryChange(entry.amount(), label, day(ChatLanguage.fold(text), today),
                    old.income() ? null : budgets.category(user.getId(), label)));
        } catch (IllegalArgumentException | ArithmeticException | DateTimeException e) {
            return Optional.empty();
        }
    }

    private OutgoingMessage tag(long uid, EditableEntry entry, int index) {
        if (entry.income() || index >= ExpenseCategory.GROUPS.size()) return OutgoingMessage.of(GONE);
        String category = ExpenseCategory.GROUPS.get(index);
        if (repository.setCategory(uid, entry.id(), entry.revision(), category) != 1) return OutgoingMessage.of(GONE);
        String said = CATEGORY_CHANGED.formatted(entry.label(), money(entry.amount()), category);
        if (worthLearning(entry.label())) {
            budgets.learnCategory(uid, entry.label(), category);
            said += CATEGORY_REMEMBERED.formatted(entry.label(), category);
        }
        return new OutgoingMessage(said, actions(entry.id(), entry.revision() + 1, false));
    }

    private static boolean worthLearning(String label) {
        return label.length() >= MIN_LEARNED_LENGTH && label.split(" ").length <= MAX_LEARNED_WORDS
                && !label.equals(ExpenseConversationMessages.CHI_KHAC);
    }

    private static OutgoingMessage pick(EditableEntry entry, List<String> groups, int perRow, boolean more) {
        List<List<Button>> rows = new ArrayList<>();
        for (int from = 0; from < groups.size(); from += perRow) {
            rows.add(groups.subList(from, Math.min(from + perRow, groups.size())).stream()
                    .map(g -> new Button(g, data(SET, entry.id(), entry.revision()) + ":" + ExpenseCategory.GROUPS.indexOf(g))).toList());
        }
        Button back = new Button(BACK, data(KEEP, entry.id(), entry.revision()));
        rows.add(more ? List.of(new Button(MORE_CATEGORIES, data(ALL, entry.id(), entry.revision())), back) : List.of(back));
        return new OutgoingMessage(PICK_CATEGORY.formatted(entry.label(), money(entry.amount())), rows);
    }

    private static List<List<Button>> actions(long id, long revision, boolean income) {
        Button undo = new Button(UNDO_LABEL, data(UNDO, id, revision));
        return List.of(income ? List.of(undo) : List.of(new Button(CHANGE_CATEGORY, data(PICK, id, revision)), undo));
    }

    private static String line(EditableEntry entry) {
        return "#" + entry.id() + " · " + entry.label() + " · " + (entry.income() ? "+" : "−") + money(entry.amount());
    }

    private static String data(String action, long id, long revision) {
        return PREFIX + action + ":" + id + ":" + revision;
    }
}
