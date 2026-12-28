package vn.botnhacviec.bankstatement.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.bankstatement.constants.StatementCodes;
import vn.botnhacviec.bankstatement.constants.StatementConstants;
import vn.botnhacviec.bankstatement.constants.StatementMessages;
import vn.botnhacviec.bankstatement.constants.StatementRowKind;
import vn.botnhacviec.bankstatement.constants.StatementRowState;
import vn.botnhacviec.bankstatement.domain.StatementImport;
import vn.botnhacviec.bankstatement.domain.StatementRow;
import vn.botnhacviec.bankstatement.service.StatementImportService;
import vn.botnhacviec.bankstatement.service.StatementReviewDialogue;
import vn.botnhacviec.bankstatement.utils.StatementView;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ItemWordPatterns;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.WhenReader;
import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.ledger.constants.ExpenseCategory;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

import static vn.botnhacviec.bankstatement.constants.StatementPatterns.*;
import static vn.botnhacviec.language.utils.SpendingText.money;

@Service
public class StatementReviewDialogueImpl implements StatementReviewDialogue {

    private final StatementImportService statements;
    private final FeatureContextService contexts;
    private final WhenReader when;

    public StatementReviewDialogueImpl(StatementImportService statements, FeatureContextService contexts, WhenReader when) {
        this.statements = statements;
        this.contexts = contexts;
        this.when = when;
    }

    /** value của ngữ cảnh giữ tên người bán vừa xếp nhóm, để “à không, mua sắm” sửa đúng chỗ. */
    private void open(FeatureMessage message, String step, String merchant) {
        contexts.open(message.accountId(), FeatureKind.BANK_STATEMENT, step, merchant);
    }

    @Override
    public Optional<FeatureResult> answer(FeatureMessage message, FeatureContext context) {
        if (context.at(StatementConstants.UNDO_STEP)) {
            var answer = confirmUndo(message);
            if (answer.isPresent()) return answer;
        }
        var draft = statements.draft(message.userId());
        var statement = draft.or(() -> statements.latest(message.userId()));
        var history = history(message, statement.orElse(null));
        if (history.isPresent()) return history;
        if (statement.isEmpty()) return Optional.empty();
        var asked = questions(message, statement.get());
        if (asked.isPresent()) return asked;
        if (draft.isPresent()) {
            var decided = decide(message, draft.get()).or(() -> narrow(message, draft.get())).or(() -> mark(message, draft.get()));
            if (decided.isPresent()) return decided;
        }
        return categories(message, statement.get(), context);
    }

    // ------------------------------------------------------------------ hỏi

    private Optional<FeatureResult> history(FeatureMessage message, StatementImport statement) {
        String said = message.folded();
        if (LAST.matcher(said).matches()) return Optional.of(FeatureResult.of(StatementCodes.STATEMENT_QUERY)
                .with(ResultFields.FIELD, "last_date").say(statements.latest(message.userId())
                .map(s -> StatementMessages.LAST_DATE.formatted(StatementView.day(s.getLastDay()))).orElse(StatementMessages.LAST_NONE)));
        if (DELETE_FILE.matcher(said).matches()) return Optional.of(FeatureResult.of(StatementCodes.STATEMENT_FILE_DELETE).say(StatementMessages.FILE_DELETED));
        if (HOW_MANY.matcher(said).matches()) return Optional.of(FeatureResult.of(StatementCodes.STATEMENT_QUERY)
                .with(ResultFields.FIELD, "count").say(StatementMessages.COUNT.formatted(statement == null ? 0
                : statements.rows(statement).stream().filter(r -> r.getEntryId() != null).count())));
        Matcher owner = OWNER.matcher(said);
        if (owner.matches() && statement != null && known(statement, message.original(owner, 1))) {
            String name = message.original(owner, 2);
            return Optional.of(FeatureResult.ask(StatementMessages.ASK_OWNER.formatted(name, name, name, name)));
        }
        return Optional.empty();
    }

