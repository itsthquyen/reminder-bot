package vn.botnhacviec.reminder;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.config.AppProperties;
import vn.botnhacviec.parser.ParseResult;
import vn.botnhacviec.parser.Recurrence;
import vn.botnhacviec.user.AppUser;
import vn.botnhacviec.user.UserService.UserContext;
import vn.botnhacviec.user.Workspace;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

/** Nghiệp vụ nhắc việc: tạo, liệt kê, xóa, sửa, hoãn, đánh dấu xong. Không biết gì về nền tảng chat. */
@Service
public class ReminderService {

    public static final int MAX_CONTENT = 500;
    private static final String DEFAULT_CONTENT = "Nhắc nhở";

    private final ReminderRepository reminders;
    private final TimeProvider time;
    private final AppProperties props;

    public ReminderService(ReminderRepository reminders, TimeProvider time, AppProperties props) {
        this.reminders = reminders;
        this.time = time;
        this.props = props;
    }

    // ------------------------------------------------------------------ tạo

    public sealed interface CreateOutcome {
        record Created(Reminder reminder, boolean fireAdjusted) implements CreateOutcome {
        }

        record LimitReached(String reason) implements CreateOutcome {
        }
    }

    @Transactional
    public CreateOutcome create(UserContext ctx, ParseResult parsed, String sourceText) {
        return create(ctx,parsed,sourceText,null);
    }

    @Transactional
    public CreateOutcome create(UserContext ctx,ParseResult parsed,String sourceText,Long debtId) {
        if (!parsed.ok()) {
            throw new IllegalArgumentException("ParseResult có lỗi: " + parsed.error());
        }
        Instant now = time.now();
        Optional<String> limit = checkLimits(ctx, parsed.recurrence() != null, now);
        if (limit.isPresent()) {
            return new CreateOutcome.LimitReached(limit.get());
        }
        ZoneId zone = ctx.user().zone();
        Instant event = parsed.eventAt().atZone(zone).toInstant();
        Integer beforeMin = parsed.remindBefore() == null ? null : (int) parsed.remindBefore().toMinutes();
        Instant fire = fireTime(event, beforeMin);
        boolean adjusted = false;
        if (fire.isBefore(now)) {
            fire = now; // "nhắc trước 2 ngày" nhưng việc chỉ còn 1 ngày → nhắc ngay
            adjusted = true;
        }
        Reminder r = new Reminder(ctx.personal().getId(), ctx.user().getId(),
                ctx.account() == null ? null : ctx.account().getId(),
                cleanContent(parsed.content()), truncate(sourceText, 1000), event, fire,
                parsed.recurrence(), beforeMin, now);
        r.setDebtId(debtId);
        return new CreateOutcome.Created(reminders.save(r), adjusted);
    }

    private Optional<String> checkLimits(UserContext ctx, boolean recurring, Instant now) {
        AppProperties.Billing b = props.billing();
        if (!b.enforceLimits() || ctx.personal().effectivePlan(now) != Workspace.Plan.FREE) {
            return Optional.empty();
        }
        Long uid = ctx.user().getId();
        if (reminders.countByUserIdAndStatus(uid, Reminder.Status.PENDING) >= b.freePendingReminders()) {
            return Optional.of("Gói miễn phí giữ tối đa " + b.freePendingReminders() + " nhắc đang chờ.");
        }
        if (recurring && reminders.countByUserIdAndStatusAndRecurrenceIsNotNull(uid, Reminder.Status.PENDING)
                >= b.freeRecurringReminders()) {
            return Optional.of("Gói miễn phí có tối đa " + b.freeRecurringReminders() + " nhắc lặp lại.");
        }
        return Optional.empty();
    }

    // ------------------------------------------------------------------ đọc

    /** Danh sách việc sắp tới, theo thứ tự thời gian. Số thứ tự hiển thị = vị trí trong danh sách + 1. */
    @Transactional(readOnly = true)
    public List<Reminder> upcoming(Long userId) {
        return reminders.findPersonal(userId, Reminder.Status.PENDING);
    }

