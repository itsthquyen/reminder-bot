package vn.botnhacviec.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.conversation.Replies;
import vn.botnhacviec.reminder.Reminder;
import vn.botnhacviec.reminder.ReminderService;
import vn.botnhacviec.user.AppUser;
import vn.botnhacviec.user.AppUserRepository;
import vn.botnhacviec.user.ChannelAccount;
import vn.botnhacviec.user.ChannelAccountRepository;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * Gửi tóm tắt việc trong ngày vào giờ người dùng chọn (mặc định 07:00). Chạy mỗi phút.
 * Chỉ gửi khi hôm đó có việc; mỗi ngày tối đa một lần.
 */
@Component
public class DailyDigestJob {

    private static final Logger log = LoggerFactory.getLogger(DailyDigestJob.class);
    /** Nếu server tắt đúng giờ tóm tắt, vẫn gửi bù trong vòng 30 phút. */
    private static final int WINDOW_MINUTES = 30;

    private final AppUserRepository users;
    private final ChannelAccountRepository accounts;
    private final ReminderService reminders;
    private final ChannelRegistry channels;
    private final TimeProvider time;
    private final TransactionTemplate tx;
    private final vn.botnhacviec.web.AccountGuard guard;

    public DailyDigestJob(AppUserRepository users, ChannelAccountRepository accounts, ReminderService reminders,
                          ChannelRegistry channels, TimeProvider time, TransactionTemplate tx, vn.botnhacviec.web.AccountGuard guard) {
        this.guard=guard;
        this.users = users;
        this.accounts = accounts;
        this.reminders = reminders;
        this.channels = channels;
        this.time = time;
        this.tx = tx;
    }

    public int run() {
        int sent = 0;
        Instant now = time.now();
        for (AppUser u : users.findByDigestTimeIsNotNull()) {
            try {
                if (process(u, now)) {
                    sent++;
                }
            } catch (RuntimeException e) {
                log.error("Lỗi gửi tóm tắt cho người dùng {}", u.getId(), e);
            }
        }
        return sent;
    }

    private boolean process(AppUser u, Instant now) {
        if (guard.suspended(u.getId())) return false;
        LocalDateTime local = time.nowIn(u.zone());
        LocalDate today = local.toLocalDate();
        LocalTime at = u.getDigestTime();
        long late = Duration.between(at, local.toLocalTime().withSecond(0).withNano(0)).toMinutes();
        if (today.equals(u.getLastDigestOn()) || late < 0 || late >= WINDOW_MINUTES) {
            return false;
        }
        // Đánh dấu trước để không gửi trùng nếu gửi lỗi giữa chừng
        tx.executeWithoutResult(s -> users.findById(u.getId()).ifPresent(x -> x.setLastDigestOn(today)));

        List<Reminder> items = reminders.today(u);
        if (items.isEmpty()) {
            return false;
        }
        for (ChannelAccount acc : accounts.findByUserIdOrderByPrimaryDescIdAsc(u.getId())) {
            Optional<ChannelAdapter> adapter = channels.get(acc.getChannel());
            if (adapter.isPresent() && adapter.get().canSendNow(acc, now)) {
                try {
                    adapter.get().send(acc.getExternalChatId(), guard.chatLocked(acc.getId())
                            ? vn.botnhacviec.channel.OutgoingMessage.of("🔒 Bạn có việc hôm nay. Xem trong /dangnhap.")
                            : Replies.digest(items, u.zone(), today));
                    return true;
                } catch (RuntimeException e) {
                    log.warn("Gửi tóm tắt qua {} lỗi: {}", acc.getChannel(), e.getMessage());
                }
            }
        }
        return false;
    }
}
