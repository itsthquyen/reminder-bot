package vn.botnhacviec.bankfeed.service.impl;

import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;
import vn.botnhacviec.autoledger.service.AutoLedgerService;
import vn.botnhacviec.bankfeed.constants.BankAlertPatterns;
import vn.botnhacviec.bankfeed.constants.BankFeedConstants;
import vn.botnhacviec.bankfeed.constants.BankFeedMessages;
import vn.botnhacviec.bankfeed.constants.FeedChannel;
import vn.botnhacviec.bankfeed.constants.PhoneFeedConstants;
import vn.botnhacviec.bankfeed.domain.BankFeedConnection;
import vn.botnhacviec.bankfeed.dto.BankAlert;
import vn.botnhacviec.bankfeed.dto.BankTransaction;
import vn.botnhacviec.bankfeed.dto.PhoneNotice;
import vn.botnhacviec.bankfeed.service.BankFeedService;
import vn.botnhacviec.bankfeed.service.BankIntakeService;
import vn.botnhacviec.bankfeed.service.PhoneInbox;
import vn.botnhacviec.bankfeed.utils.AlertTraceReader;
import vn.botnhacviec.bankfeed.utils.BankAlertParser;
import vn.botnhacviec.bankfeed.utils.BankFeedView;
import vn.botnhacviec.bankfeed.utils.PhoneNoticeReader;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TimeUnits;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.user.repository.AppUserRepository;

import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PhoneInboxImpl implements PhoneInbox {

    private final BankFeedService feed;
    private final BankIntakeService intake;
    private final AutoLedgerService ledger;
    private final UserNotificationService notifications;
    private final AppUserRepository users;
    private final TimeProvider time;
    private final ObjectMapper json;
    /** Giờ nhận của các tin gần đây, theo từng nơi nối. */
    private final Map<Long, Deque<Long>> arrivals = new ConcurrentHashMap<>();

    public PhoneInboxImpl(BankFeedService feed, BankIntakeService intake, AutoLedgerService ledger, UserNotificationService notifications,
            AppUserRepository users, TimeProvider time, ObjectMapper json) {
        this.feed = feed;
        this.intake = intake;
        this.ledger = ledger;
        this.notifications = notifications;
        this.users = users;
        this.time = time;
        this.json = json;
    }

    @Override
    public Outcome receive(String token, String contentType, byte[] body) {
        // Bấm chạy thử macro thì phần chữ thường rỗng: vẫn là dấu hiệu đã nối đúng
        byte[] content = body == null ? new byte[0] : body;
        if (content.length > BankFeedConstants.MAX_BODY) return Outcome.TOO_LONG;
        var found = feed.byToken(token).filter(c -> c.getChannel() == FeedChannel.PHONE);
        if (found.isEmpty()) return Outcome.REFUSED;
        var connection = found.get();
        if (tooMany(connection.getId())) return Outcome.TOO_MANY;
        boolean first = connection.getLastEventAt() == null;
        PhoneNotice notice = PhoneNoticeReader.read(content, contentType, json);
        // Mã OTP không được giữ lại ở bất cứ đâu, kể cả nhật ký
        boolean secret = BankAlertPatterns.SECRET.matcher(ChatLanguage.fold(notice.text())).find();
        var alert = secret ? Optional.<BankAlert>empty() : read(connection, notice);
        if (first) greet(connection);
        if (alert.isPresent()) intake.receive(connection, new BankTransaction(UUID.randomUUID().toString(), alert.get().amount(), alert.get().outgoing(),
                alert.get().content(), alert.get().day(), AlertTraceReader.read(notice.text())));
        else if (!secret && !first && BankAlertParser.looksLike(notice.text())) sayUnread(connection);
        return Outcome.ACCEPTED;
    }

    private boolean tooMany(long connectionId) {
        long now = time.now().getEpochSecond();
        var times = arrivals.computeIfAbsent(connectionId, k -> new ArrayDeque<>());
        synchronized (times) {
            while (!times.isEmpty() && times.peekFirst() <= now - TimeUnits.SECONDS_PER_HOUR) times.removeFirst();
            if (times.size() >= BankFeedConstants.PHONE_PER_HOUR) return true;
            times.addLast(now);
            return false;
        }
    }

    private Optional<BankAlert> read(BankFeedConnection connection, PhoneNotice notice) {
        LocalDate today = today(connection);
        if (notice.amount() == null) return BankAlertParser.readNotice(notice.text(), today);
        // iPhone báo một lần chạm thẻ: có sẵn số tiền và nơi bán
        var vnd = PhoneFeedConstants.VND.matcher(PhoneFeedConstants.SPACES.matcher(TextNormalizer.nfc(notice.amount())).replaceAll(" ").strip());
        if (!vnd.matches()) return Optional.empty();
        long amount = Long.parseLong(BankAlertPatterns.NOT_DIGITS.matcher(vnd.group(1)).replaceAll(""));
        return Optional.of(new BankAlert(amount, true, notice.merchant() == null ? "" : notice.merchant(), today));
    }

    private LocalDate today(BankFeedConnection connection) {
        return time.nowIn(users.findById(connection.getUserId()).orElseThrow().zone()).toLocalDate();
    }

    /** Tin đầu tiên tới nơi: báo để người dùng biết đã cài đúng. */
    private void greet(BankFeedConnection connection) {
        feed.change(connection, c -> c.setLastEventAt(time.now().getEpochSecond()));
        boolean auto = ledger.bankOn(connection.getUserId());
        notifications.send(connection.getUserId(), BankFeedView.works(auto));
    }

    /** Mỗi ngày chỉ nói một lần, vì có ngân hàng gửi nhiều kiểu tin. */
    private void sayUnread(BankFeedConnection connection) {
        LocalDate today = today(connection);
        if (today.equals(connection.getUnreadOn())) return;
        feed.change(connection, c -> c.setUnreadOn(today));
        notifications.send(connection.getUserId(), OutgoingMessage.of(BankFeedMessages.UNREAD));
    }
}
