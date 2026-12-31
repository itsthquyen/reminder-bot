package vn.botnhacviec.briefing.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.briefing.constants.BriefingCodes;
import vn.botnhacviec.briefing.constants.BriefingLimits;
import vn.botnhacviec.briefing.constants.BriefingMessages;
import vn.botnhacviec.briefing.constants.MorningHours;
import vn.botnhacviec.briefing.service.BriefingService;
import vn.botnhacviec.briefing.service.MorningInfoService;
import vn.botnhacviec.briefing.service.MorningPart;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.domain.ChannelAccount;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.personalitem.constants.PersonalItemKind;
import vn.botnhacviec.personalitem.dto.PersonalItemOverview;
import vn.botnhacviec.personalitem.dto.PersonalItemView;
import vn.botnhacviec.personalitem.service.PersonalItemService;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.reminder.utils.ReminderReplies;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.repository.AppUserRepository;
import vn.botnhacviec.user.repository.ChannelAccountRepository;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class BriefingServiceImpl implements BriefingService {

    private static final Logger log = LoggerFactory.getLogger(BriefingServiceImpl.class);
    private static final int MAX_LENGTH = 4000;

    private final AppUserRepository users;
    private final ChannelAccountRepository accounts;
    private final ReminderService reminders;
    private final ChannelRegistry channels;
    private final TimeProvider time;
    private final TransactionTemplate tx;
    private final PersonalItemService organizer;
    private final AccountGuardService guard;
    private final MorningInfoService info;
    private final List<MorningPart> parts;

    public BriefingServiceImpl(AppUserRepository users, ChannelAccountRepository accounts, ReminderService reminders,
                          ChannelRegistry channels, TimeProvider time, TransactionTemplate tx, AccountGuardService guard,
                          PersonalItemService organizer, MorningInfoService info, List<MorningPart> parts) {
        this.info = info;
        this.parts = parts;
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
        if (!due(u, local)) return false;
        boolean evening = u.getBriefingMorning() != null && !local.toLocalTime().isBefore(LocalTime.NOON);
        // Lấy thời tiết, tin, giá trước khi vào giao dịch; nguồn lỗi thì gửi phần còn lại
        String extra = evening ? "" : info.text(u, parts.stream().noneMatch(p -> p.replacesNews(u.getId())));
        var news = evening ? Optional.<MorningPart.Held>empty() : hold(u, now);
        boolean sent = false;
        try {
            sent = send(u, now, extra, news);
        } finally {
            // Hỏng giữa chừng cũng phải trả lại, không thì bản gom của sáng đó mất luôn
            if (news.isPresent()) (sent ? news.get().onSent() : news.get().onFailed()).run();
        }
        return sent;
    }

    private boolean send(AppUser u, Instant now, String extra, Optional<MorningPart.Held> news) {
        LocalDateTime local = LocalDateTime.ofInstant(now, u.zone());
        LocalDate today = local.toLocalDate();
        boolean personal = u.getBriefingMorning() != null;
        boolean evening = personal && !local.toLocalTime().isBefore(LocalTime.NOON);
        List<Reminder> items = reminders.today(u);
        if (!personal && items.isEmpty() && extra.isEmpty() && news.isEmpty()) return false;
        OutgoingMessage message = join(personal ? briefing(organizer.view(u.getId()), items, u, evening)
                : ReminderReplies.digest(items, u.zone(), today), extra);
        OutgoingMessage locked = items.isEmpty() && !extra.isEmpty() ? OutgoingMessage.of(extra)
                // Chỉ có tin nóng thì chào thôi, đừng báo là có việc
                : items.isEmpty() && !personal ? OutgoingMessage.of(BriefingMessages.CHAO_BUOI_SANG)
                : join(OutgoingMessage.of(BriefingMessages.BAN_CO_VIEC_HOM_NAY), extra);
        // Kiểm tra lại dưới khóa để hai tiến trình không cùng gửi một khung giờ.
        boolean claimed = Boolean.TRUE.equals(tx.execute(s -> users.findLockedById(u.getId()).map(current -> {
            if (!due(current, local) || personal != (current.getBriefingMorning() != null)
                    || !current.zone().equals(u.zone())) return false;
            if (evening) current.setLastEveningOn(today);
            else current.setLastDigestOn(today);
            return true;
        }).orElse(false)));
        return claimed && deliver(u, now, together(message, news), together(locked, news));
    }

    /** Bản gom tin nóng sáng nay, nếu người này theo dõi tin và giờ tin sáng còn gần giờ bản gom. */
    private Optional<MorningPart.Held> hold(AppUser u, Instant now) {
        if (!MorningHours.carriesNews(u.getBriefingMorning() != null ? u.getBriefingMorning() : u.getDigestTime())) return Optional.empty();
        return parts.stream().map(p -> p.hold(u, now)).flatMap(Optional::stream).findFirst();
    }

    /** Một tin nếu vừa, dài quá thì bản gom thành tin thứ hai chứ không cắt bớt. */
    private static List<OutgoingMessage> together(OutgoingMessage base, Optional<MorningPart.Held> news) {
        if (news.isEmpty()) return List.of(base);
        OutgoingMessage part = news.get().message();
        String text = base.text() + "\n\n" + part.text();
        return text.length() > MAX_LENGTH ? List.of(base, part) : List.of(new OutgoingMessage(text, part.buttons()).withLinks(part.links()));
    }

    private boolean deliver(AppUser u, Instant now, List<OutgoingMessage> messages, List<OutgoingMessage> locked) {
        for (ChannelAccount acc : accounts.findByUserIdOrderByPrimaryDescIdAsc(u.getId())) {
            Optional<ChannelAdapter> adapter = channels.get(acc.getChannel());
            if (adapter.isPresent() && adapter.get().canSendNow(acc, now)) {
                try {
                    for (var message : guard.chatLocked(acc.getId()) ? locked : messages) adapter.get().send(acc.getExternalChatId(), message);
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
        return late >= 0 && late < MorningHours.WINDOW_MINUTES;
    }

    private static OutgoingMessage join(OutgoingMessage base, String extra) {
        if (extra.isEmpty()) return base;
        String text = base.text() + "\n\n" + extra;
        return OutgoingMessage.of(text.length() > MAX_LENGTH ? text.substring(0, MAX_LENGTH - 1) + "…" : text);
    }

    /** Một dòng trong bản tin, null nếu hôm nay chưa cần nói tới mục này. */
    private static String line(PersonalItemView i, LocalDate today) {
        var due = i.due();
        return switch (i.kind()) {
            case PersonalItemKind.BILL -> !i.logged() && due != null && !due.isAfter(today)
                    ? BriefingMessages.MONEY_LINE.formatted(i.title(),
                            String.format(Locale.GERMANY, BriefingMessages.AMOUNT_SUFFIX, i.amount()),
                            (due.isBefore(today) ? BriefingMessages.QUA_HAN : BriefingMessages.DEN_HAN_HOM_NAY)) : null;
            case PersonalItemKind.CONTACT -> due != null && !due.isAfter(today.plusDays(BriefingLimits.CONTACT_DAYS_AHEAD))
                    ? BriefingMessages.SINH_NHAT.formatted(i.title(), (due.equals(today) ? BriefingMessages.HOM_NAY :
                        BriefingMessages.SAU_NGAY.formatted(ChronoUnit.DAYS.between(today, due)))) : null;
            case PersonalItemKind.TASK -> !BriefingCodes.DONE.equals(i.stage()) && due != null && !due.isAfter(today)
                    ? BriefingMessages.TASK_LINE.formatted(i.title(),
                            (due.isBefore(today) ? BriefingMessages.QUA_HAN : BriefingMessages.HAN_HOM_NAY)) : null;
            case PersonalItemKind.HABIT -> BriefingMessages.CHUOI_NGAY.formatted(i.title(), i.streak(),
                    (i.logged() ? BriefingMessages.DA_XONG : BriefingMessages.CHUA_DANH_DAU));
            default -> null;
        };
    }

    private OutgoingMessage briefing(PersonalItemOverview view, List<Reminder> reminders, AppUser user, boolean evening) {
        var today = view.today();
        var lines = new StringBuilder(evening ? BriefingMessages.TONG_KET_HOM_NAY : BriefingMessages.CHAO_BUOI_SANG);
        if (evening) {
            String alerts = organizer.budgetAlerts(user.getId(),today);
            if (!alerts.isEmpty()) lines.append("\n").append(alerts);
        }
        var linked = new HashSet<Long>();
        for (var i : view.items()) {
            String line = line(i, today);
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
        if (lines.length() > BriefingLimits.MAX_LENGTH)
            return OutgoingMessage.of(BriefingMessages.XEM_THEM_TREN_WEB.formatted(lines.substring(0, BriefingLimits.CUT_LENGTH)));
        return OutgoingMessage.of(lines.toString());
    }
}
