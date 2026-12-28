package vn.botnhacviec.household.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.feature.utils.PersonNames;
import vn.botnhacviec.household.constants.HouseholdCodes;
import vn.botnhacviec.household.constants.HouseholdConstants;
import vn.botnhacviec.household.constants.HouseholdEntryKind;
import vn.botnhacviec.household.constants.HouseholdMessages;
import vn.botnhacviec.household.constants.HouseholdWords;
import vn.botnhacviec.household.domain.HouseholdEntry;
import vn.botnhacviec.household.dto.HouseholdBook;
import vn.botnhacviec.household.service.HouseholdMoneyDialogue;
import vn.botnhacviec.household.service.HouseholdService;
import vn.botnhacviec.household.utils.HouseholdView;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.ledger.constants.ExpenseCategory;
import vn.botnhacviec.wallet.service.WalletService;

import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Matcher;

import static vn.botnhacviec.language.utils.SpendingText.money;
import static vn.botnhacviec.household.constants.HouseholdPatterns.*;

@Service
public class HouseholdMoneyDialogueImpl implements HouseholdMoneyDialogue {

    private static final String PERSONAL = "personal";
    private final WalletService personalWallets;

    private final HouseholdService households;
    private final FeatureContextService contexts;
    private final UserNotificationService notifications;

    public HouseholdMoneyDialogueImpl(HouseholdService households, FeatureContextService contexts,
            UserNotificationService notifications, WalletService personalWallets) {
        this.personalWallets = personalWallets;
        this.households = households;
        this.contexts = contexts;
        this.notifications = notifications;
    }

    private void open(FeatureMessage message, HouseholdBook book) {
        contexts.open(message.accountId(), FeatureKind.HOUSEHOLD, HouseholdConstants.IN_STEP, book.wallet().getId().toString());
    }

    private HouseholdBook again(HouseholdBook book) {
        return households.open(book.me().getUserId(), book.wallet().getId()).orElseThrow();
    }

    /** Lý do không được ghi, rỗng nếu được. */
    private static Optional<FeatureResult> refused(HouseholdBook book) {
        if (book.writable()) return Optional.empty();
        return Optional.of(FeatureResult.ask((book.viewer() ? HouseholdMessages.NO_WRITE_VIEWER : HouseholdMessages.NO_WRITE_LOCKED)
                .formatted(book.wallet().getName())));
    }

    // ------------------------------------------------------------------ ghi

    @Override
    public Optional<FeatureResult> write(FeatureMessage message, HouseholdBook book, boolean plain) {
        if (message.question()) return Optional.empty();
        Matcher tail = WALLET_TAIL.matcher(message.folded());
        if (tail.matches()) {
            String wallet = tail.group(2);
            boolean personal = wallet.equals(HouseholdWords.VI_RIENG) || wallet.equals(HouseholdWords.VI_CA_NHAN) || wallet.equals(HouseholdWords.VI_CUA_MINH);
            var line = Line.read(message, message.original(tail, 1));
            if (line.isPresent()) return Optional.of(personal ? personal(line.get()) : expense(message, book, line.get(), null));
        }
        var other = byOther(message, book).or(() -> edits(message, book));
        if (other.isPresent() || !plain) return other;
        return Line.read(message, message.text()).map(l -> expense(message, book, l, null));
    }

    /** Một dòng chi đọc từ câu: nhãn và số tiền. */
    private record Line(String label, long amount) {

        static Optional<Line> read(FeatureMessage message, String text) {
            String said = ChatLanguage.fold(text);
            if (NOT_EXPENSE.matcher(said).matches()) return Optional.empty();
            Matcher first = AMOUNT_FIRST.matcher(said);
            if (first.matches()) return of(text.substring(first.start(2)), text.substring(first.start(1), first.end(1)));
            Matcher last = EXPENSE.matcher(said);
            return last.matches() ? of(text.substring(last.start(1), last.end(1)), text.substring(last.start(2), last.end(2))) : Optional.empty();
        }

        private static Optional<Line> of(String label, String amount) {
            var value = MoneyWordsReader.first(amount);
            return value.isPresent() && value.getAsLong() > 0 ? Optional.of(new Line(label.strip(), value.getAsLong())) : Optional.empty();
        }
    }

    private static FeatureResult personal(Line line) {
        return FeatureResult.of(HouseholdCodes.EXPENSE_ADD).with(ResultFields.WALLET, PERSONAL).with(ResultFields.LABEL, line.label())
                .with(ResultFields.AMOUNT, line.amount()).run(HouseholdMessages.PERSONAL_EXPENSE.formatted(line.label(), line.amount()));
    }

