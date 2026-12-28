package vn.botnhacviec.timetable.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.timetable.constants.SlotKind;
import vn.botnhacviec.timetable.constants.TimetableConstants;
import vn.botnhacviec.timetable.domain.TimetableException;
import vn.botnhacviec.timetable.domain.TimetableSlot;
import vn.botnhacviec.timetable.dto.ClassTime;
import vn.botnhacviec.timetable.dto.SlotDraft;
import vn.botnhacviec.timetable.repository.TimetableExceptionRepository;
import vn.botnhacviec.timetable.repository.TimetableSlotRepository;
import vn.botnhacviec.timetable.service.TimetableService;
import vn.botnhacviec.timetable.utils.TimetableView;
import vn.botnhacviec.user.repository.AppUserRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

@Service
@Transactional
public class TimetableServiceImpl implements TimetableService {

    private final TimetableSlotRepository slots;
    private final TimetableExceptionRepository exceptions;
    private final UserNotificationService notifications;
    private final AppUserRepository users;
    private final TimeProvider time;
    private final TransactionTemplate transactions;

    public TimetableServiceImpl(TimetableSlotRepository slots, TimetableExceptionRepository exceptions, UserNotificationService notifications,
                                AppUserRepository users, TimeProvider time, TransactionTemplate transactions) {
        this.slots = slots;
        this.exceptions = exceptions;
        this.notifications = notifications;
        this.users = users;
        this.time = time;
        this.transactions = transactions;
    }

    @Override
    public List<TimetableSlot> add(long userId, SlotKind kind, SlotDraft draft, LocalDate from, LocalDate until) {
        var known = all(userId);
        if (known.size() + draft.days().size() > TimetableConstants.MAX_SLOTS) return List.of();
        var added = new ArrayList<TimetableSlot>();
        for (var day : draft.days()) {
            var slot = known.stream().filter(s -> same(s.getTitle(), draft.title()) && s.getDay() == day && s.getStartTime().equals(draft.at())).findFirst()
                    .orElseGet(() -> new TimetableSlot(userId, kind, draft.title(), day, draft.at(), draft.place(), from));
            if (draft.place() != null) slot.setPlace(draft.place());
            slot.setUntilOn(until);
            added.add(slots.save(slot));
        }
        return added;
    }

