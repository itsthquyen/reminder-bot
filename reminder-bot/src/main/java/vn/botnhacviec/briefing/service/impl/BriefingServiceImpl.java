package vn.botnhacviec.briefing.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.account.service.AccountGuardService;
import vn.botnhacviec.briefing.constants.BriefingMessages;
import vn.botnhacviec.briefing.service.BriefingService;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.conversation.utils.ReplyBuilder;
import vn.botnhacviec.daily.service.DailyInfoService;
import vn.botnhacviec.personalitem.constants.PersonalItemKind;
import vn.botnhacviec.personalitem.dto.PersonalItemOverview;
import vn.botnhacviec.personalitem.service.PersonalItemService;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.domain.ChannelAccount;
import vn.botnhacviec.user.repository.AppUserRepository;
import vn.botnhacviec.user.repository.ChannelAccountRepository;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class BriefingServiceImpl implements BriefingService {

    private static final Logger log = LoggerFactory.getLogger(BriefingServiceImpl.class);
    /** Nếu server tắt đúng giờ tóm tắt, vẫn gửi bù trong vòng 30 phút. */
    private static final int WINDOW_MINUTES = 30;

    private final AppUserRepository users;
    private final ChannelAccountRepository accounts;
    private final ReminderService reminders;
    private final ChannelRegistry channels;
    private final TimeProvider time;
    private final TransactionTemplate tx;
    private final PersonalItemService organizer;
    private final AccountGuardService guard;
    private final DailyInfoService dailyInfo;

    public BriefingServiceImpl(AppUserRepository users, ChannelAccountRepository accounts, ReminderService reminders,
                          ChannelRegistry channels, TimeProvider time, TransactionTemplate tx, AccountGuardService guard,
                          PersonalItemService organizer, DailyInfoService dailyInfo) {
        this.dailyInfo = dailyInfo;
        this.organizer = organizer;
        this.guard=guard;
        this.users = users;
        this.accounts = accounts;
        this.reminders = reminders;
        this.channels = channels;
        this.time = time;
        this.tx = tx;
    }

    @Override
    public int run() {
        int sent = 0;
        Instant now = time.now();
        for (AppUser u : users.findByDigestTimeIsNotNullOrBriefingMorningIsNotNull()) {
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
        if (!due(u, local)) return false;
        boolean personal = u.getBriefingMorning() != null;
        boolean evening = personal && !local.toLocalTime().isBefore(LocalTime.NOON);
        List<Reminder> items = reminders.today(u);
        if (!personal && items.isEmpty()) return false;
        OutgoingMessage message = personal
                ? withDailyInfo(briefing(organizer.view(u.getId()), items, u, evening), u, evening)
                : ReplyBuilder.digest(items, u.zone(), today);
        // Kiểm tra lại dưới khóa để hai tiến trình không cùng gửi một khung giờ.
        boolean claimed = Boolean.TRUE.equals(tx.execute(s -> users.findLockedById(u.getId()).map(current -> {
            if (!due(current, local) || personal != (current.getBriefingMorning() != null)
                    || !current.zone().equals(u.zone())) return false;
            if (evening) current.setLastEveningOn(today);
            else current.setLastDigestOn(today);
            return true;
        }).orElse(false)));
        if (!claimed) return false;
        for (ChannelAccount acc : accounts.findByUserIdOrderByPrimaryDescIdAsc(u.getId())) {
            Optional<ChannelAdapter> adapter = channels.get(acc.getChannel());
            if (adapter.isPresent() && adapter.get().canSendNow(acc, now)) {
                try {
                    adapter.get().send(acc.getExternalChatId(), guard.chatLocked(acc.getId())
                            ? OutgoingMessage.of(BriefingMessages.BAN_CO_VIEC_HOM_NAY)
                            : message);
                    return true;
                } catch (RuntimeException e) {
                    log.warn("Gửi tóm tắt qua {} lỗi: {}", acc.getChannel(), e.getMessage());
                }
            }
        }
        return false;
    }

    private boolean due(AppUser u, LocalDateTime local) {
        LocalTime now = local.toLocalTime();
        boolean personal = u.getBriefingMorning() != null;
        if (personal && u.isQuiet(now)) return false;
        boolean evening = personal && !now.isBefore(LocalTime.NOON);
        LocalTime at = evening ? u.getBriefingEvening() : personal ? u.getBriefingMorning() : u.getDigestTime();
        if (at == null || local.toLocalDate().equals(evening ? u.getLastEveningOn() : u.getLastDigestOn())) return false;
        long late = Duration.between(at, now.withSecond(0).withNano(0)).toMinutes();
        return late >= 0 && late < WINDOW_MINUTES;
    }

    /** Bản sáng kèm thời tiết và tin. Lấy trước khi vào giao dịch; nguồn lỗi thì gửi bản tin như cũ. */
    private OutgoingMessage withDailyInfo(OutgoingMessage base, AppUser user, boolean evening) {
        if (evening) return base;
        String extra = dailyInfo.morning(user.getId(), user.zone());
        if (extra.isEmpty()) return base;
        String text = base.text() + "\n\n" + extra;
        return OutgoingMessage.of(text.length() > 4000 ? text.substring(0, 3999) + "…" : text);
    }

    private OutgoingMessage briefing(PersonalItemOverview view, List<Reminder> reminders, AppUser user, boolean evening) {
        var today = view.today();
        var lines = new StringBuilder(evening ? BriefingMessages.TONG_KET_HOM_NAY : BriefingMessages.CHAO_BUOI_SANG);
        if (evening) {
            String alerts = organizer.budgetAlerts(user.getId(),today);
            if (!alerts.isEmpty()) lines.append("\n").append(alerts);
        }
        var linked = new java.util.HashSet<Long>();
        for (var i : view.items()) {
            var due = i.due();
            String line = switch (i.kind()) {
                case PersonalItemKind.BILL -> !i.logged() && due != null && !due.isAfter(today)
                        ? BriefingMessages.BRIEFING_TEXT_2.formatted(i.title(), String.format(Locale.GERMANY, BriefingMessages.BRIEFING_TEXT, i.amount()), (due.isBefore(today) ? BriefingMessages.QUA_HAN : BriefingMessages.DEN_HAN_HOM_NAY)) : null;
                case PersonalItemKind.CONTACT -> due != null && !due.isAfter(today.plusDays(7))
                        ? BriefingMessages.SINH_NHAT.formatted(i.title(), (due.equals(today) ? BriefingMessages.HOM_NAY :
                            BriefingMessages.SAU_NGAY.formatted(ChronoUnit.DAYS.between(today, due)))) : null;
                case PersonalItemKind.TASK -> !"DONE".equals(i.stage()) && due != null && !due.isAfter(today)
                        ? BriefingMessages.BRIEFING_TEXT_3.formatted(i.title(), (due.isBefore(today) ? BriefingMessages.QUA_HAN : BriefingMessages.HAN_HOM_NAY)) : null;
                case PersonalItemKind.HABIT -> BriefingMessages.CHUOI_NGAY.formatted(i.title(), i.streak(), (i.logged() ? BriefingMessages.DA_XONG : BriefingMessages.CHUA_DANH_DAU));
                default -> null;
            };
            if (line != null) {
                lines.append("\n").append(line);
                if (i.reminder() != null) linked.add(i.reminder());
            }
        }
        for (var r : reminders) {
            if (!linked.contains(r.getId())) lines.append("\n⏰ ")
                    .append(r.getEventAt().atZone(user.zone()).toLocalTime().withNano(0).withSecond(0))
                    .append(" — ").append(r.getContent());
        }
        if (lines.indexOf("\n") < 0) lines.append(BriefingMessages.KHONG_CO_VIEC_CAN_NHAC);
        if (lines.length() > 3700) return OutgoingMessage.of(BriefingMessages.XEM_THEM_TREN_WEB.formatted(lines.substring(0, 3650)));
        return OutgoingMessage.of(lines.toString());
    }
}