    private FeatureResult expense(FeatureMessage message, HouseholdBook book, Line line, String payer) {
        var refused = refused(book);
        if (refused.isPresent()) return refused.get();
        String category = ExpenseCategory.classify(line.label(), null).group();
        var entry = households.add(book, HouseholdEntryKind.EXPENSE, line.amount(), line.label(), category, message.today(), payer);
        // Nhớ khoản vừa ghi, để “chuyển sang ví riêng” ngay sau đó là chuyển khoản này
        contexts.open(message.accountId(), FeatureKind.HOUSEHOLD, HouseholdConstants.IN_STEP, book.wallet().getId()
                + HouseholdConstants.SEPARATOR + entry.getId());
        tell(book, entry);
        return FeatureResult.of(HouseholdCodes.EXPENSE_ADD).with(ResultFields.WALLET, book.wallet().getName())
                .with(ResultFields.LABEL, line.label()).with(ResultFields.AMOUNT, line.amount()).with(ResultFields.PERSON, payer)
                .say(HouseholdMessages.ADDED.formatted(book.wallet().getName(), line.label(), money(line.amount()), payer == null ? ""
                        : HouseholdMessages.PAID_BY.formatted(payer), left(again(book))));
    }

    /** Ví chưa ai góp thì số dư âm không có nghĩa, chỉ nói tổng đã chi. */
    private static String left(HouseholdBook book) {
        boolean funded = book.wallet().getOpening() + book.sum(HouseholdEntryKind.CONTRIBUTION) > 0;
        return funded ? HouseholdMessages.LEFT_OVER.formatted(money(book.balance()))
                : HouseholdMessages.SPENT.formatted(money(book.sum(HouseholdEntryKind.EXPENSE)));
    }

    /** Báo cho người đã nhờ báo khi có khoản lớn. */
    private void tell(HouseholdBook book, HouseholdEntry entry) {
        households.others(book).stream().filter(m -> m.getAlertAbove() != null && entry.getAmount() >= m.getAlertAbove())
                .forEach(m -> notifications.send(m.getUserId(),
                        OutgoingMessage.of(HouseholdMessages.ALERT.formatted(entry.getPayer(), HouseholdView.label(entry),
                        money(entry.getAmount()), book.wallet().getName()))));
    }

    /** “Lan ghi tiền chợ 200k”, “Lan bỏ vào 1tr”, “mình góp 1tr”. */
    private Optional<FeatureResult> byOther(FeatureMessage message, HouseholdBook book) {
        String said = message.folded();
        Matcher put = PUT_IN.matcher(said);
        if (put.matches() && (SELF.matcher(put.group(1)).matches() || PersonNames.person(message.original(put, 1)))) {
            var amount = MoneyWordsReader.first(message.original(put, 2));
            if (amount.isEmpty()) return Optional.empty();
            var refused = refused(book);
            if (refused.isPresent()) return refused;
            boolean me = SELF.matcher(put.group(1)).matches();
            String who = me ? book.me().getName() : message.original(put, 1);
            households.add(book, HouseholdEntryKind.CONTRIBUTION, amount.getAsLong(), null, null, message.today(), who);
            open(message, book);
            return Optional.of(FeatureResult.of(HouseholdCodes.WALLET_CONTRIBUTE).with(ResultFields.PERSON, me ? "me" : who)
                    .with(ResultFields.AMOUNT, amount.getAsLong())
                    .say(HouseholdMessages.CONTRIBUTED.formatted(who, money(amount.getAsLong()), book.wallet().getName(),
                    money(again(book).balance()))));
        }
        Matcher wrote = WROTE.matcher(said);
        if (!wrote.matches() || !PersonNames.person(message.original(wrote, 1)) || SELF.matcher(wrote.group(1)).matches()
                || NOT_EXPENSE.matcher(wrote.group(2)).matches()) return Optional.empty();
        return Line.of(message.original(wrote, 2), message.original(wrote, 3)).map(l -> expense(message, book, l, message.original(wrote, 1)));
    }

    // ------------------------------------------------------------------ sửa khoản vừa ghi