    private static boolean same(String a, String b) {
        return ChatLanguage.fold(a).equals(ChatLanguage.fold(b));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TimetableSlot> all(long userId) {
        return slots.findByUserIdOrderByDayOfWeekAscStartTimeAsc(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TimetableSlot> named(long userId, String title) {
        return all(userId).stream().filter(s -> same(s.getTitle(), title)).toList();
    }

    @Override
    public void change(long userId, String title, Consumer<TimetableSlot> change) {
        named(userId, title).forEach(slot -> {
            change.accept(slot);
            slots.save(slot);
        });
    }

    @Override
    public int remove(long userId, String title) {
        var found = named(userId, title);
        slots.deleteAll(found);
        return found.size();
    }

    @Override
    public void clear(long userId) {
        exceptions.deleteByUserId(userId);
        slots.deleteAll(all(userId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClassTime> on(long userId, LocalDate day) {
        var changes = exceptions.findByUserIdAndUntilOnGreaterThanEqualOrderById(userId, day).stream().filter(e -> e.covers(day)).toList();
        var out = new ArrayList<ClassTime>();
        var known = all(userId);
        for (var slot : known) {
            boolean off = changes.stream().anyMatch(e -> e.isSkipped() && (e.getSlotId() == null || e.getSlotId().equals(slot.getId())));
            boolean replaced = changes.stream().anyMatch(e -> !e.isSkipped() && slot.getId().equals(e.getSlotId()));
            if (slot.fallsOn(day) && !off && !replaced) out.add(new ClassTime(slot.getId(), slot.getKind(), slot.getTitle(), day,
                    slot.getStartTime(), slot.getPlace(), slot.getNote(), slot.getBeforeMinutes()));
        }
        for (var e : changes) if (!e.isSkipped()) {
            var of = known.stream().filter(s -> s.getId().equals(e.getSlotId()) || same(s.getTitle(), e.getTitle())).findFirst();
            out.add(new ClassTime(0, of.map(TimetableSlot::getKind).orElse(SlotKind.CLASS), e.getTitle(), day, e.getStartTime(),
                    of.map(TimetableSlot::getPlace).orElse(null),
                    of.map(TimetableSlot::getNote).orElse(null), of.map(TimetableSlot::getBeforeMinutes).orElse(TimetableConstants.BEFORE_MINUTES)));
        }
        out.sort(Comparator.comparing(ClassTime::at));
        return out;
    }

    @Override
    public void skip(long userId, String title, LocalDate from, LocalDate until) {
        if (title == null) {
            exceptions.save(TimetableException.off(userId, null, from, until));
            return;
        }
        for (var slot : named(userId, title)) exceptions.save(TimetableException.off(userId, slot.getId(), from, until));
    }

    @Override
    public boolean undoSkip(long userId) {
        var last = exceptions.findFirstByUserIdAndSkippedTrueOrderByIdDesc(userId);
        if (last.isEmpty()) return false;
        // Nghỉ một môn học nhiều buổi được ghi thành nhiều dòng cùng khoảng ngày
        exceptions.findByUserIdAndUntilOnGreaterThanEqualOrderById(userId, last.get().getFromOn()).stream()
                .filter(e -> e.isSkipped() && e.getFromOn().equals(last.get().getFromOn())).forEach(exceptions::delete);
        return true;
    }

    @Override
    public void once(long userId, String title, LocalDate day, LocalTime at) {
        Long replaced = named(userId, title).stream().filter(s -> s.fallsOn(day)).map(TimetableSlot::getId).findFirst().orElse(null);
        exceptions.save(TimetableException.once(userId, replaced, day, at, title));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ClassTime> next(long userId, String title, LocalDate today, LocalTime now) {
        for (int i = 0; i < TimetableConstants.LOOK_AHEAD_DAYS; i++) {
            LocalDate day = today.plusDays(i);
            var found = on(userId, day).stream().filter(c -> title == null || same(c.title(), title))
                    .filter(c -> !day.equals(today) || c.at().isAfter(now)).findFirst();
            if (found.isPresent()) return found;
        }
        return Optional.empty();
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
    public int sendDue() {
        int sent = 0;
        for (long userId : slots.findUserIds()) {
            LocalDateTime now = users.findById(userId).map(u -> time.nowIn(u.zone())).orElse(null);
            if (now == null) continue;
            for (LocalDate day : List.of(now.toLocalDate(), now.toLocalDate().plusDays(1))) for (var c : on(userId, day)) if (due(c, now) && claim(userId, c)) {
                notifications.send(userId, OutgoingMessage.of(TimetableView.reminder(c)), FeatureKind.TIMETABLE, c.kind() == SlotKind.SHIFT
                        ? TimetableConstants.SHIFT_STEP : "", c.title());
                sent++;
            }
        }
        return sent;
    }

    private static boolean due(ClassTime c, LocalDateTime now) {
        return !now.isBefore(c.start().minusMinutes(c.beforeMinutes())) && now.isBefore(c.start());
    }

    /** Buổi riêng không có dòng lịch cố định thì nhờ dòng cùng tên giữ chỗ. */
    private boolean claim(long userId, ClassTime c) {
        Long id = c.slotId() != 0 ? Long.valueOf(c.slotId()) : named(userId, c.title()).stream().map(TimetableSlot::getId).findFirst().orElse(null);
        if (id == null) return false;
        Integer claimed = transactions.execute(tx -> slots.claim(id, c.day()));
        return claimed != null && claimed > 0;
    }
}
