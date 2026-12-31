package vn.botnhacviec.bankfeed.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.autoledger.service.AutoLedgerService;
import vn.botnhacviec.bankfeed.constants.BankFeedCodes;
import vn.botnhacviec.bankfeed.constants.BankFeedConstants;
import vn.botnhacviec.bankfeed.constants.BankFeedMessages;
import vn.botnhacviec.bankfeed.constants.FeedChannel;
import vn.botnhacviec.bankfeed.constants.FeedDirection;
import vn.botnhacviec.bankfeed.constants.FeedEventState;
import vn.botnhacviec.bankfeed.domain.BankFeedConnection;
import vn.botnhacviec.bankfeed.service.BankEventDialogue;
import vn.botnhacviec.bankfeed.service.BankFeedService;
import vn.botnhacviec.bankfeed.service.PhoneSetupService;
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
    private final PhoneSetupService phones;
    private final BankEventDialogue eventTalk;
    private final PastedAlertDialogue pasted;
    private final AutoLedgerService ledger;
    private final FeatureContextService contexts;

    public BankFeedHandlerImpl(BankFeedService feed, PhoneSetupService phones, BankEventDialogue eventTalk, PastedAlertDialogue pasted,
            AutoLedgerService ledger, FeatureContextService contexts) {
        this.feed = feed;
        this.phones = phones;
        this.eventTalk = eventTalk;
        this.pasted = pasted;
        this.ledger = ledger;
        this.contexts = contexts;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.BANK_FEED;
    }

    @Override
    public Optional<FeatureResult> press(FeatureMessage message, String data) {
        switch (data) {
            case BankFeedConstants.ALERT_YES, BankFeedConstants.ALERT_NO -> {
                return pasted.press(message, data.equals(BankFeedConstants.ALERT_YES));
            }
            case BankFeedConstants.ANDROID, BankFeedConstants.IPHONE, BankFeedConstants.SEPAY -> {
                return Optional.of(connect(message, data));
            }
            case BankFeedConstants.AUTO_KEEP_GUIDE -> {
                return Optional.of(FeatureResult.command(BankFeedMessages.AUTO_COMMAND));
            }
            case BankFeedConstants.AUTO_ON, BankFeedConstants.AUTO_OFF -> {
                return Optional.of(turnAuto(message, data.equals(BankFeedConstants.AUTO_ON)));
            }
            default -> {
                return review(message, data);
            }
        }
    }

    private Optional<FeatureResult> review(FeatureMessage message, String data) {
        var event = feed.event(message.userId(), Long.parseLong(data.substring(1))).filter(e -> e.getState() == FeedEventState.PENDING);
        return event.map(e -> data.startsWith(BankFeedView.SKIP) ? eventTalk.skip(message, e)
                : eventTalk.accept(message, e, feed.category(message.userId(), e)));
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        String said = message.folded();
        var alert = pasted.read(message);
        if (alert.isPresent()) return alert;
        if (CONNECT_ANY.matcher(said).matches() || CONNECT_PHONE.matcher(said).matches()) return Optional.of(choose(message, null));
        if (CONNECT.matcher(said).matches()) return Bank.in(said).map(b -> choose(message, b));
        if (AUTO_ON.matcher(said).matches()) return Optional.of(turnAuto(message, true));
        if (AUTO_OFF.matcher(said).matches()) return Optional.of(turnAuto(message, false));
        if (feed.connections(message.userId()).isEmpty()) return Optional.empty();
        if (NEW_ADDRESS.matcher(said).matches()) return Optional.of(newAddress(message));
        if (DISCONNECT.matcher(said).matches()) return settings(message);
        if (PENDING.matcher(said).matches()) return eventTalk.answer(message, new FeatureContext(kind(), BankFeedConstants.CONNECT_STEP, ""));
        return STATUS.matcher(said).matches() ? Optional.of(status(message)) : Optional.empty();
    }

    // ------------------------------------------------------------------ nối

    /** Nối bằng cách nào thì để người dùng chọn. bank null là chưa nói ngân hàng nào. */
    private FeatureResult choose(FeatureMessage message, Bank bank) {
        contexts.open(message.accountId(), kind(), BankFeedConstants.CONNECT_STEP, bank == null ? "" : bank.label());
        var result = FeatureResult.of(BankFeedCodes.BANK_CONNECT).with(ResultFields.BANK, bank == null ? null : bank.label());
        if (!feed.phoneEnabled() && !feed.enabled()) return result.say(BankFeedMessages.DISABLED);
        String intro = BankFeedMessages.CHOOSE.formatted(bank == null ? BankFeedMessages.CHOOSE_ANY : bank.label());
        return result.say(BankFeedView.choose(intro, feed.phoneEnabled(), feed.enabled()));
    }

    private FeatureResult connect(FeatureMessage message, String way) {
        var result = FeatureResult.of(BankFeedCodes.BANK_CONNECT);
        long userId = message.userId();
        if (way.equals(BankFeedConstants.SEPAY)) {
            if (!feed.enabled()) return result.say(BankFeedMessages.DISABLED);
            String bank = contexts.current(message.accountId()).filter(c -> c.kind() == kind() && c.at(BankFeedConstants.CONNECT_STEP))
                    .map(FeatureContext::value).filter(v -> !v.isEmpty()).orElse(BankFeedMessages.SOME_BANK);
            var made = feed.connect(userId, bank, FeedChannel.SEPAY);
            return result.say(BankFeedMessages.CONNECT.formatted(bank, made.url(), made.secret()));
        }
        if (!feed.phoneEnabled()) return result.say(BankFeedMessages.DISABLED);
        String address = phones.newAddress(userId);
        boolean android = way.equals(BankFeedConstants.ANDROID);
        return result.say(BankFeedView.phoneGuide(android, android && phones.sendMacro(userId, address), address, ledger.bankOn(userId)));
    }

    /** Địa chỉ cũ bị lộ, hoặc đổi điện thoại. */
    private FeatureResult newAddress(FeatureMessage message) {
        feed.revokePhones(message.userId());
        contexts.open(message.accountId(), kind(), BankFeedConstants.CONNECT_STEP, "");
        return FeatureResult.of(BankFeedCodes.BANK_CONNECT).say(BankFeedView.choose(BankFeedMessages.ADDRESS_REVOKED, true, false));
    }

    private FeatureResult turnAuto(FeatureMessage message, boolean on) {
        ledger.turnBank(message.userId(), on);
        var result = FeatureResult.of(BankFeedCodes.BANK_AUTO_SET).with(ResultFields.ON, on);
        if (!on) return result.say(BankFeedMessages.AUTO_IS_OFF);
        if (!feed.connections(message.userId()).isEmpty()) return result.say(BankFeedMessages.AUTO_IS_ON.formatted(""));
        contexts.open(message.accountId(), kind(), BankFeedConstants.CONNECT_STEP, "");
        return result.say(BankFeedView.choose(BankFeedMessages.AUTO_IS_ON.formatted(BankFeedMessages.AUTO_NOT_CONNECTED), feed.phoneEnabled(), feed.enabled()));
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
        String lines = all.stream().map(c -> BankFeedMessages.STATUS_LINE.formatted(c.getBank(), c.getLastEventAt() == null ? silent(c)
                : BankFeedMessages.LAST_EVENT.formatted(VnFormat.when(LocalDateTime.ofInstant(Instant.ofEpochSecond(c.getLastEventAt()),
                        zone), message.today())))).collect(Collectors.joining());
        String auto = BankFeedMessages.STATUS_AUTO.formatted(ledger.bankOn(message.userId()) ? BankFeedMessages.IS_ON : BankFeedMessages.IS_OFF);
        return FeatureResult.of(BankFeedCodes.BANK_STATUS)
                .say(all.isEmpty() ? BankFeedMessages.NOT_CONNECTED : BankFeedMessages.STATUS.formatted(lines) + auto);
    }

    private static String silent(BankFeedConnection connection) {
        return connection.getChannel() == FeedChannel.PHONE ? BankFeedMessages.PHONE_NO_EVENT : BankFeedMessages.NO_EVENT;
    }

    // ------------------------------------------------------------------ cài đặt

    private FeatureResult all(FeatureMessage message, Consumer<BankFeedConnection> change, FeatureResult result) {
        var mine = feed.connections(message.userId());
        mine.forEach(c -> feed.change(c, change));
        return mine.isEmpty() ? result.say(result.reply().text() + BankFeedMessages.NOT_CONNECTED_YET) : result;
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
        if (AUTO.matcher(said).matches()) return Optional.of(FeatureResult.ask(BankFeedMessages.AUTO_ASK)
                .say(BankFeedMessages.AUTO_ASK, BankFeedView.autoChoice()));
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
        return MORE.matcher(said).matches() ? Bank.in(said).map(b -> choose(message, b)) : Optional.empty();
    }

    private Optional<FeatureResult> confirmDisconnect(FeatureMessage message) {
        boolean yes = ItemWordPatterns.YES.matcher(message.folded()).matches();
        if (!yes && !ItemWordPatterns.NO.matcher(message.folded()).matches()) return Optional.empty();
        contexts.open(message.accountId(), kind(), BankFeedConstants.CONNECT_STEP, "");
        if (!yes) return Optional.of(FeatureResult.of(BankFeedCodes.NONE).say(BankFeedMessages.KEPT));
        return Optional.of(all(message, c -> c.setActive(false), FeatureResult.of(BankFeedCodes.BANK_DISCONNECT).say(BankFeedMessages.DISCONNECTED)));
    }
}
