package vn.botnhacviec.bankfeed.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.bankfeed.constants.BankFeedCodes;
import vn.botnhacviec.bankfeed.constants.BankFeedConstants;
import vn.botnhacviec.bankfeed.constants.BankFeedMessages;
import vn.botnhacviec.bankfeed.constants.FeedEventState;
import vn.botnhacviec.bankfeed.domain.BankFeedEvent;
import vn.botnhacviec.bankfeed.service.BankEventDialogue;
import vn.botnhacviec.bankfeed.service.BankFeedService;
import vn.botnhacviec.bankfeed.utils.BankFeedView;
import vn.botnhacviec.bankstatement.constants.StatementMessages;
import vn.botnhacviec.bankstatement.constants.StatementPatterns;
import vn.botnhacviec.bankstatement.service.StatementImportService;
import vn.botnhacviec.debt.dto.DebtView;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.feature.utils.PersonNames;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.ledger.constants.ExpenseCategory;
import vn.botnhacviec.ledger.repository.LedgerEntryRepository;

import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;

import static vn.botnhacviec.bankfeed.constants.BankFeedPatterns.*;
import static vn.botnhacviec.language.utils.SpendingText.money;

@Service
public class BankEventDialogueImpl implements BankEventDialogue {

    private static final String PAY = "PAY";
    private static final String BORROW = "BORROW";

    private final BankFeedService feed;
    private final StatementImportService statements;
    private final LedgerEntryRepository entries;
    private final DebtLedgerService debts;
    private final FeatureContextService contexts;

    public BankEventDialogueImpl(BankFeedService feed, StatementImportService statements, LedgerEntryRepository entries,
            DebtLedgerService debts, FeatureContextService contexts) {
        this.feed = feed;
        this.statements = statements;
        this.entries = entries;
        this.debts = debts;
        this.contexts = contexts;
    }

    private void open(FeatureMessage message, String step, BankFeedEvent event) {
        contexts.open(message.accountId(), FeatureKind.BANK_FEED, step, event.getId().toString());
    }

    @Override
    public Optional<FeatureResult> answer(FeatureMessage message, FeatureContext context) {
        if (PENDING.matcher(message.folded()).matches()) return Optional.of(pending(message));
        if (context.value().isEmpty()) return Optional.empty();
        var event = feed.event(message.userId(), Long.parseLong(context.value()));
        if (event.isEmpty()) return Optional.empty();
        if (context.at(BankFeedConstants.WROTE_STEP)) return written(message, event.get());
        if (event.get().getState() != FeedEventState.PENDING) return Optional.empty();
        var e = event.get();
        return plain(message, e).or(() -> asDebt(message, e)).or(() -> e.isOutgoing() ? outgoing(message, e) : incoming(message, e));
    }

    private FeatureResult pending(FeatureMessage message) {
        var waiting = feed.pending(message.userId());
        if (!waiting.isEmpty()) open(message, BankFeedConstants.EVENT_STEP, waiting.getFirst());
        return FeatureResult.of(BankFeedCodes.BANK_EVENT_PENDING)
                .say(waiting.isEmpty() ? BankFeedMessages.PENDING_NONE
                : BankFeedMessages.PENDING.formatted(waiting.size(), BankFeedView.lines(waiting)));
    }

    // ------------------------------------------------------------------ ghi, bỏ qua, hỏi

    @Override
    public FeatureResult accept(FeatureMessage message, BankFeedEvent event, String category) {
        String label = BankFeedView.label(event);
        feed.accept(message.userId(), event, event.getAmount(), label, category);
        open(message, BankFeedConstants.WROTE_STEP, event);
        return FeatureResult.of(BankFeedCodes.BANK_EVENT_ACCEPT).with(ResultFields.CATEGORY, category)
                .with(ResultFields.AMOUNT, event.getAmount()).say(accepted(event, event.getAmount(), label, category));
    }

