package vn.botnhacviec.bankfeed.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.autoledger.dto.AutoDraft;
import vn.botnhacviec.autoledger.service.AutoLedgerService;
import vn.botnhacviec.bankfeed.constants.BankFeedConstants;
import vn.botnhacviec.bankfeed.constants.BankFeedMessages;
import vn.botnhacviec.bankfeed.constants.BankFeedPatterns;
import vn.botnhacviec.bankfeed.constants.FeedChannel;
import vn.botnhacviec.bankfeed.constants.FeedEventState;
import vn.botnhacviec.bankfeed.domain.BankFeedConnection;
import vn.botnhacviec.bankfeed.domain.BankFeedEvent;
import vn.botnhacviec.bankfeed.dto.BankTransaction;
import vn.botnhacviec.bankfeed.repository.BankFeedConnectionRepository;
import vn.botnhacviec.bankfeed.repository.BankFeedEventRepository;
import vn.botnhacviec.bankfeed.service.BankFeedService;
import vn.botnhacviec.bankfeed.service.BankIntakeService;
import vn.botnhacviec.bankfeed.utils.BankFeedView;
import vn.botnhacviec.bankstatement.constants.StatementRowKind;
import vn.botnhacviec.bankstatement.utils.MerchantReader;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.ledger.service.FinancePolicyService;
import vn.botnhacviec.user.repository.AppUserRepository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional
public class BankIntakeServiceImpl implements BankIntakeService {

    private final BankFeedConnectionRepository connections;
    private final BankFeedEventRepository events;
    private final BankFeedService feed;
    private final AutoLedgerService ledger;
    private final FinancePolicyService policy;
    private final AccountGuardService guard;
    private final UserNotificationService notifications;
    private final AppUserRepository users;
    private final TimeProvider time;

    public BankIntakeServiceImpl(BankFeedConnectionRepository connections, BankFeedEventRepository events, BankFeedService feed, AutoLedgerService ledger,
            FinancePolicyService policy, AccountGuardService guard, UserNotificationService notifications, AppUserRepository users, TimeProvider time) {
        this.connections = connections;
        this.events = events;
        this.feed = feed;
        this.ledger = ledger;
        this.policy = policy;
        this.guard = guard;
        this.notifications = notifications;
        this.users = users;
        this.time = time;
    }

    @Override
    public boolean receive(BankFeedConnection connection, BankTransaction t) {
        long userId = connection.getUserId();
        // SMS và thông báo của cùng một giao dịch thường tới trong cùng một giây: xét lần lượt
        guard.lockRow(userId);
        long now = time.now().getEpochSecond();
        var mine = feed.connections(userId);
        var recent = recent(mine, now);
        if (events.existsByConnectionIdAndProviderEventId(connection.getId(), t.id()) || repeated(connection, mine, recent, t, now)) return false;
        feed.change(connection, c -> c.setLastEventAt(now));
        String text = t.content().length() > BankFeedConstants.MAX_CONTENT ? t.content().substring(0, BankFeedConstants.MAX_CONTENT) : t.content();
        var event = new BankFeedEvent(connection.getId(), t, text, now);
        boolean wanted = connection.getDirection().wants(t.outgoing()) && t.amount() >= connection.getMinAmount();
        if (!wanted) event.setState(FeedEventState.SKIPPED);
        events.saveAndFlush(event);
        if (ledger.bankOn(userId) && policy.writable(userId)) settle(connection, event, recent, now);
        else if (wanted && !night(connection, connection.isQuiet())) tell(connection, event);
        return true;
    }

    private List<BankFeedEvent> recent(List<BankFeedConnection> mine, long now) {
        var ids = mine.stream().map(BankFeedConnection::getId).toList();
        return ids.isEmpty() ? List.of() : events.findByConnectionIdInAndReceivedAtGreaterThanEqualOrderByIdDesc(ids, now - BankFeedConstants.PAIR_SECONDS);
    }

    /** SePay có mã riêng cho từng giao dịch. Chỉ khi có tin từ điện thoại thì một giao dịch mới có thể được báo hai lần. */
    private static boolean repeated(BankFeedConnection from, List<BankFeedConnection> mine, List<BankFeedEvent> recent, BankTransaction t, long now) {
        var phones = mine.stream().filter(c -> c.getChannel() == FeedChannel.PHONE).map(BankFeedConnection::getId).collect(Collectors.toSet());
        return recent.stream().filter(e -> phones.contains(from.getId()) || phones.contains(e.getConnectionId()))
                .filter(e -> e.getAmount() == t.amount() && e.isOutgoing() == t.outgoing() && e.getDay().equals(t.day()))
                .anyMatch(e -> t.trace().repeats(e.getTrace(), now - e.getReceivedAt()));
    }

    // ------------------------------------------------------------------ tự ghi