    @Transactional(readOnly = true)
    public Optional<Reminder> byIndex(Long userId, int index) {
        List<Reminder> list = upcoming(userId);
        return index >= 1 && index <= list.size() ? Optional.of(list.get(index - 1)) : Optional.empty();
    }

    @Transactional(readOnly = true)
    public List<Reminder> today(AppUser user) {
        ZoneId zone = user.zone();
        LocalDateTime start = time.nowIn(zone).toLocalDate().atStartOfDay();
        return reminders.findInRange(user.getId(), Reminder.Status.PENDING,
                start.atZone(zone).toInstant(), start.plusDays(1).atZone(zone).toInstant());
    }

    // ------------------------------------------------------------------ thay đổi

    @Transactional
    public boolean cancelUnchanged(Long userId, java.util.Map<Long, Instant> versions) {
        // Khóa theo thứ tự cố định và kiểm tra toàn bộ trước khi đổi trạng thái.
        var targets = versions.keySet().stream().sorted()
                .map(id -> reminders.lockPersonal(id, userId))
                .flatMap(Optional::stream)
                .filter(r -> r.getStatus() == Reminder.Status.PENDING && r.getUpdatedAt().equals(versions.get(r.getId())))
                .toList();
        if (targets.isEmpty() || targets.size() != versions.size()) return false;
        targets.forEach(r -> r.setStatus(Reminder.Status.CANCELLED));
        return true;
    }

    @Transactional
    public Optional<Reminder> deleteByIndex(Long userId, int index) {
        Optional<Reminder> r = byIndex(userId, index).flatMap(x -> reminders.findById(x.getId()));
        r.ifPresent(x -> x.setStatus(Reminder.Status.CANCELLED));
        return r;
    }

    /**
     * Sửa nhắc số {@code index}: đổi thời gian theo câu mới; nếu câu mới có nội dung thì đổi luôn nội dung.
     */
    @Transactional
    public Optional<Reminder> edit(AppUser user, int index, ParseResult parsed) {
        Optional<Reminder> found = byIndex(user.getId(), index).flatMap(x -> reminders.findById(x.getId()));
        found.ifPresent(r -> apply(user, r, parsed));
        return found;
    }

    /** Sửa theo id (dùng cho web). Chỉ chủ của nhắc, và nhắc còn đang chờ. */
    @Transactional
    public Optional<Reminder> editUnchanged(AppUser user,long id,ParseResult parsed,Instant expected) {
        var found=reminders.lockPersonal(id,user.getId()).filter(r->r.getStatus()==Reminder.Status.PENDING &&
                r.getUpdatedAt().equals(expected));
        found.ifPresent(r->apply(user,r,parsed));
        return found;
    }

    /** Sửa đúng phần được nêu, phần để null giữ nguyên. setRule cho biết rule có được dùng không. */
    @Transactional
    public Optional<Reminder> change(AppUser user, long id, LocalDateTime at, Recurrence rule, boolean setRule, Integer before, String content) {
        var found = reminders.lockPersonal(id, user.getId()).filter(r -> r.getStatus() == Reminder.Status.PENDING);
        found.ifPresent(r -> {
            if (setRule) r.setRecurrence(rule);
            if (before != null) r.setRemindBeforeMinutes(before);
            if (content != null && !content.isBlank()) {
                r.setDebtId(null);
                r.setContent(cleanContent(content));
            }
            Instant event = at == null ? r.getEventAt() : at.atZone(user.zone()).toInstant();
            Instant fire = fireTime(event, r.getRemindBeforeMinutes());
            r.schedule(event, fire.isBefore(time.now()) ? time.now() : fire);
        });
        return found;
    }