    private static String accepted(BankFeedEvent event, long amount, String label, String category) {
        return BankFeedMessages.ACCEPTED.formatted(event.isOutgoing() ? BankFeedMessages.OUT
                : BankFeedMessages.INCOME, money(amount), label, category == null ? "" : BankFeedMessages.IN_CATEGORY.formatted(category));
    }

    @Override
    public FeatureResult skip(FeatureMessage message, BankFeedEvent event) {
        close(message, event);
        return FeatureResult.of(BankFeedCodes.BANK_EVENT_SKIP).say(BankFeedMessages.SKIPPED.formatted(money(event.getAmount())));
    }

    private void close(FeatureMessage message, BankFeedEvent event) {
        feed.changeEvent(event, e -> e.setState(FeedEventState.SKIPPED));
        open(message, BankFeedConstants.WROTE_STEP, event);
    }

    private Optional<FeatureResult> plain(FeatureMessage message, BankFeedEvent event) {
        String said = message.folded();
        if (SKIP.matcher(said).matches()) return Optional.of(skip(message, event));
        if (SKIP_DUPLICATE.matcher(said).matches()) return Optional.of(skip(message, event).with(ResultFields.REASON, "duplicate"));
        if (EXPLAIN.matcher(said).matches()) return Optional.of(FeatureResult.of(BankFeedCodes.BANK_EVENT_EXPLAIN)
                .say(BankFeedMessages.EXPLAIN.formatted(feed.connection(event).getBank(), BankFeedView.day(event), event.isOutgoing()
                ? BankFeedMessages.OUT : BankFeedMessages.INCOME, money(event.getAmount()), event.getContent())));
        if (NOT_ME.matcher(said).matches()) return Optional.of(FeatureResult.of(BankFeedCodes.BANK_HELP)
                .with(ResultFields.TOPIC, "unknown_transaction").say(BankFeedMessages.HELP_UNKNOWN));
        if (LATER.matcher(said).matches()) {
            contexts.close(message.accountId());
            return Optional.of(FeatureResult.of(BankFeedCodes.BANK_EVENT_LATER).say(BankFeedMessages.LATER));
        }
        if (!OWN_TRANSFER.matcher(said).matches()) return Optional.empty();
        close(message, event);
        return Optional.of(FeatureResult.of(BankFeedCodes.BANK_EVENT_AS_TRANSFER).say(BankFeedMessages.TRANSFER));
    }

    // ------------------------------------------------------------------ nợ, chia đôi

    private Optional<FeatureResult> asDebt(FeatureMessage message, BankFeedEvent event) {
        String said = message.folded();
        Matcher bought = BOUGHT_FOR.matcher(said);
        if (bought.matches() && PersonNames.person(message.original(bought, 1))) {
            String who = message.original(bought, 1);
            owe(message, who, event.getAmount(), true);
            close(message, event);
            return Optional.of(FeatureResult.of(BankFeedCodes.BANK_EVENT_AS_DEBT).with(ResultFields.PERSON, who)
                    .with(ResultFields.AMOUNT, event.getAmount()).say(BankFeedMessages.AS_DEBT.formatted(who, money(event.getAmount()))));
        }
        Matcher split = SPLIT.matcher(said);
        if (split.matches() && event.isOutgoing()) {
            String who = message.original(split, 1);
            long mine = Math.ceilDiv(event.getAmount(), 2);
            feed.accept(message.userId(), event, mine, BankFeedView.label(event), feed.category(message.userId(), event));
            owe(message, who, event.getAmount() - mine, true);
            open(message, BankFeedConstants.WROTE_STEP, event);
            return Optional.of(FeatureResult.of(BankFeedCodes.BANK_EVENT_SPLIT).with(ResultFields.PERSON, who)
                    .say(BankFeedMessages.SPLIT.formatted(money(mine), who, money(event.getAmount() - mine))));
        }
        Matcher of = DEBT_OF.matcher(said);
        if (of.matches() && PersonNames.person(message.original(of, 1))) return Optional.of(pay(message, event, message.original(of, 1)));
        if (DEBT_BACK.matcher(said).matches()) return Optional.of(event.isOutgoing() ? FeatureResult.ask(BankFeedMessages.DEBT_WHO)
                : pay(message, event, BankFeedView.sender(event)));
        if (!SENT_BY_MISTAKE.matcher(said).matches() || event.isOutgoing()) return Optional.empty();
        String who = BankFeedView.sender(event);
        owe(message, who, event.getAmount(), false);
        close(message, event);
        return Optional.of(FeatureResult.of(BankFeedCodes.BANK_EVENT_AS_OWE).with(ResultFields.PERSON, who)
                .with(ResultFields.AMOUNT, event.getAmount()).say(BankFeedMessages.AS_OWE.formatted(who, money(event.getAmount()))));
    }

