package vn.botnhacviec.bankfeed.service.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.bankfeed.constants.BankFeedConstants;
import vn.botnhacviec.bankfeed.constants.FeedChannel;
import vn.botnhacviec.bankfeed.constants.FeedEventState;
import vn.botnhacviec.bankfeed.domain.BankFeedConnection;
import vn.botnhacviec.bankfeed.domain.BankFeedEvent;
import vn.botnhacviec.bankfeed.dto.NewConnection;
import vn.botnhacviec.bankfeed.repository.BankFeedConnectionRepository;
import vn.botnhacviec.bankfeed.repository.BankFeedEventRepository;
import vn.botnhacviec.bankfeed.service.BankFeedService;
import vn.botnhacviec.bankfeed.utils.BankFeedView;
import vn.botnhacviec.bankstatement.service.StatementImportService;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.config.AppProperties;
import vn.botnhacviec.ledger.repository.LedgerEntryRepository;
import vn.botnhacviec.wallet.service.WalletService;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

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
    private final BudgetService budgets;
    private final CryptoService crypto;
    private final TimeProvider time;
    private final String baseUrl;
    private final boolean enabled;
    private final boolean phoneEnabled;
    private final SecureRandom random = new SecureRandom();

    public BankFeedServiceImpl(BankFeedConnectionRepository connections, BankFeedEventRepository events, LedgerEntryRepository entries,
            StatementImportService statements, WalletService wallets, BudgetService budgets, CryptoService crypto, TimeProvider time,
            AppProperties props, @Value("${app.bank-feed.enabled:false}") boolean enabled,
            @Value("${app.bank-feed.phone-enabled:true}") boolean phoneEnabled) {
        this.connections = connections;
        this.events = events;
        this.entries = entries;
        this.statements = statements;
        this.wallets = wallets;
        this.budgets = budgets;
        this.crypto = crypto;
        this.time = time;
        this.baseUrl = props.baseUrl();
        this.enabled = enabled;
        this.phoneEnabled = phoneEnabled;
    }

    @Override
    public boolean enabled() {
        return enabled;
    }

    @Override
    public boolean phoneEnabled() {
        return phoneEnabled;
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
    public NewConnection connect(long userId, String bank, FeedChannel channel) {
        connections.findByUserIdAndActiveTrueOrderByIdDesc(userId).stream()
                .filter(c -> channel == FeedChannel.PHONE && c.getChannel() == channel && c.getLastEventAt() == null).forEach(this::stop);
        String token = secret();
        String key = secret();
        connections.save(new BankFeedConnection(userId, bank, channel, hash(token), key, time.now().getEpochSecond()));
        return new NewConnection(channel == FeedChannel.PHONE ? phoneAddress(token) : baseUrl + BankFeedConstants.PATH.replace(TOKEN, token), key);
    }

    @Override
    public String phoneAddress(String token) {
        return baseUrl + BankFeedConstants.PHONE_PATH.replace(TOKEN, token);
    }

    private void stop(BankFeedConnection connection) {
        change(connection, c -> c.setActive(false));
    }

    @Override
    public int revokePhones(long userId) {
        var phones = connections.findByUserIdAndActiveTrueOrderByIdDesc(userId).stream().filter(c -> c.getChannel() == FeedChannel.PHONE).toList();
        phones.forEach(this::stop);
        return phones.size();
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
        if (!event.isOutgoing()) return null;
        // Nhóm người dùng đã chọn cho tên này thắng danh sách người bán có sẵn
        String learned = budgets.category(userId, BankFeedView.label(event));
        return learned != null ? learned : statements.suggest(userId, event.getContent());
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
