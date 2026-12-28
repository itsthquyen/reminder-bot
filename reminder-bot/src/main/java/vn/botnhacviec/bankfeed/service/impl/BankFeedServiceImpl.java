package vn.botnhacviec.bankfeed.service.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.bankfeed.constants.BankFeedConstants;
import vn.botnhacviec.bankfeed.constants.BankFeedMessages;
import vn.botnhacviec.bankfeed.constants.FeedEventState;
import vn.botnhacviec.bankfeed.domain.BankFeedConnection;
import vn.botnhacviec.bankfeed.domain.BankFeedEvent;
import vn.botnhacviec.bankfeed.dto.NewConnection;
import vn.botnhacviec.bankfeed.repository.BankFeedConnectionRepository;
import vn.botnhacviec.bankfeed.repository.BankFeedEventRepository;
import vn.botnhacviec.bankfeed.service.BankFeedService;
import vn.botnhacviec.bankfeed.utils.BankFeedView;
import vn.botnhacviec.bankstatement.service.StatementImportService;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.config.AppProperties;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.ledger.repository.LedgerEntryRepository;
import vn.botnhacviec.user.repository.AppUserRepository;
import vn.botnhacviec.wallet.service.WalletService;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;

@Service
@Transactional
public class BankFeedServiceImpl implements BankFeedService {

    private static final String HASH = "SHA-256";
    private static final int SECRET_BYTES = 24;
    private static final String TOKEN = "{token}";

    private final BankFeedConnectionRepository connections;
    private final BankFeedEventRepository events;
    private final LedgerEntryRepository entries;
    private final StatementImportService statements;
    private final WalletService wallets;
    private final UserNotificationService notifications;
    private final AppUserRepository users;
    private final CryptoService crypto;
    private final TimeProvider time;
    private final String baseUrl;
    private final boolean enabled;
    private final SecureRandom random = new SecureRandom();

    public BankFeedServiceImpl(BankFeedConnectionRepository connections, BankFeedEventRepository events, LedgerEntryRepository entries,
            StatementImportService statements, WalletService wallets,
                               UserNotificationService notifications, AppUserRepository users, CryptoService crypto, TimeProvider time,
                                       AppProperties props, @Value("${app.bank-feed.enabled:false}") boolean enabled) {
        this.connections = connections;
        this.events = events;
        this.entries = entries;
        this.statements = statements;
        this.wallets = wallets;
        this.notifications = notifications;
        this.users = users;
        this.crypto = crypto;
        this.time = time;
        this.baseUrl = props.baseUrl();
        this.enabled = enabled;
    }

    @Override
    public boolean enabled() {
        return enabled;
    }