    private Optional<DebtView> debt(FeatureMessage message, String person, boolean receivable) {
        return debts.side(message.userId(), receivable).stream().filter(d -> ChatLanguage.fold(d.name()).equals(ChatLanguage.fold(person))).findFirst();
    }

    private void owe(FeatureMessage message, String person, long amount, boolean receivable) {
        var known = debt(message, person, receivable);
        if (known.isPresent()) debts.change(message.userId(), known.get().id(), known.get().revision(), BORROW, amount, message.today(), null);
        else debts.open(message.userId(), person, amount, message.today(), receivable);
    }

    /** Tiền ra là mình trả nợ, tiền vào là họ trả nợ mình. */
    private FeatureResult pay(FeatureMessage message, BankFeedEvent event, String person) {
        var result = FeatureResult.of(BankFeedCodes.BANK_EVENT_AS_DEBT_PAYMENT).with(ResultFields.PERSON, person).with(ResultFields.AMOUNT, event.getAmount());
        var debt = debt(message, person, !event.isOutgoing()).filter(d -> d.amount() > 0);
        if (debt.isEmpty()) return result.say(BankFeedMessages.DEBT_NONE.formatted(person));
        long paid = Math.min(debt.get().amount(), event.getAmount());
        debts.change(message.userId(), debt.get().id(), debt.get().revision(), PAY, paid, message.today(), null);
        close(message, event);
        return result.say(BankFeedMessages.DEBT_PAID.formatted(money(paid), person));
    }

    // ------------------------------------------------------------------ tiền ra

    private static Optional<String> group(String said) {
        if (StatementPatterns.BILL_WORDS.matcher(said).matches()) return Optional.of(StatementMessages.LIVING);
        return Optional.ofNullable(ExpenseCategory.find(said)).map(ExpenseCategory::group);
    }

    private Optional<FeatureResult> outgoing(FeatureMessage message, BankFeedEvent event) {
        String said = message.folded();
        Matcher rule = RULE.matcher(said);
        if (rule.matches()) return group(rule.group(2)).map(g -> {
            String merchant = message.original(rule, 1);
            statements.remember(message.userId(), merchant, g);
            return FeatureResult.of(BankFeedCodes.BANK_RULE).with(ResultFields.MERCHANT, merchant)
                    .with(ResultFields.CATEGORY, message.original(rule, 2)).say(BankFeedMessages.RULE.formatted(merchant, g));
        });
        if (ACCEPT.matcher(said).matches()) return Optional.of(accept(message, event, feed.category(message.userId(), event))
                .with(ResultFields.CATEGORY, null));
        // “Ăn trưa 50k” là khoản khác, không phải tên nhóm
        if (message.question() || MoneyWordsReader.first(message.text()).isPresent() || said.split(" ").length > 5) return Optional.empty();
        Matcher into = ACCEPT_INTO.matcher(said);
        boolean sure = into.matches() && (into.start(1) > 0 || StatementPatterns.BILL_WORDS.matcher(said).matches()
                || group(said).filter(g -> ChatLanguage.fold(g).contains(said) || said.contains(ChatLanguage.fold(g))).isPresent()
                || ExpenseCategory.known(sentence(message.text())));
        return sure ? group(into.group(1)).map(g -> accept(message, event, g).with(ResultFields.CATEGORY, message.original(into, 1))) : Optional.empty();
    }

