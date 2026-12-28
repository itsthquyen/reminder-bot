package vn.botnhacviec.bankfeed.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.bankfeed.constants.BankFeedCodes;
import vn.botnhacviec.bankfeed.constants.BankFeedConstants;
import vn.botnhacviec.bankfeed.constants.BankFeedMessages;
import vn.botnhacviec.bankfeed.constants.FeedDirection;
import vn.botnhacviec.bankfeed.constants.FeedEventState;
import vn.botnhacviec.bankfeed.domain.BankFeedConnection;
import vn.botnhacviec.bankfeed.service.BankEventDialogue;
import vn.botnhacviec.bankfeed.service.BankFeedService;
import vn.botnhacviec.bankfeed.service.PastedAlertDialogue;
import vn.botnhacviec.bankfeed.utils.BankFeedView;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ItemWordPatterns;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.transferqr.constants.Bank;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

import static vn.botnhacviec.bankfeed.constants.BankFeedPatterns.*;
import static vn.botnhacviec.language.utils.SpendingText.money;

/** “Nối ngân hàng Vietcombank”, cài đặt và hỏi đáp quanh việc tự nhận giao dịch. */
@Service
public class BankFeedHandlerImpl implements FeatureHandler {

    private final BankFeedService feed;
    private final BankEventDialogue eventTalk;
    private final PastedAlertDialogue pasted;
    private final FeatureContextService contexts;

    public BankFeedHandlerImpl(BankFeedService feed, BankEventDialogue eventTalk, PastedAlertDialogue pasted, FeatureContextService contexts) {
        this.feed = feed;
        this.eventTalk = eventTalk;
        this.pasted = pasted;
        this.contexts = contexts;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.BANK_FEED;
    }

    @Override
    public Optional<FeatureResult> press(FeatureMessage message, String data) {
        if (data.equals(BankFeedConstants.ALERT_YES)
                || data.equals(BankFeedConstants.ALERT_NO)) return pasted.press(message, data.equals(BankFeedConstants.ALERT_YES));
        var event = feed.event(message.userId(), Long.parseLong(data.substring(1))).filter(e -> e.getState() == FeedEventState.PENDING);
        return event.map(e -> data.startsWith(BankFeedView.SKIP) ? eventTalk.skip(message, e)
                : eventTalk.accept(message, e, feed.category(message.userId(), e)));
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        String said = message.folded();
        var alert = pasted.read(message);
        if (alert.isPresent()) return alert;
        if (CONNECT.matcher(said).matches()) return Bank.in(said).map(b -> connect(message, b));
        if (feed.connections(message.userId()).isEmpty()) return Optional.empty();
        if (PENDING.matcher(said).matches()) return eventTalk.answer(message, new FeatureContext(kind(), BankFeedConstants.CONNECT_STEP, ""));
        return STATUS.matcher(said).matches() ? Optional.of(status(message)) : Optional.empty();
    }