    private Optional<FeatureResult> edits(FeatureMessage message, HouseholdBook book) {
        String said = message.folded();
        var last = book.entries().reversed().stream().filter(e -> e.getKind() == HouseholdEntryKind.EXPENSE).findFirst();
        if (TO_PERSONAL.matcher(said).matches()) return Optional.of(toPersonal(book, last.orElse(null)));
        Matcher payer = PAYER.matcher(said);
        if (payer.matches() && PersonNames.person(message.original(payer, 1))) {
            String who = message.original(payer, 1);
            return Optional.of(guarded(book, last.orElse(null), FeatureResult.of(HouseholdCodes.EXPENSE_PAYER).with(ResultFields.PERSON, who), e -> {
                households.changeEntry(book, e, x -> x.setPayer(who));
                return HouseholdMessages.PAYER.formatted(who, HouseholdView.label(e));
            }));
        }
        Matcher edit = EDIT.matcher(said);
        if (edit.matches()) {
            var amount = MoneyWordsReader.first(message.original(edit, 1));
            if (amount.isPresent()) return Optional.of(guarded(book, last.orElse(null), FeatureResult.of(HouseholdCodes.EXPENSE_EDIT)
                    .with(ResultFields.AMOUNT, amount.getAsLong()), e -> {
                households.changeEntry(book, e, x -> x.setAmount(amount.getAsLong()));
                return HouseholdMessages.EDITED.formatted(HouseholdView.label(e), money(amount.getAsLong()), left(again(book)));
            }));
        }
        Matcher of = DELETE_OF.matcher(said);
        if (of.matches() && !SELF.matcher(of.group(1)).matches()) {
            String who = message.original(of, 1);
            return Optional.of(FeatureResult.ask(HouseholdMessages.OTHERS_ENTRY.formatted(who, who)));
        }
        return DELETE.matcher(said).matches() ? Optional.of(guarded(book, last.orElse(null), FeatureResult.of(HouseholdCodes.EXPENSE_DELETE), e -> {
            households.deleteEntry(book, e);
            return HouseholdMessages.DELETED.formatted(HouseholdView.label(e), money(e.getAmount()), left(again(book)));
        })) : Optional.empty();
    }

    /** Khoản của người khác thì chỉ người ghi hoặc chủ ví sửa được. */
    private FeatureResult guarded(HouseholdBook book, HouseholdEntry entry, FeatureResult result, Function<HouseholdEntry, String> work) {
        if (entry == null) return result.say(HouseholdMessages.NOTHING);
        var refused = refused(book);
        if (refused.isPresent()) return refused.get();
        if (!entry.getCreatedBy().equals(book.me().getUserId())
                && !book.owner()) return FeatureResult.ask(HouseholdMessages.OTHERS_ENTRY.formatted(entry.getAuthor(), entry.getAuthor()));
        return result.say(work.apply(entry));
    }

    private FeatureResult toPersonal(HouseholdBook book, HouseholdEntry entry) {
        var result = FeatureResult.of(HouseholdCodes.EXPENSE_MOVE_WALLET).with(ResultFields.TO, PERSONAL);
        // Khoản do người khác ghi không thể thành khoản riêng của mình
        if (entry != null && !entry.getCreatedBy().equals(book.me()
                .getUserId())) return FeatureResult.ask(HouseholdMessages.OTHERS_ENTRY.formatted(entry.getAuthor(), entry.getAuthor()));
        var moved = guarded(book, entry, result, e -> {
            households.deleteEntry(book, e);
            return HouseholdMessages.MOVED.formatted(HouseholdView.label(e), money(e.getAmount()), book.wallet().getName());
        });
        return entry == null || !book.writable() ? moved
                : moved.run(HouseholdMessages.PERSONAL_EXPENSE.formatted(HouseholdView.label(entry), entry.getAmount()));
    }

    // ------------------------------------------------------------------ hỏi

    @Override
    public Optional<FeatureResult> ask(FeatureMessage message, HouseholdBook book) {
        String said = message.folded();
        String name = book.wallet().getName();
        if (BALANCE.matcher(said).matches()) return Optional.of(FeatureResult.of(HouseholdCodes.WALLET_BALANCE).with(ResultFields.WALLET, name)
                .say(HouseholdMessages.BALANCE.formatted(name, money(book.balance()),
                        money(book.wallet().getOpening() + book.sum(HouseholdEntryKind.CONTRIBUTION)),
                        money(book.sum(HouseholdEntryKind.EXPENSE)))));
        if (PERSONAL_BALANCE.matcher(said).matches()) return Optional.of(FeatureResult.of(HouseholdCodes.WALLET_BALANCE)
                .with(ResultFields.WALLET, PERSONAL).say(personalWallets.show(message.userId())));
        if (MY_OWN.matcher(said).matches()) return Optional.of(FeatureResult.of(HouseholdCodes.REPORT_TOTAL)
                .with(ResultFields.WALLET, PERSONAL).run(HouseholdMessages.PERSONAL_REPORT));
        Matcher alert = ALERT.matcher(said);
        if (alert.matches()) {
            var amount = MoneyWordsReader.first(message.original(alert, 1));
            if (amount.isEmpty()) return Optional.empty();
            households.changeMember(book, book.me(), m -> m.setAlertAbove(amount.getAsLong()));
            return Optional.of(FeatureResult.of(HouseholdCodes.HOUSEHOLD_ALERT).with(ResultFields.AMOUNT, amount.getAsLong())
                    .say(HouseholdMessages.ALERT_SET.formatted(money(amount.getAsLong()))));
        }
        if (EXPORT.matcher(said).matches()) return Optional.of(FeatureResult.of(HouseholdCodes.EXPORT).with(ResultFields.WALLET, name)
                .say(HouseholdMessages.EXPORT.formatted(name, Math.min(book.entries().size(), HouseholdConstants.SHOWN),
                HouseholdView.entries(book.entries(), true), money(book.balance()))));
        return reports(message, book, name);
    }