    /** Chắc thì ghi, tiền chỉ chuyển chỗ thì không tính là chi, còn lại để tellWaiting hỏi. */
    private void settle(BankFeedConnection connection, BankFeedEvent event, List<BankFeedEvent> recent, long now) {
        long userId = connection.getUserId();
        if (MerchantReader.kind(event.getContent(), event.isOutgoing()) == StatementRowKind.OWN_TRANSFER) {
            feed.changeEvent(event, e -> e.setState(FeedEventState.MOVED));
            return;
        }
        var other = otherSide(connection, event, recent, now);
        if (other.isPresent()) {
            if (other.get().getEntryId() != null) ledger.withdraw(userId, other.get().getEntryId());
            feed.changeEvent(other.get(), e -> {
                e.setState(FeedEventState.MOVED);
                e.setEntryId(null);
                // Để bảng buổi tối nói lại vì sao khoản đã ghi lại biến mất
                e.setNotified(false);
            });
            feed.changeEvent(event, e -> e.setState(FeedEventState.MOVED));
            return;
        }
        if (event.getState() != FeedEventState.PENDING || !clear(event)) return;
        String category = feed.category(userId, event);
        var draft = new AutoDraft(event.getDay(), event.getAmount(), !event.isOutgoing(),
                refund(event) ? BankFeedMessages.REFUND_LABEL + " " + BankFeedView.entryLabel(connection, event) : BankFeedView.entryLabel(connection, event),
                category, BankFeedView.bank(connection, event));
        boolean bigAndUnclear = event.isOutgoing() && category == null && event.getAmount() >= BankFeedConstants.BIG_UNCLEAR;
        if (bigAndUnclear && !ledger.knows(userId, draft)) return;
        long entry = ledger.write(userId, draft);
        feed.changeEvent(event, e -> {
            e.setState(FeedEventState.DONE);
            e.setEntryId(entry);
            e.setNotified(true);
        });
    }

    /** Vế kia của một lần chuyển giữa hai tài khoản của cùng một người. Mỗi nơi nối SePay là một tài khoản; điện thoại thì xem trong tin. */
    private Optional<BankFeedEvent> otherSide(BankFeedConnection from, BankFeedEvent event, List<BankFeedEvent> recent, long now) {
        return recent.stream().filter(e -> e.getAmount() == event.getAmount() && e.isOutgoing() != event.isOutgoing())
                .filter(e -> e.getState() != FeedEventState.MOVED && now - e.getReceivedAt() <= BankFeedConstants.PAIR_SECONDS)
                .filter(e -> event.getTrace().otherAccount(e.getTrace()) || !e.getConnectionId().equals(from.getId())
                        && from.getChannel() == FeedChannel.SEPAY && feed.connection(e).getChannel() == FeedChannel.SEPAY).findFirst();
    }

    /** Tiền ra thì ghi được, trừ khi nội dung nói tới vay nợ. Tiền vào chỉ ghi khi rõ là lương, lãi hoặc hoàn tiền. */
    private static boolean clear(BankFeedEvent event) {
        String said = ChatLanguage.fold(event.getContent());
        if (event.isOutgoing()) return !BankFeedPatterns.ABOUT_DEBT.matcher(said).find();
        return refund(event) || BankFeedPatterns.CLEAR_INCOME.matcher(said).find();
    }

    private static boolean refund(BankFeedEvent event) {
        return MerchantReader.kind(event.getContent(), event.isOutgoing()) == StatementRowKind.REFUND;
    }

    // ------------------------------------------------------------------ hỏi

    private boolean night(BankFeedConnection connection, boolean quiet) {
        int hour = users.findById(connection.getUserId()).map(u -> time.nowIn(u.zone()).getHour()).orElse(BankFeedConstants.NIGHT_UNTIL);
        return quiet && (hour >= BankFeedConstants.NIGHT_FROM || hour < BankFeedConstants.NIGHT_UNTIL);
    }

    private void tell(BankFeedConnection connection, BankFeedEvent event) {
        feed.changeEvent(event, e -> e.setNotified(true));
        notifications.send(connection.getUserId(), BankFeedView.ask(connection, event, feed.category(connection.getUserId(), event)),
                FeatureKind.BANK_FEED, BankFeedConstants.EVENT_STEP, event.getId().toString());
    }

    @Override
    public int tellWaiting() {
        long ready = time.now().getEpochSecond() - BankFeedConstants.ASK_AFTER_SECONDS;
        Map<Long, List<BankFeedEvent>> waiting = events.findByStateAndNotifiedFalse(FeedEventState.PENDING).stream()
                .filter(e -> e.getReceivedAt() == null || e.getReceivedAt() <= ready).collect(Collectors.groupingBy(BankFeedEvent::getConnectionId));
        int told = 0;
        for (var group : waiting.entrySet()) {
            var connection = connections.findById(group.getKey()).orElseThrow();
            if (night(connection, true)) continue;
            var asked = group.getValue();
            if (asked.size() == 1) tell(connection, asked.getFirst());
            else {
                asked.forEach(e -> e.setNotified(true));
                events.saveAll(asked);
                notifications.send(connection.getUserId(), OutgoingMessage.of(BankFeedMessages.MORNING.formatted(asked.size(), BankFeedView.lines(asked))),
                        FeatureKind.BANK_FEED, BankFeedConstants.EVENT_STEP, asked.getLast().getId().toString());
            }
            told++;
        }
        return told;
    }
}
