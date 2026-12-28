package vn.botnhacviec.aihelp.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.aihelp.constants.AiHelpCodes;
import vn.botnhacviec.aihelp.constants.AiHelpMessages;
import vn.botnhacviec.aihelp.constants.AiHelpWords;
import vn.botnhacviec.aihelp.dto.Suggestion;
import vn.botnhacviec.aihelp.service.PhraseGuesser;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.service.WhenReader;
import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.feature.utils.PersonNames;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.regex.Matcher;

import static vn.botnhacviec.aihelp.constants.HardPhrasePatterns.*;
import static vn.botnhacviec.language.utils.SpendingText.money;

/** Đoán bằng mẫu câu, miễn phí và không gửi gì ra ngoài. */
@Service("ruleGuesser")
public class RuleGuesserImpl implements PhraseGuesser {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d/M");

    private final WhenReader when;

    public RuleGuesserImpl(WhenReader when) {
        this.when = when;
    }

    @Override
    public Optional<Suggestion> guess(FeatureMessage message) {
        if (message.question() || NOT_REAL.matcher(message.folded()).matches()) return Optional.empty();
        return debts(message).or(() -> spending(message)).or(() -> plans(message));
    }

    private static Optional<Suggestion> expense(FeatureMessage message, String label, String amount, LocalDate day) {
        var value = MoneyWordsReader.first(amount);
        if (value.isEmpty()) return Optional.empty();
        String what = label == null || label.isBlank() ? AiHelpMessages.ANYTHING : label;
        String command = day == null ? AiHelpMessages.EXPENSE.formatted(what, money(value.getAsLong()))
                : AiHelpMessages.EXPENSE_ON.formatted(DAY.format(day), what, money(value.getAsLong()));
        return Optional.of(Suggestion.of(AiHelpCodes.EXPENSE_ADD, command).with("amount", value.getAsLong()).with("date", day));
    }

    private Optional<Suggestion> spending(FeatureMessage message) {
        String said = message.folded();
        Matcher forgot = FORGOT_TO_LOG.matcher(said);
        if (forgot.matches()) return expense(message, message.original(forgot, 2), message.original(forgot, 3), forgot.group(1) == null
                || forgot.group(1).endsWith(AiHelpWords.NAY) || forgot.group(1).endsWith(AiHelpWords.SANG) ? null
                : message.today().minusDays(forgot.group(1).endsWith(AiHelpWords.KIA) ? 2 : 1));
        Matcher each = EACH_PAID.matcher(said);
        if (each.matches()) return expense(message, message.original(each, 3), message.original(each, 2), null);
        Matcher eaten = EATEN_BY.matcher(said);
        if (eaten.matches()) return expense(message, message.original(eaten, 1), message.original(eaten, 2), null);
        Matcher gone = GONE.matcher(said);
        return gone.matches() ? expense(message, message.original(gone, 2), message.original(gone, 1), null) : Optional.empty();
    }

    private Optional<Suggestion> debts(FeatureMessage message) {
        String said = message.folded();
        Matcher paid = PAID_FOR.matcher(said);
        if (paid.matches()) {
            var amount = MoneyWordsReader.first(message.original(paid, 2));
            if (amount.isPresent()) return Optional.of(Suggestion.of(AiHelpCodes.DEBT_ADD,
                    AiHelpMessages.LEND.formatted(message.original(paid, 1), money(amount.getAsLong())))
                    .with("person", message.original(paid, 1)).with("amount", amount.getAsLong()));
        }
        Matcher half = PAID_HALF.matcher(said);
        if (half.matches() && PersonNames.person(message.original(half, 1))) {
            var amount = MoneyWordsReader.first(message.original(half, 2));
            if (amount.isPresent()) return Optional.of(Suggestion.of(AiHelpCodes.DEBT_PAY,
                    AiHelpMessages.REPAY.formatted(message.original(half, 1), money(amount.getAsLong() / 2)))
                    .with("person", message.original(half, 1)));
        }
        Matcher will = WILL_PAY.matcher(said);
        if (!will.matches() || !PersonNames.person(message.original(will, 1))) return Optional.empty();
        var amount = MoneyWordsReader.first(message.original(will, 3));
        var day = when.date(message.original(will, 2), message.now());
        return amount.isEmpty() ? Optional.empty() : day.map(d ->
                Suggestion.of(AiHelpCodes.DEBT_DUE, AiHelpMessages.REMIND_DEBT.formatted(DAY.format(d), message.original(will, 1),
                money(amount.getAsLong()))).with("person", message.original(will, 1)).with("date", d));
    }

    private Optional<Suggestion> plans(FeatureMessage message) {
        String said = message.folded();
        Matcher afraid = AFRAID_TO_FORGET.matcher(said);
        if (afraid.matches()) {
            String at = message.original(afraid, 1);
            var time = when.time(at, message.now());
            var day = when.date(at, message.now()).orElse(null);
            if (time.isPresent()) return Optional.of(Suggestion.of(AiHelpCodes.REMINDER_ADD,
                    AiHelpMessages.REMIND.formatted(VnFormat.time(time.get()) + (day == null ? "" : " " + DAY.format(day)),
                    message.original(afraid, 2))).with("time", time.get()).with("date", day));
        }
        Matcher anything = ANYTHING_ON.matcher(said);
        if (anything.matches()) return when.date(message.original(anything, 1), message.now())
                .map(d -> Suggestion.of(AiHelpCodes.AGENDA_QUERY, AiHelpMessages.AGENDA.formatted(DAY.format(d))).with("date", d));
        return MONEY_VANISHES.matcher(said).matches() ? Optional.of(Suggestion.of(AiHelpCodes.REPORT_TOTAL, AiHelpMessages.REPORT)) : Optional.empty();
    }
}