    private Optional<FeatureResult> questions(FeatureMessage message, StatementImport statement) {
        String said = message.folded();
        var query = FeatureResult.of(StatementCodes.STATEMENT_QUERY);
        if (HOW_MANY_DUPLICATES.matcher(said).matches()) {
            var same = statements.rows(statement).stream().filter(r -> r.getState() == StatementRowState.DUPLICATE).toList();
            return Optional.of(query.with(ResultFields.FIELD, "duplicates")
                    .say(StatementMessages.COUNT_DUPLICATES.formatted(same.size(), StatementView.rows(same))));
        }
        if (HOW_MUCH_OUT.matcher(said).matches()) {
            var out = statements.rows(statement).stream().filter(StatementRow::isOutgoing).toList();
            return Optional.of(query.with(ResultFields.FIELD, "total_out")
                    .say(StatementMessages.TOTAL_OUT.formatted(money(sum(out, r -> true)),
                    money(sum(out, r -> r.getState() != StatementRowState.EXCLUDED && r.getKind() == StatementRowKind.NORMAL)))));
        }
        if (!UNKNOWN.matcher(said).matches()) return Optional.empty();
        var unknown = statements.rows(statement).stream().filter(StatementView::unknown).toList();
        return Optional.of(query.with(ResultFields.FIELD, "unknown")
                .say(unknown.isEmpty() ? StatementMessages.UNKNOWN_NONE
                : StatementMessages.UNKNOWN_ROWS.formatted(unknown.size(), StatementView.rows(unknown))));
    }

    private static long sum(List<StatementRow> rows, Predicate<StatementRow> which) {
        return rows.stream().filter(which).mapToLong(StatementRow::getAmount).sum();
    }

    // ------------------------------------------------------------------ ghi, hủy

    private Optional<FeatureResult> decide(FeatureMessage message, StatementImport draft) {
        String said = message.folded();
        boolean sure = COMMIT_SURE.matcher(said).matches();
        if (sure || COMMIT.matcher(said).matches()) return Optional.of(commit(message, draft, sure));
        if (CANCEL.matcher(said).matches()) {
            statements.cancel(draft);
            contexts.close(message.accountId());
            return Optional.of(FeatureResult.of(StatementCodes.STATEMENT_CANCEL).say(StatementMessages.CANCELLED));
        }
        if (!KEEP.matcher(said).matches()) return Optional.empty();
        contexts.close(message.accountId());
        return Optional.of(FeatureResult.of(StatementCodes.STATEMENT_KEEP_DRAFT).say(StatementMessages.KEPT_DRAFT));
    }

    private FeatureResult commit(FeatureMessage message, StatementImport draft, boolean onlySure) {
        var done = statements.commit(message.userId(), draft, onlySure, message.today());
        open(message, done.waiting() > 0 ? StatementConstants.DRAFT_STEP : StatementConstants.DONE_STEP, "");
        var result = FeatureResult.of(StatementCodes.STATEMENT_COMMIT).with(ResultFields.PART, onlySure ? "confident" : null);
        if (done.entries() == 0) return result.say(StatementMessages.NOTHING_LEFT);
        String notes = (done.skipped() == 0 ? "" : StatementMessages.COMMITTED_SKIPPED.formatted(done.skipped()))
                + (done.waiting() == 0 ? "" : StatementMessages.COMMITTED_LEFT.formatted(done.waiting()));
        return result.say(StatementMessages.COMMITTED.formatted(done.entries(), money(done.spent()), money(done.received()), notes));
    }

    // ------------------------------------------------------------------ bớt dòng

    private Optional<FeatureResult> narrow(FeatureMessage message, StatementImport draft) {
        String said = message.folded();
        if (EXCLUDE_OWN.matcher(said).matches()) return Optional.of(exclude(FeatureResult.of(StatementCodes.STATEMENT_EXCLUDE)
                .with(ResultFields.KIND, "own_transfer"), draft, r -> r.getKind() == StatementRowKind.OWN_TRANSFER));
        Matcher rows = EXCLUDE_ROWS.matcher(said);
        if (rows.matches()) {
            var numbers = Arrays.stream(rows.group(1).split("\\D+")).filter(n -> !n.isEmpty()).map(Integer::valueOf).toList();
            return Optional.of(exclude(FeatureResult.of(StatementCodes.STATEMENT_EXCLUDE)
                    .with(ResultFields.ROWS, numbers.stream().map(String::valueOf).collect(Collectors.joining(","))), draft,
                    r -> numbers.contains(r.getRowNo())));
        }
        var filter = FeatureResult.of(StatementCodes.STATEMENT_FILTER);
        if (ONLY_OUT.matcher(said).matches()) return Optional.of(exclude(filter.with(ResultFields.DIRECTION, "out"), draft, r -> !r.isOutgoing()));
        if (ONLY_IN.matcher(said).matches()) return Optional.of(exclude(filter.with(ResultFields.DIRECTION, "in"), draft, StatementRow::isOutgoing));
        Matcher minimum = MINIMUM.matcher(said);
        if (minimum.matches()) {
            var least = MoneyWordsReader.first(message.original(minimum, 1));
            if (least.isPresent()) return Optional.of(exclude(filter.with(ResultFields.MIN, least.getAsLong()), draft, r -> r.getAmount() < least.getAsLong()));
        }
        Matcher from = FROM_DAY.matcher(said);
        if (!from.matches()) return Optional.empty();
        return when.date(message.original(from, 1), message.now()).map(day -> {
            // Sao kê là chuyện đã qua, nên “thứ 2” hay “20/12” đều là ngày gần nhất về trước
            LocalDate first = day.isAfter(message.today()) && day.minusYears(1).isAfter(draft.getFirstDay().minusDays(1)) ? day.minusYears(1) : day;
            return exclude(filter.with(ResultFields.FROM, day), draft, r -> r.getDay().isBefore(first));
        });
    }