    private String secret() {
        byte[] bytes = new byte[SECRET_BYTES];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance(HASH).digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    // ------------------------------------------------------------------ nối

    @Override
    public NewConnection connect(long userId, String bank) {
        String token = secret();
        String key = secret();
        connections.save(new BankFeedConnection(userId, bank, hash(token), key, time.now().getEpochSecond()));
        return new NewConnection(baseUrl + BankFeedConstants.PATH.replace(TOKEN, token), key);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BankFeedConnection> connections(long userId) {
        return connections.findByUserIdAndActiveTrueOrderByIdDesc(userId);
    }

    @Override
    public void change(BankFeedConnection connection, Consumer<BankFeedConnection> change) {
        change.accept(connection);
        connections.save(connection);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BankFeedConnection> byToken(String token) {
        return connections.findByTokenHashAndActiveTrue(hash(token));
    }

    // ------------------------------------------------------------------ nhận giao dịch

    @Override
    public boolean receive(BankFeedConnection connection, String providerEventId, long amount, boolean outgoing, String content, LocalDate day) {
        if (events.existsByConnectionIdAndProviderEventId(connection.getId(), providerEventId)) return false;
        change(connection, c -> c.setLastEventAt(time.now().getEpochSecond()));
        String text = content.length() > BankFeedConstants.MAX_CONTENT ? content.substring(0, BankFeedConstants.MAX_CONTENT) : content;
        var event = new BankFeedEvent(connection.getId(), providerEventId, amount, outgoing, text, day);
        if (!connection.getDirection().wants(outgoing) || amount < connection.getMinAmount()) {
            event.setState(FeedEventState.SKIPPED);
            events.save(event);
            return true;
        }
        events.saveAndFlush(event);
        int hour = users.findById(connection.getUserId()).map(u -> time.nowIn(u.zone()).getHour()).orElse(BankFeedConstants.NIGHT_UNTIL);
        boolean night = connection.isQuiet() && (hour >= BankFeedConstants.NIGHT_FROM || hour < BankFeedConstants.NIGHT_UNTIL);
        if (!night) tell(connection, event);
        return true;
    }

    private void tell(BankFeedConnection connection, BankFeedEvent event) {
        event.setNotified(true);
        events.save(event);
        notifications.send(connection.getUserId(), BankFeedView.ask(connection, event, category(connection.getUserId(), event)),
                FeatureKind.BANK_FEED, BankFeedConstants.EVENT_STEP, event.getId().toString());
    }

    @Override
    public int tellNight() {
        Map<Long, List<BankFeedEvent>> waiting = events.findByStateAndNotifiedFalse(FeedEventState.PENDING).stream()
                .collect(Collectors.groupingBy(BankFeedEvent::getConnectionId));
        int told = 0;
        for (var group : waiting.entrySet()) {
            var connection = connections.findById(group.getKey()).orElseThrow();
            int hour = users.findById(connection.getUserId()).map(u -> time.nowIn(u.zone()).getHour()).orElse(0);
            if (hour < BankFeedConstants.NIGHT_UNTIL || hour >= BankFeedConstants.NIGHT_FROM) continue;
            group.getValue().forEach(e -> e.setNotified(true));
            events.saveAll(group.getValue());
            if (group.getValue().size() == 1) tell(connection, group.getValue().getFirst());
            else notifications.send(connection.getUserId(),
                    OutgoingMessage.of(BankFeedMessages.MORNING.formatted(group.getValue().size(), BankFeedView.lines(group.getValue()))),
                    FeatureKind.BANK_FEED, BankFeedConstants.EVENT_STEP, group.getValue().getLast().getId().toString());
            told++;
        }
        return told;
    }

    // ------------------------------------------------------------------ duyệt

    @Override
    @Transactional(readOnly = true)
    public BankFeedConnection connection(BankFeedEvent event) {
        return connections.findById(event.getConnectionId()).orElseThrow();
    }

    /** Chỉ trả giao dịch của chính người này. */
    @Override
    @Transactional(readOnly = true)
    public Optional<BankFeedEvent> event(long userId, long id) {
        return events.findById(id).filter(e -> connection(e).getUserId() == userId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BankFeedEvent> pending(long userId) {
        var ids = connections(userId).stream().map(BankFeedConnection::getId).toList();
        return ids.isEmpty() ? List.of() : events.findByConnectionIdInOrderByIdDesc(ids).stream().filter(e -> e.getState() == FeedEventState.PENDING).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public String category(long userId, BankFeedEvent event) {
        return event.isOutgoing() ? statements.suggest(userId, event.getContent()) : null;
    }

    @Override
    public void accept(long userId, BankFeedEvent event, long amount, String label, String category) {
        long entry = entries.insert(userId, event.getDay(), amount, crypto.encryptText(label), !event.isOutgoing(), category, wallets.primary(userId));
        changeEvent(event, e -> {
            e.setState(FeedEventState.DONE);
            e.setEntryId(entry);
        });
    }

    @Override
    public void changeEvent(BankFeedEvent event, Consumer<BankFeedEvent> change) {
        change.accept(event);
        events.save(event);
    }
}