    private static String sentence(String text) {
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    // ------------------------------------------------------------------ tiền vào

    private Optional<FeatureResult> incoming(FeatureMessage message, BankFeedEvent event) {
        String said = message.folded();
        if (REFUND.matcher(said).matches()) {
            feed.accept(message.userId(), event, event.getAmount(), BankFeedMessages.REFUND_LABEL + " " + BankFeedView.label(event), null);
            open(message, BankFeedConstants.WROTE_STEP, event);
            return Optional.of(FeatureResult.of(BankFeedCodes.BANK_EVENT_AS_REFUND).say(BankFeedMessages.REFUND.formatted(money(event.getAmount()))));
        }
        if (KEEP_FOR.matcher(said).matches()) return Optional.of(FeatureResult.ask(BankFeedMessages.WHOSE.formatted(BankFeedView.sender(event))));
        if (STILL_OWES.matcher(said).matches()) return Optional.of(FeatureResult.of(BankFeedCodes.DEBT_QUERY)
                .with(ResultFields.PERSON, BankFeedView.sender(event))
                .run(BankFeedMessages.DEBT_QUERY.formatted(BankFeedView.sender(event))));
        if (ACCEPT.matcher(said).matches()) return Optional.of(accept(message, event, null).with(ResultFields.INCOME, true));
        Matcher income = INCOME.matcher(said);
        if (!income.matches() || MoneyWordsReader.first(message.text()).isPresent()) return Optional.empty();
        String source = message.original(income, 1);
        feed.accept(message.userId(), event, event.getAmount(), message.text(), null);
        open(message, BankFeedConstants.WROTE_STEP, event);
        return Optional.of(FeatureResult.of(BankFeedCodes.BANK_EVENT_ACCEPT).with(ResultFields.INCOME, true)
                .with(ResultFields.SOURCE, source).with(ResultFields.AMOUNT, event.getAmount())
                .say(accepted(event, event.getAmount(), message.text(), null)));
    }

    // ------------------------------------------------------------------ vừa ghi xong

    private Optional<FeatureResult> written(FeatureMessage message, BankFeedEvent event) {
        String said = message.folded();
        if (STILL_OWES.matcher(said).matches() && !event.isOutgoing()) return Optional.of(FeatureResult.of(BankFeedCodes.DEBT_QUERY)
                .with(ResultFields.PERSON, BankFeedView.sender(event))
                .run(BankFeedMessages.DEBT_QUERY.formatted(BankFeedView.sender(event))));
        if (event.getEntryId() == null) return Optional.empty();
        if (DELETE.matcher(said).matches()) {
            entries.delete(message.userId(), List.of(event.getEntryId()));
            feed.changeEvent(event, e -> {
                e.setState(FeedEventState.PENDING);
                e.setEntryId(null);
            });
            open(message, BankFeedConstants.EVENT_STEP, event);
            return Optional.of(FeatureResult.of(BankFeedCodes.EXPENSE_DELETE).say(BankFeedMessages.DELETED));
        }
        Matcher change = CHANGE_CATEGORY.matcher(said);
        if (!change.matches() || !event.isOutgoing()) return Optional.empty();
        int at = change.group(1) != null ? 1 : 2;
        return group(change.group(at)).map(g -> {
            entries.changeCategory(message.userId(), List.of(event.getEntryId()), g);
            return FeatureResult.of(BankFeedCodes.EXPENSE_CATEGORY).with(ResultFields.CATEGORY, message.original(change, at))
                    .say(BankFeedMessages.CATEGORY_CHANGED.formatted(g));
        });
    }
}