    private Optional<FeatureResult> reports(FeatureMessage message, HouseholdBook book, String name) {
        String said = message.folded();
        var report = FeatureResult.of(HouseholdCodes.HOUSEHOLD_REPORT);
        if (BY_MEMBER.matcher(said).matches()) {
            var totals = book.byPayer(HouseholdEntryKind.EXPENSE, e -> !e.getDay().isBefore(message.today().withDayOfMonth(1)));
            return Optional.of(report.with(ResultFields.BY, "member")
                    .say(totals.isEmpty() ? HouseholdMessages.NONE_THIS_MONTH.formatted(name)
                    : HouseholdMessages.BY_MEMBER.formatted(name, HouseholdView.people(totals))));
        }
        if (CONTRIBUTIONS.matcher(said).matches()) {
            var totals = book.byPayer(HouseholdEntryKind.CONTRIBUTION, e -> true);
            return Optional.of(report.with(ResultFields.FIELD, "contribution")
                    .say(totals.isEmpty() ? HouseholdMessages.NO_CONTRIBUTION.formatted(name)
                    : HouseholdMessages.CONTRIBUTIONS.formatted(name, HouseholdView.people(totals))));
        }
        if (SETTLE.matcher(said).matches()) return Optional.of(FeatureResult.of(HouseholdCodes.HOUSEHOLD_SETTLE).say(HouseholdView.settle(book)));
        var last = book.entries().isEmpty() ? null : book.entries().getLast();
        if (LATEST.matcher(said).matches()) return Optional.of(report.with(ResultFields.FIELD, "latest")
                .say(last == null ? HouseholdMessages.NOTHING : latest(last)));
        if (AUTHOR.matcher(said).matches()) return Optional.of(report.with(ResultFields.FIELD, "author")
                .say(last == null ? HouseholdMessages.NOTHING
                : HouseholdMessages.AUTHOR.formatted(HouseholdView.label(last), money(last.getAmount()), last.getAuthor())));
        Matcher latest = PERSON_LATEST.matcher(said);
        if (latest.matches() && PersonNames.person(message.original(latest, 1))) {
            String who = message.original(latest, 1);
            var theirs = book.entries().stream().filter(e -> ChatLanguage.fold(e.getPayer()).equals(ChatLanguage.fold(who))).toList();
            return Optional.of(report.with(ResultFields.PERSON, who).with(ResultFields.FIELD, "latest")
                    .say(theirs.isEmpty() ? HouseholdMessages.PERSON_NONE.formatted(who, name) : latest(theirs.getLast())));
        }
        Matcher person = PERSON_SPENT.matcher(said);
        if (!person.matches() || !PersonNames.person(message.original(person, 1))) return Optional.empty();
        String who = message.original(person, 1);
        var theirs = book.entries().stream().filter(e -> ChatLanguage.fold(e.getPayer()).equals(ChatLanguage.fold(who))).toList();
        return Optional.of(report.with(ResultFields.PERSON, who)
                .say(theirs.isEmpty() ? HouseholdMessages.PERSON_NONE.formatted(who, name)
                : HouseholdMessages.PERSON.formatted(who, name, HouseholdView.entries(theirs, false))));
    }

    private static String latest(HouseholdEntry entry) {
        return HouseholdMessages.LATEST.formatted(HouseholdView.label(entry), money(entry.getAmount()), entry.getAuthor(),
                HouseholdView.day(entry), entry.getPayer().equals(entry.getAuthor()) ? ""
                : HouseholdMessages.PAID_BY.formatted(entry.getPayer()));
    }
}
