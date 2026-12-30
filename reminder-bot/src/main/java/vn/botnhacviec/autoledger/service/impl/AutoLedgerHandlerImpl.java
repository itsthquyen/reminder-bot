package vn.botnhacviec.autoledger.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.autoledger.constants.AutoLedgerCodes;
import vn.botnhacviec.autoledger.constants.AutoLedgerConstants;
import vn.botnhacviec.autoledger.constants.AutoLedgerMessages;
import vn.botnhacviec.autoledger.dto.AutoRow;
import vn.botnhacviec.autoledger.repository.AutoEntryRepository;
import vn.botnhacviec.autoledger.service.AutoLedgerService;
import vn.botnhacviec.autoledger.service.EveningTableService;
import vn.botnhacviec.autoledger.utils.EveningView;
import vn.botnhacviec.bankstatement.service.StatementImportService;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.ledger.constants.ExpenseCategory;
import vn.botnhacviec.ledger.constants.FinancePolicyConstants;
import vn.botnhacviec.ledger.repository.LedgerEntryRepository;
import vn.botnhacviec.ledger.service.FinancePolicyService;
import vn.botnhacviec.personalitem.service.BillPaymentService;
import vn.botnhacviec.personalitem.service.PersonalItemService;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static vn.botnhacviec.autoledger.constants.AutoLedgerPatterns.*;
import static vn.botnhacviec.language.utils.SpendingText.money;

/** Xem và sửa các khoản bot đã tự ghi, bằng nút dưới bảng buổi tối hoặc bằng lời: “2 là ăn uống”, “bỏ khoản 3”. */
@Service
public class AutoLedgerHandlerImpl implements FeatureHandler {

    private final AutoEntryRepository entries;
    private final AutoLedgerService ledger;
    private final EveningTableService tables;
    private final LedgerEntryRepository book;
    private final FinancePolicyService policy;
    private final BudgetService budgets;
    private final StatementImportService statements;
    private final PersonalItemService items;
    private final BillPaymentService bills;
    private final FeatureContextService contexts;

    public AutoLedgerHandlerImpl(AutoEntryRepository entries, AutoLedgerService ledger, EveningTableService tables, LedgerEntryRepository book,
            FinancePolicyService policy, BudgetService budgets, StatementImportService statements, PersonalItemService items, BillPaymentService bills,
            FeatureContextService contexts) {
        this.entries = entries;
        this.ledger = ledger;
        this.tables = tables;
        this.book = book;
        this.policy = policy;
        this.budgets = budgets;
        this.statements = statements;
        this.items = items;
        this.bills = bills;
        this.contexts = contexts;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.AUTO_LEDGER;
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        if (!SHOW.matcher(message.folded()).matches()) return Optional.empty();
        contexts.open(message.accountId(), kind(), AutoLedgerConstants.TABLE_STEP, "");
        return Optional.of(FeatureResult.of(AutoLedgerCodes.SHOW).say(tables.latest(message.userId(), message.today())
                .orElse(OutgoingMessage.of(AutoLedgerMessages.NOTHING_YET))));
    }