    /** Tách một thứ trong tuần ra giờ riêng: lịch cũ giữ các thứ còn lại, thứ này thành một lịch mới. */
    @Transactional
    public Optional<CreateOutcome> splitDay(UserContext ctx, long id, java.time.DayOfWeek day, java.time.LocalTime at) {
        AppUser user = ctx.user();
        var r = reminders.lockPersonal(id, user.getId()).filter(x -> x.getStatus() == Reminder.Status.PENDING).orElse(null);
        Recurrence rule = r == null ? null : r.recurrenceRule();
        var days = rule == null ? java.util.Set.<java.time.DayOfWeek>of() : rule.freq() == Recurrence.Freq.DAILY && rule.slots().isEmpty()
                ? java.util.EnumSet.allOf(java.time.DayOfWeek.class) : rule.days();
        if (days.size() < 2 || !days.contains(day)) return Optional.empty();
        var alone = Recurrence.weekly(java.util.Set.of(day), at);
        var now = time.nowIn(user.zone());
        var created = create(ctx, new ParseResult(alone.nextAfter(now), alone,
                r.getRemindBeforeMinutes() == null ? null : Duration.ofMinutes(r.getRemindBeforeMinutes()), r.getContent(), false, null), r.getContent());
        if (created instanceof CreateOutcome.Created) {
            var rest = java.util.EnumSet.copyOf(days);
            rest.remove(day);
            var kept = Recurrence.weekly(rest, rule.time());
            change(user, id, kept.nextAfter(now), kept, true, null, null);
        }
        return Optional.of(created);
    }

    @Transactional
    public Optional<Reminder> editById(AppUser user, long id, ParseResult parsed) {
        Optional<Reminder> found = reminders.findById(id)
                .filter(r -> r.getUserId().equals(user.getId()) && r.getStatus() == Reminder.Status.PENDING);
        found.ifPresent(r -> apply(user, r, parsed));
        return found;
    }

    /** Nhắc của người dùng có thời điểm việc trong khoảng [from, to) — cho lịch. */
    @Transactional(readOnly = true)
    public List<Reminder> inRange(Long userId, Instant from, Instant to) {
        return reminders.findForCalendar(userId, from, to,
                List.of(Reminder.Status.PENDING, Reminder.Status.SENT, Reminder.Status.DONE), Reminder.Status.PENDING);
    }

    @Transactional
    public boolean changeOccurrence(AppUser user,long id,java.time.LocalDateTime next) {
        var r=reminders.lockPersonal(id,user.getId()).orElse(null);
        if(r==null || !r.isRecurring() || r.getStatus()!=Reminder.Status.PENDING ||
                !r.getEventAt().atZone(user.zone()).toLocalDate().equals(next.toLocalDate())) return false;
        Instant event=next.atZone(user.zone()).toInstant();
        Instant fire=fireTime(event,r.getRemindBeforeMinutes());
        if(!fire.isAfter(time.now())) return false;
        r.schedule(event,fire);
        return true;
    }

    private void apply(AppUser user, Reminder target, ParseResult parsed) {
        Optional<Reminder> found = Optional.of(target);
        found.ifPresent(r -> {
            ZoneId zone = user.zone();
            LocalDateTime eventLocal = parsed.eventAt();
            if (parsed.recurrence() != null) {
                r.setRecurrence(parsed.recurrence());
            } else if (r.isRecurring()) {
                // Giữ kiểu lặp, chỉ đổi giờ → tính lại lần kế tiếp theo giờ mới
                Recurrence old = r.recurrenceRule();
                Recurrence updated = old.changeTime(r.getEventAt().atZone(zone).toLocalTime(),eventLocal.toLocalTime());
                r.setRecurrence(updated);
                eventLocal = updated.nextAfter(time.nowIn(zone));
            }
            Instant event = eventLocal.atZone(zone).toInstant();
            Integer before = parsed.remindBefore() != null ? Integer.valueOf((int) parsed.remindBefore().toMinutes())
                    : r.getRemindBeforeMinutes();
            Instant fire = fireTime(event, before);
            Instant now = time.now();
            if (fire.isBefore(now)) {
                fire = now;
            }
            r.setRemindBeforeMinutes(before);
            if (parsed.content() != null && !parsed.content().isBlank()) {
                if(!r.getContent().equals(cleanContent(parsed.content()))) r.setDebtId(null);
                r.setContent(cleanContent(parsed.content()));
            }
            r.schedule(event, fire);
        });
    }