    private FeatureResult exclude(FeatureResult result, StatementImport draft, Predicate<StatementRow> which) {
        statements.change(draft, r -> r.ready() && which.test(r), r -> r.setState(StatementRowState.EXCLUDED));
        var rows = statements.rows(draft);
        return result.say(StatementMessages.EXCLUDED.formatted(rows.stream().filter(which).count(), rows.stream().filter(StatementRow::ready).count()));
    }

    /** Dòng ghi tay rồi, dòng trả nợ, dòng hoàn tiền. */
    private Optional<FeatureResult> mark(FeatureMessage message, StatementImport draft) {
        String said = message.folded();
        Matcher manual = MARK_MANUAL.matcher(said);
        if (manual.matches()) {
            String shop = message.original(manual, 1);
            var amount = MoneyWordsReader.first(message.original(manual, 2));
            if (amount.isEmpty()) return Optional.empty();
            String wanted = ChatLanguage.fold(shop);
            int marked = statements.change(draft, r -> r.getAmount() == amount.getAsLong()
                    && ChatLanguage.fold(r.getDescription()).contains(wanted), r -> r.setState(StatementRowState.DUPLICATE));
            return Optional.of(FeatureResult.of(StatementCodes.STATEMENT_MARK_DUPLICATE).with(ResultFields.MERCHANT, shop)
                    .with(ResultFields.AMOUNT, amount.getAsLong())
                    .say(marked == 0 ? StatementMessages.MARKED_NONE.formatted(shop, money(amount.getAsLong()))
                            : StatementMessages.MARKED.formatted(marked, shop, money(amount.getAsLong()))));
        }
        Matcher debt = DEBT.matcher(said);
        if (debt.matches()) {
            String person = message.original(debt, 1);
            String wanted = ChatLanguage.fold(person);
            int changed = statements.change(draft, r -> r.ready() && ChatLanguage.fold(r.getDescription()).contains(wanted), r -> {
                r.setKind(StatementRowKind.DEBT_PAYMENT);
                r.setPerson(person);
            });
            return Optional.of(FeatureResult.of(StatementCodes.STATEMENT_ROW_SET).with(ResultFields.PERSON, person)
                    .with(ResultFields.KIND, "debt_payment").say(StatementMessages.DEBT_SET.formatted(changed, person)));
        }
        if (!REFUND.matcher(said).matches()) return Optional.empty();
        long refunds = statements.rows(draft).stream().filter(r -> r.getKind() == StatementRowKind.REFUND).count();
        return Optional.of(FeatureResult.of(StatementCodes.STATEMENT_ROW_SET).with(ResultFields.KIND, "refund")
                .say(StatementMessages.REFUND_SET.formatted(refunds)));
    }

    // ------------------------------------------------------------------ xếp nhóm

    private Optional<FeatureResult> categories(FeatureMessage message, StatementImport statement, FeatureContext context) {
        String said = message.folded();
        if (UNDO.matcher(said).matches() && statements.latest(message.userId()).isPresent()) {
            open(message, StatementConstants.UNDO_STEP, "");
            var latest = statements.latest(message.userId()).get();
            return Optional.of(FeatureResult.ask(StatementMessages.ASK_UNDO.formatted(statements.rows(latest).stream()
                    .filter(r -> r.getEntryId() != null).count())));
        }
        Matcher row = ROW_CATEGORY.matcher(said);
        if (row.matches()) return Optional.of(row(message, statement, Integer.parseInt(row.group(1)), message.original(row, 2)));
        Matcher correct = CORRECT_CATEGORY.matcher(said);
        if (correct.matches() && !context.value().isEmpty()) return rule(message, statement, context.value(), message.original(correct, 1), false);
        Matcher rule = RULE.matcher(said);
        return rule.matches() && known(statement, message.original(rule, 2))
                ? rule(message, statement, message.original(rule, 2), message.original(rule, 3), rule.group(1) != null) : Optional.empty();
    }

