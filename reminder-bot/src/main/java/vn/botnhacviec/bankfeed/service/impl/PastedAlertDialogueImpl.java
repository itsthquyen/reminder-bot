package vn.botnhacviec.bankfeed.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.bankfeed.constants.BankFeedCodes;
import vn.botnhacviec.bankfeed.constants.BankFeedConstants;
import vn.botnhacviec.bankfeed.constants.BankFeedMessages;
import vn.botnhacviec.bankfeed.dto.BankAlert;
import vn.botnhacviec.bankfeed.service.PastedAlertDialogue;
import vn.botnhacviec.bankfeed.utils.BankAlertParser;
import vn.botnhacviec.bankstatement.service.StatementImportService;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ItemWordPatterns;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureRouterService;
import vn.botnhacviec.ledger.repository.LedgerEntryRepository;
import vn.botnhacviec.wallet.service.WalletService;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

import static vn.botnhacviec.bankfeed.constants.BankFeedPatterns.ACCEPT;
import static vn.botnhacviec.bankfeed.constants.BankFeedPatterns.SKIP;
import static vn.botnhacviec.language.utils.SpendingText.money;

@Service
@Transactional
public class PastedAlertDialogueImpl implements PastedAlertDialogue {

    private static final String BUTTON = FeatureRouterService.BUTTON_PREFIX + FeatureKind.BANK_FEED.key() + ":";
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM");

    private final LedgerEntryRepository entries;
    private final StatementImportService statements;
    private final WalletService wallets;
    private final CryptoService crypto;
    private final FeatureContextService contexts;

    public PastedAlertDialogueImpl(LedgerEntryRepository entries, StatementImportService statements, WalletService wallets,
            CryptoService crypto, FeatureContextService contexts) {
        this.entries = entries;
        this.statements = statements;
        this.wallets = wallets;
        this.crypto = crypto;
        this.contexts = contexts;
    }

    @Override
    public Optional<FeatureResult> read(FeatureMessage message) {
        return BankAlertParser.read(message.raw(), message.today()).map(alert -> ask(message, alert));
    }

    private FeatureResult ask(FeatureMessage message, BankAlert alert) {
        contexts.open(message.accountId(), FeatureKind.BANK_FEED, BankFeedConstants.ALERT_STEP, alert.pack());
        String text = BankFeedMessages.ALERT.formatted(direction(alert), money(alert.amount()), DAY.format(alert.day()), alert.content()
                .isEmpty() ? "" : BankFeedMessages.ALERT_CONTENT.formatted(alert.content()));
        return FeatureResult.of(BankFeedCodes.BANK_ALERT).with(ResultFields.AMOUNT, alert.amount())
                .with(ResultFields.DIRECTION, alert.outgoing() ? "out" : "in")
                .say(text, List.of(List.of(new Button(BankFeedMessages.ALERT_YES.formatted(direction(alert)), BUTTON
                        + BankFeedConstants.ALERT_YES), new Button(BankFeedMessages.SKIP_BUTTON, BUTTON + BankFeedConstants.ALERT_NO))));
    }

    private static String direction(BankAlert alert) {
        return alert.outgoing() ? BankFeedMessages.OUT : BankFeedMessages.INCOME;
    }

    @Override
    public Optional<FeatureResult> answer(FeatureMessage message, FeatureContext context) {
        if (!context.at(BankFeedConstants.ALERT_STEP)) return Optional.empty();
        String said = message.folded();
        if (ACCEPT.matcher(said).matches() || ItemWordPatterns.YES.matcher(said).matches()) return Optional.of(decide(message, context, true));
        return SKIP.matcher(said).matches() || ItemWordPatterns.NO.matcher(said).matches() ? Optional.of(decide(message, context, false)) : Optional.empty();
    }

    @Override
    public Optional<FeatureResult> press(FeatureMessage message, boolean yes) {
        return contexts.current(message.accountId()).filter(c -> c.kind() == FeatureKind.BANK_FEED && c.at(BankFeedConstants.ALERT_STEP))
                .map(c -> decide(message, c, yes));
    }

    private FeatureResult decide(FeatureMessage message, FeatureContext context, boolean yes) {
        contexts.close(message.accountId());
        var alert = BankAlert.unpack(context.value());
        if (!yes) return FeatureResult.of(BankFeedCodes.NONE).say(BankFeedMessages.SKIPPED.formatted(money(alert.amount())));
        String label = alert.content().isEmpty() ? BankFeedMessages.ALERT_LABEL : alert.content();
        String category = alert.outgoing() ? statements.suggest(message.userId(), label) : null;
        entries.insert(message.userId(), alert.day(), alert.amount(), crypto.encryptText(label), !alert.outgoing(), category,
                wallets.primary(message.userId()));
        return FeatureResult.of(alert.outgoing() ? BankFeedCodes.EXPENSE_ADD : BankFeedCodes.INCOME_ADD).with(ResultFields.AMOUNT, alert.amount())
                .say(BankFeedMessages.ACCEPTED.formatted(direction(alert), money(alert.amount()), label, category == null ? ""
                        : BankFeedMessages.IN_CATEGORY.formatted(category)));
    }
}