    private FeatureResult connect(FeatureMessage message, Bank bank) {
        contexts.open(message.accountId(), kind(), BankFeedConstants.CONNECT_STEP, "");
        var result = FeatureResult.of(BankFeedCodes.BANK_CONNECT).with(ResultFields.BANK, bank.label());
        if (!feed.enabled()) return result.say(BankFeedMessages.DISABLED.formatted(bank.label()));
        var made = feed.connect(message.userId(), bank.label());
        return result.say(BankFeedMessages.CONNECT.formatted(bank.label(), made.url(), made.secret()));
    }

    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        if (context.at(BankFeedConstants.ALERT_STEP)) return pasted.answer(message, context).or(() -> handle(message));
        if (context.at(BankFeedConstants.DISCONNECT_STEP)) {
            var answer = confirmDisconnect(message);
            if (answer.isPresent()) return answer;
        }
        if (PASSWORD.matcher(message.folded()).matches()) return Optional.of(FeatureResult.ask(BankFeedMessages.NEVER_PASSWORD));
        var known = handle(message).or(() -> help(message));
        if (known.isPresent()) return known;
        return context.at(BankFeedConstants.CONNECT_STEP) || context.at(BankFeedConstants.DISCONNECT_STEP) ? settings(message)
                : eventTalk.answer(message, context).or(() -> settings(message));
    }

    // ------------------------------------------------------------------ hỏi đáp

    private Optional<FeatureResult> help(FeatureMessage message) {
        String said = message.folded();
        var help = FeatureResult.of(BankFeedCodes.BANK_HELP);
        if (SAFE.matcher(said).matches()) return Optional.of(help.with(ResultFields.TOPIC, "privacy").say(BankFeedMessages.HELP_PRIVACY));
        if (NEEDS_PASSWORD.matcher(said).matches()) return Optional.of(help.with(ResultFields.TOPIC, "no_password").say(BankFeedMessages.HELP_NO_PASSWORD));
        if (PRICE.matcher(said).matches()) return Optional.of(help.with(ResultFields.TOPIC, "price").say(BankFeedMessages.HELP_PRICE));
        return READ_ONLY.matcher(said).matches() ? Optional.of(help.with(ResultFields.TOPIC, "read_only")
                .say(BankFeedMessages.HELP_READ_ONLY)) : Optional.empty();
    }

    private FeatureResult status(FeatureMessage message) {
        var all = feed.connections(message.userId());
        var zone = message.context().user().zone();
        String lines = all.stream().map(c -> BankFeedMessages.STATUS_LINE.formatted(c.getBank(), c.getLastEventAt() == null ? BankFeedMessages.NO_EVENT
                : BankFeedMessages.LAST_EVENT.formatted(VnFormat.when(LocalDateTime.ofInstant(Instant.ofEpochSecond(c.getLastEventAt()),
                        zone), message.today())))).collect(Collectors.joining());
        return FeatureResult.of(BankFeedCodes.BANK_STATUS).say(all.isEmpty() ? BankFeedMessages.NOT_CONNECTED : BankFeedMessages.STATUS.formatted(lines));
    }

    // ------------------------------------------------------------------ cài đặt

    private FeatureResult all(FeatureMessage message, Consumer<BankFeedConnection> change, FeatureResult result) {
        feed.connections(message.userId()).forEach(c -> feed.change(c, change));
        return result;
    }

    private Optional<FeatureResult> settings(FeatureMessage message) {
        String said = message.folded();
        var set = FeatureResult.of(BankFeedCodes.BANK_SET);
        if (ONLY_OUT.matcher(said).matches()) return Optional.of(all(message, c -> c.setDirection(FeedDirection.OUT),
                set.with(ResultFields.DIRECTION, "out").say(BankFeedMessages.DIRECTION_OUT)));
        if (ONLY_IN.matcher(said).matches()) return Optional.of(all(message, c -> c.setDirection(FeedDirection.IN),
                set.with(ResultFields.DIRECTION, "in").say(BankFeedMessages.DIRECTION_IN)));
        if (QUIET.matcher(said).matches()) return Optional.of(all(message, c -> c.setQuiet(true), set.with(ResultFields.QUIET, true)
                .say(BankFeedMessages.QUIET)));
        Matcher minimum = MINIMUM.matcher(said);
        if (minimum.matches()) {
            var least = MoneyWordsReader.first(message.original(minimum, 1));
            if (least.isPresent()) return Optional.of(all(message, c -> c.setMinAmount(least.getAsLong()),
                    set.with(ResultFields.MIN, least.getAsLong()).say(BankFeedMessages.MINIMUM.formatted(money(least.getAsLong())))));
        }
        if (STATUS.matcher(said).matches()) return Optional.of(status(message));
        if (AUTO.matcher(said).matches()) return Optional.of(FeatureResult.ask(BankFeedMessages.NEVER_AUTO));
        if (CANCEL.matcher(said).matches()) {
            contexts.close(message.accountId());
            return Optional.of(FeatureResult.of(BankFeedCodes.BANK_CANCEL).say(BankFeedMessages.CANCELLED));
        }
        if (DISCONNECT.matcher(said).matches()) {
            contexts.open(message.accountId(), kind(), BankFeedConstants.DISCONNECT_STEP, "");
            List<BankFeedConnection> all = feed.connections(message.userId());
            return Optional.of(FeatureResult.ask(all.isEmpty() ? BankFeedMessages.NOT_CONNECTED
                    : BankFeedMessages.ASK_DISCONNECT.formatted(all.stream().map(BankFeedConnection::getBank)
                    .collect(Collectors.joining(", ")))));
        }
        return MORE.matcher(said).matches() ? Bank.in(said).map(b -> connect(message, b)) : Optional.empty();
    }

    private Optional<FeatureResult> confirmDisconnect(FeatureMessage message) {
        boolean yes = ItemWordPatterns.YES.matcher(message.folded()).matches();
        if (!yes && !ItemWordPatterns.NO.matcher(message.folded()).matches()) return Optional.empty();
        contexts.open(message.accountId(), kind(), BankFeedConstants.CONNECT_STEP, "");
        if (!yes) return Optional.of(FeatureResult.of(BankFeedCodes.NONE).say(BankFeedMessages.KEPT));
        return Optional.of(all(message, c -> c.setActive(false), FeatureResult.of(BankFeedCodes.BANK_DISCONNECT).say(BankFeedMessages.DISCONNECTED)));
    }
}