    /** Lịch của người dùng, kể cả lịch đã nhắc xong. */
    @Transactional(readOnly = true)
    public Optional<Reminder> any(Long userId, long id) {
        return reminders.findById(id).filter(r -> r.getUserId().equals(userId) && r.getStatus() != Reminder.Status.CANCELLED);
    }

    /** Nhắc lại việc vừa tới giờ vào lúc khác. Lịch lặp giữ nguyên, chỉ thêm một lời nhắc cho lần này. */
    @Transactional
    public Optional<Reminder> postpone(AppUser user, long id, LocalDateTime at) {
        var found = any(user.getId(), id);
        Instant when = at.atZone(user.zone()).toInstant();
        if (found.isEmpty() || !when.isAfter(time.now())) return Optional.empty();
        var r = found.get();
        if (r.isRecurring()) return Optional.of(reminders.save(new Reminder(r.getWorkspaceId(), r.getUserId(), r.getTargetAccountId(),
                r.getContent(), r.getSourceText(), when, when, null, null, time.now())));
        r.snooze(when);
        return Optional.of(r);
    }

    public enum Action { DONE, SNOOZE_10, SNOOZE_60, TOMORROW, CANCEL }

    public sealed interface ActionOutcome {
        record Ok(Reminder reminder, Instant newTime) implements ActionOutcome {
        }

        record NotFound() implements ActionOutcome {
        }
    }

    /** Xử lý nút bấm trên tin nhắn. Chỉ chủ của nhắc mới thao tác được. */
    @Transactional
    public ActionOutcome act(AppUser user, long reminderId, Action action) {
        Optional<Reminder> found = reminders.findById(reminderId).filter(r -> r.getUserId().equals(user.getId()));
        if (found.isEmpty()) {
            return new ActionOutcome.NotFound();
        }
        Reminder r = found.get();
        Instant now = time.now();
        ZoneId zone = user.zone();
        switch (action) {
            case DONE -> {
                if (!r.isRecurring()) {
                    r.setStatus(Reminder.Status.DONE);
                }
                return new ActionOutcome.Ok(r, null);
            }
            case CANCEL -> {
                r.setStatus(Reminder.Status.CANCELLED);
                return new ActionOutcome.Ok(r, null);
            }
            default -> {
                Instant at = switch (action) {
                    case SNOOZE_10 -> now.plus(Duration.ofMinutes(10));
                    case SNOOZE_60 -> now.plus(Duration.ofHours(1));
                    default -> {
                        // "Mai": cùng giờ của việc, vào ngày mai
                        LocalDateTime ev = LocalDateTime.ofInstant(r.getEventAt(), zone);
                        LocalDateTime tomorrow = time.nowIn(zone).toLocalDate().plusDays(1).atTime(ev.toLocalTime());
                        yield tomorrow.atZone(zone).toInstant();
                    }
                };
                if (r.isRecurring()) {
                    // Nhắc lặp: không đụng lịch lặp, tạo một nhắc một lần riêng cho lần hoãn này
                    Reminder copy = new Reminder(r.getWorkspaceId(), r.getUserId(), r.getTargetAccountId(),
                            r.getContent(), r.getSourceText(), at, at, null, null, now);
                    return new ActionOutcome.Ok(reminders.save(copy), at);
                }
                r.snooze(at);
                return new ActionOutcome.Ok(r, at);
            }
        }
    }

    // ------------------------------------------------------------------ tiện ích

    static Instant fireTime(Instant event, Integer beforeMinutes) {
        return beforeMinutes == null ? event : event.minus(Duration.ofMinutes(beforeMinutes));
    }

    static String cleanContent(String s) {
        if (s == null || s.isBlank()) {
            return DEFAULT_CONTENT;
        }
        String t = s.strip();
        t = Character.toUpperCase(t.charAt(0)) + t.substring(1);
        return truncate(t, MAX_CONTENT);
    }

    private static String truncate(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }
}