    @Override
    @Transactional
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        if (!context.at(AutoLedgerConstants.TABLE_STEP)) return Optional.empty();
        String said = message.folded();
        if (ALL_FINE.matcher(said).matches()) return Optional.of(FeatureResult.of(AutoLedgerCodes.ACK).say(AutoLedgerMessages.FINE_DONE.strip()));
        var rename = RENAME.matcher(said);
        if (rename.matches()) return Optional.of(numbered(message, context, rename.group(1), row -> {
            var category = ExpenseCategory.find(rename.group(2));
            return category == null ? FeatureResult.ask(AutoLedgerMessages.UNKNOWN_CATEGORY.formatted(message.original(rename, 2),
                    String.join(", ", ExpenseCategory.GROUPS))) : change(message, row, category.group());
        }));
        var remove = REMOVE.matcher(said);
        return remove.matches() ? Optional.of(numbered(message, context, remove.group(1), row -> drop(message, row, AutoLedgerMessages.DROPPED)))
                : Optional.empty();
    }

    /** Khoản theo số thứ tự trong bảng đang nói tới. */
    private FeatureResult numbered(FeatureMessage message, FeatureContext context, String number, java.util.function.Function<AutoRow, FeatureResult> action) {
        var fresh = context.value().isEmpty() ? entries.findUntold(message.userId()) : List.<AutoRow>of();
        var day = context.value().isEmpty() ? entries.findLastTable(message.userId()) : Optional.of(LocalDate.parse(context.value()));
        var rows = EveningView.numbered(!fresh.isEmpty() ? fresh : day.map(d -> entries.findTold(message.userId(), d)).orElse(List.of()));
        int no = Integer.parseInt(number);
        if (no < 1 || no > rows.size()) return FeatureResult.ask(AutoLedgerMessages.NO_NUMBER.formatted(no));
        return policy.writable(message.userId()) ? action.apply(rows.get(no - 1)) : FeatureResult.ask(FinancePolicyConstants.PAUSED);
    }

    // ------------------------------------------------------------------ nút

    @Override
    @Transactional
    public Optional<FeatureResult> press(FeatureMessage message, String data) {
        var pressed = PRESSED.matcher(data);
        if (!pressed.matches()) return Optional.empty();
        long value = Long.parseLong(pressed.group(2));
        String action = pressed.group(1);
        if (action.equals(AutoLedgerConstants.BACK)) return Optional.of(show(message, "", LocalDate.ofEpochDay(value)));
        if (action.equals(AutoLedgerConstants.FINE)) return tables.of(message.userId(), LocalDate.ofEpochDay(value), message.today())
                .or(() -> tables.latest(message.userId(), message.today()))
                .map(t -> FeatureResult.of(AutoLedgerCodes.ACK).say(EveningView.seen(t)));
        var found = entries.find(message.userId(), value);
        if (found.isEmpty()) return Optional.of(FeatureResult.ask(AutoLedgerMessages.GONE));
        AutoRow row = found.get();
        LocalDate back = row.toldOn() == null ? message.today() : row.toldOn();
        if (action.equals(AutoLedgerConstants.OPEN)) return Optional.of(FeatureResult.of(AutoLedgerCodes.SHOW).say(EveningView.detail(row, back)));
        if (action.equals(AutoLedgerConstants.CATEGORIES)) return Optional.of(FeatureResult.of(AutoLedgerCodes.SHOW).say(EveningView.categories(row)));
        if (!policy.writable(message.userId())) return Optional.of(FeatureResult.ask(FinancePolicyConstants.PAUSED));
        return Optional.of(switch (action) {
            case AutoLedgerConstants.SET -> change(message, row, ExpenseCategory.GROUPS.get(Integer.parseInt(pressed.group(3))));
            case AutoLedgerConstants.MOVED -> drop(message, row, AutoLedgerMessages.MOVED);
            case AutoLedgerConstants.MERGE -> merge(message, row);
            case AutoLedgerConstants.KEEP_BOTH -> {
                entries.saveTwin(row.entryId(), null);
                yield show(message, AutoLedgerMessages.KEPT, back);
            }
            default -> drop(message, row, AutoLedgerMessages.DROPPED);
        });
    }

    // ------------------------------------------------------------------ sửa

    private FeatureResult change(FeatureMessage message, AutoRow row, String category) {
        long userId = message.userId();
        book.changeCategory(userId, List.of(row.entryId()), category);
        String said = AutoLedgerMessages.CHANGED.formatted(EveningView.name(row), category);
        if (worthLearning(row.label())) {
            // Hai nơi cùng nhớ: một cho khoản gõ tay, một cho tin ngân hàng và sao kê
            budgets.learnCategory(userId, row.label(), category);
            statements.remember(userId, row.label(), category);
            said += AutoLedgerMessages.REMEMBERED;
        }
        return show(message, said, row.toldOn());
    }

    private static boolean worthLearning(String label) {
        return label.length() >= AutoLedgerConstants.MIN_LEARNED_LENGTH && label.split(" ").length <= AutoLedgerConstants.MAX_LEARNED_WORDS
                && !GENERIC_TRANSFER.matcher(ChatLanguage.fold(label)).find();
    }

    private FeatureResult drop(FeatureMessage message, AutoRow row, String words) {
        long userId = message.userId();
        if (row.itemId() == null) book.deleteOne(userId, row.entryId());
        else items.undoPayment(userId, row.itemId(), items.get(userId, row.itemId()).revision());
        return show(message, words.formatted(EveningView.name(row), money(row.amount())), row.toldOn()).as(AutoLedgerCodes.DELETE);
    }

    private FeatureResult merge(FeatureMessage message, AutoRow row) {
        if (row.twin() == null) return FeatureResult.ask(AutoLedgerMessages.GONE);
        long userId = message.userId();
        if (row.itemId() == null) ledger.merge(userId, row, row.twin().id());
        else {
            // Khoản cố định thì hóa đơn vẫn là đã trả, chỉ đổi sang khoản kia
            items.undoPayment(userId, row.itemId(), items.get(userId, row.itemId()).revision());
            bills.settleWith(userId, row.itemId(), row.day(), row.amount(), row.twin().id(), false);
        }
        return show(message, AutoLedgerMessages.MERGED.formatted(row.twin().label()), row.toldOn());
    }

    /** Hiện lại bảng sau khi sửa, với một dòng nói vừa làm gì. */
    private FeatureResult show(FeatureMessage message, String said, LocalDate day) {
        contexts.open(message.accountId(), kind(), AutoLedgerConstants.TABLE_STEP, day == null ? "" : day.toString());
        var table = Optional.ofNullable(day).flatMap(d -> tables.of(message.userId(), d, message.today()))
                .or(() -> tables.latest(message.userId(), message.today()));
        var result = FeatureResult.of(AutoLedgerCodes.CHANGE);
        if (table.isEmpty()) return result.say(said.isEmpty() ? AutoLedgerMessages.NOTHING : said);
        return result.say(said.isEmpty() ? table.get() : EveningView.under(said, table.get()));
    }
}