    private boolean known(StatementImport statement, String merchant) {
        String wanted = ChatLanguage.fold(merchant);
        return statements.rows(statement).stream().anyMatch(r -> ChatLanguage.fold(r.getDescription()).contains(wanted));
    }

    private static Optional<String> group(String said) {
        String folded = ChatLanguage.fold(said);
        if (BILL_WORDS.matcher(folded).matches()) return Optional.of(StatementMessages.LIVING);
        return Optional.ofNullable(ExpenseCategory.find(folded)).map(ExpenseCategory::group);
    }

    private Optional<FeatureResult> rule(FeatureMessage message, StatementImport statement, String merchant, String category, boolean permanent) {
        open(message, contexts.current(message.accountId()).map(FeatureContext::step).orElse(StatementConstants.DRAFT_STEP), merchant);
        var result = FeatureResult.of(StatementCodes.STATEMENT_RULE).with(ResultFields.MERCHANT, merchant)
                .with(ResultFields.CATEGORY, category).with(ResultFields.PERMANENT, permanent ? true : null);
        if (TRANSFER_WORDS.matcher(ChatLanguage.fold(category)).matches()) {
            String wanted = ChatLanguage.fold(merchant);
            int moved = statements.change(statement, r -> r.ready() && ChatLanguage.fold(r.getDescription()).contains(wanted), r -> {
                r.setKind(StatementRowKind.OWN_TRANSFER);
                r.setState(StatementRowState.EXCLUDED);
            });
            return Optional.of(result.say(StatementMessages.RULE.formatted(merchant, StatementMessages.OWN, moved, "")));
        }
        var group = group(category);
        if (group.isEmpty()) return Optional.of(FeatureResult.ask(StatementMessages.CATEGORY_UNKNOWN.formatted(category,
                String.join(", ", ExpenseCategory.GROUPS))));
        int changed = statements.categorize(statement, message.userId(), merchant, group.get());
        if (permanent) statements.remember(message.userId(), merchant, group.get());
        boolean written = statement.getCommittedAt() != null;
        return Optional.of(result.say(StatementMessages.RULE.formatted(merchant, group.get(), changed,
                (permanent ? StatementMessages.RULE_KEPT : "") + (written ? StatementMessages.RULE_SPENDING : ""))));
    }

    private FeatureResult row(FeatureMessage message, StatementImport statement, int number, String category) {
        var result = FeatureResult.of(StatementCodes.STATEMENT_ROW_SET).with(ResultFields.ROW, number).with(ResultFields.CATEGORY, category);
        if (statements.rows(statement).stream().noneMatch(r -> r.getRowNo() == number)) return result.say(StatementMessages.ROW_NONE.formatted(number));
        if (TRANSFER_WORDS.matcher(ChatLanguage.fold(category)).matches()) {
            statements.change(statement, r -> r.getRowNo() == number, r -> {
                r.setKind(StatementRowKind.OWN_TRANSFER);
                r.setState(StatementRowState.EXCLUDED);
            });
            return result.say(StatementMessages.ROW_SET.formatted(number, StatementMessages.OWN));
        }
        var group = group(category);
        if (group.isEmpty()) return FeatureResult.ask(StatementMessages.CATEGORY_UNKNOWN.formatted(category, String.join(", ", ExpenseCategory.GROUPS)));
        statements.change(statement, r -> r.getRowNo() == number, r -> r.setCategory(group.get()));
        return result.say(StatementMessages.ROW_SET.formatted(number, group.get()));
    }

    private Optional<FeatureResult> confirmUndo(FeatureMessage message) {
        boolean yes = ItemWordPatterns.YES.matcher(message.folded()).matches();
        if (!yes && !ItemWordPatterns.NO.matcher(message.folded()).matches()) return Optional.empty();
        open(message, StatementConstants.DONE_STEP, "");
        var latest = statements.latest(message.userId());
        if (!yes || latest.isEmpty()) return Optional.of(FeatureResult.of(StatementCodes.NONE).say(StatementMessages.KEPT));
        return Optional.of(FeatureResult.of(StatementCodes.STATEMENT_UNDO)
                .say(StatementMessages.UNDONE.formatted(statements.undo(message.userId(), latest.get()))));
    }
}
