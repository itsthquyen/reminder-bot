package vn.botnhacviec.rent.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.debt.dto.DebtView;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.rent.constants.RentConstants;
import vn.botnhacviec.rent.constants.RentMessages;
import vn.botnhacviec.rent.domain.RentMonth;
import vn.botnhacviec.rent.domain.RentPerson;
import vn.botnhacviec.rent.domain.RentRoom;
import vn.botnhacviec.rent.domain.RentShare;
import vn.botnhacviec.rent.dto.RentBill;
import vn.botnhacviec.rent.dto.RentPart;
import vn.botnhacviec.rent.dto.RentTerm;
import vn.botnhacviec.rent.repository.RentMonthRepository;
import vn.botnhacviec.rent.repository.RentPersonRepository;
import vn.botnhacviec.rent.repository.RentRoomRepository;
import vn.botnhacviec.rent.repository.RentShareRepository;
import vn.botnhacviec.rent.service.RentService;
import vn.botnhacviec.rent.utils.RentCalculator;
import vn.botnhacviec.user.repository.AppUserRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

import static vn.botnhacviec.language.utils.SpendingText.money;

@Service
@Transactional
public class RentServiceImpl implements RentService {

    private static final String BORROW = "BORROW";
    private static final String PAY = "PAY";

    private final RentRoomRepository rooms;
    private final RentPersonRepository persons;
    private final RentMonthRepository months;
    private final RentShareRepository shares;
    private final DebtLedgerService debts;
    private final UserNotificationService notifications;
    private final AppUserRepository users;
    private final TimeProvider time;

    public RentServiceImpl(RentRoomRepository rooms, RentPersonRepository persons, RentMonthRepository months, RentShareRepository shares,
            DebtLedgerService debts,
                           UserNotificationService notifications, AppUserRepository users, TimeProvider time) {
        this.rooms = rooms;
        this.persons = persons;
        this.months = months;
        this.shares = shares;
        this.debts = debts;
        this.notifications = notifications;
        this.users = users;
        this.time = time;
    }

    // ------------------------------------------------------------------ phòng

    @Override
    @Transactional(readOnly = true)
    public Optional<RentRoom> current(long userId) {
        return rooms.findByUserIdOrderByUsedAtDescIdDesc(userId).stream().findFirst();
    }

    @Override
    public RentRoom save(long userId, String name, long rent) {
        var room = rooms.findByUserIdOrderByUsedAtDescIdDesc(userId).stream().filter(r -> r.getName().equals(name)).findFirst()
                .orElseGet(() -> new RentRoom(userId, name, rent, 0));
        room.setRent(rent);
        room.setNextRent(null);
        room.setNextRentFrom(null);
        room.setUsedAt(time.now().toEpochMilli());
        return rooms.save(room);
    }

    @Override
    public void change(RentRoom room, Consumer<RentRoom> change) {
        change.accept(room);
        rooms.save(room);
    }

    @Override
    public void remove(RentRoom room) {
        for (var month : months.findByRoomIdOrderByMonth(room.getId())) shares.deleteAll(shares.findByMonthId(month.getId()));
        shares.flush();
        months.deleteAll(months.findByRoomIdOrderByMonth(room.getId()));
        persons.deleteAll(persons.findByRoomIdOrderById(room.getId()));
        rooms.delete(room);
    }

    @Override
    public void set(RentRoom room, RentTerm term, LocalDate month) {
        long v = term.value();
        int reading = (int) Math.min(v, RentConstants.MAX_READING);
        switch (term.field()) {
            case RENT -> room.setRent(v);
            case ELECTRIC_PRICE -> room.setElectricPrice(v);
            case WATER_PRICE -> {
                room.setWaterPrice(v);
                room.setWaterPerPerson(null);
            }
            case WATER_PER_PERSON -> {
                room.setWaterPerPerson(v);
                room.setWaterPrice(null);
            }
            case SERVICE_FEE -> room.setServiceFee(v);
            case INTERNET -> room.setInternetFee(v);
            case TRASH -> room.setTrashFee(v);
            case DEPOSIT -> room.setDeposit(v);
            case PEOPLE -> room.setPeopleCount((int) v);
            case DUE_DAY -> room.setDueDay((int) v);
            case ELECTRIC -> changeMonth(room, month, m -> {
                m.setElectricReading(reading);
                m.setElectricUsed(null);
            });
            case WATER -> changeMonth(room, month, m -> m.setWaterReading(reading));
            case OLD_ELECTRIC -> changeMonth(room, month.minusMonths(1), m -> m.setElectricReading(reading));
            case OLD_WATER -> changeMonth(room, month.minusMonths(1), m -> m.setWaterReading(reading));
        }
        rooms.save(room);
    }

    // ------------------------------------------------------------------ người ở, từng tháng

    @Override
    @Transactional(readOnly = true)
    public List<RentPerson> people(RentRoom room) {
        return persons.findByRoomIdOrderById(room.getId());
    }

    @Override
    public RentPerson person(RentRoom room, String name) {
        var known = people(room);
        return known.stream().filter(p -> ChatLanguage.fold(p.getName()).equals(ChatLanguage.fold(name))).findFirst().orElseGet(() -> {
            var added = persons.save(new RentPerson(room.getId(), name));
            if (room.getPeopleCount() < known.size() + 2) change(room, r -> r.setPeopleCount(known.size() + 2));
            return added;
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<RentMonth> months(RentRoom room) {
        return months.findByRoomIdOrderByMonth(room.getId());
    }

    @Override
    public RentMonth changeMonth(RentRoom room, LocalDate month, Consumer<RentMonth> change) {
        var row = months.findByRoomIdAndMonth(room.getId(), month).orElseGet(() -> new RentMonth(room.getId(), month));
        change.accept(row);
        return months.save(row);
    }

    @Override
    public void changeShare(RentRoom room, LocalDate month, RentPerson person, Consumer<RentShare> change) {
        long monthId = changeMonth(room, month, m -> { }).getId();
        var share = shares.findByMonthIdAndPersonId(monthId, person.getId()).orElseGet(() -> new RentShare(monthId, person.getId()));
        change.accept(share);
        shares.save(share);
    }

    @Override
    @Transactional(readOnly = true)
    public RentBill bill(RentRoom room, LocalDate month) {
        return RentCalculator.bill(room, months(room), month);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RentPart> parts(RentRoom room, LocalDate month) {
        Map<Long, RentShare> known = months.findByRoomIdAndMonth(room.getId(), month)
                .map(m -> shares.findByMonthId(m.getId()).stream().collect(Collectors.toMap(RentShare::getPersonId, Function.identity())))
                .orElse(Map.of());
        return RentCalculator.split(bill(room, month), room.getPeopleCount(), people(room), known);
    }

    @Override
    @Transactional(readOnly = true)
    public Integer electricBefore(RentRoom room, LocalDate month) {
        return RentCalculator.before(months(room), month, RentMonth::getElectricReading);
    }

    // ------------------------------------------------------------------ sổ nợ

    @Override
    public List<RentPart> recordDebts(RentRoom room, LocalDate month, LocalDate today) {
        var recorded = new ArrayList<RentPart>();
        for (var part : parts(room, month)) {
            if (part.person() == null || part.amount() == 0 || part.paid() || part.share() != null && part.share().getDebtId() != null) continue;
            var known = owing(room.getUserId(), part.name());
            long debt;
            if (known.isPresent()) {
                debt = known.get().id();
                debts.change(room.getUserId(), debt, known.get().revision(), BORROW, part.amount(), today, null);
            } else debt = debts.open(room.getUserId(), part.name(), part.amount(), today, true);
            changeShare(room, month, part.person(), s -> s.setDebtId(debt));
            recorded.add(part);
        }
        return recorded;
    }

    private Optional<DebtView> owing(long userId, String name) {
        return debts.side(userId, true).stream().filter(d -> ChatLanguage.fold(d.name()).equals(ChatLanguage.fold(name))).findFirst();
    }

    @Override
    public void paid(RentRoom room, LocalDate month, RentPerson person, LocalDate today) {
        var part = parts(room, month).stream().filter(p -> p.person() != null && p.person().getId().equals(person.getId())).findFirst();
        if (part.isEmpty() || part.get().paid()) return;
        var share = part.get().share();
        if (share != null && share.getDebtId() != null) {
            debts.all(room.getUserId()).stream().filter(d -> d.id() == share.getDebtId() && d.amount() > 0).findFirst()
                    .ifPresent(d -> debts.change(room.getUserId(), d.id(), d.revision(), PAY, Math.min(d.amount(), part.get().amount()), today, null));
        }
        changeShare(room, month, person, s -> s.setPaidOn(today));
    }

    // ------------------------------------------------------------------ nhắc tới hạn

    @Override
    public int remindDue() {
        int sent = 0;
        for (var room : rooms.findByDueDayIsNotNull()) {
            var user = users.findById(room.getUserId());
            if (user.isPresent() && remind(room, time.nowIn(user.get().zone()))) sent++;
        }
        return sent;
    }

    private boolean remind(RentRoom room, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        LocalDate due = dueDate(room, today);
        long days = ChronoUnit.DAYS.between(today, due);
        if (days > room.getRemindBefore() || due.equals(room.getRemindedFor()) || now.getHour() < RentConstants.REMIND_FROM_HOUR
                || now.getHour() >= RentConstants.REMIND_UNTIL_HOUR) return false;
        change(room, r -> r.setRemindedFor(due));
        var month = due.withDayOfMonth(1);
        boolean paid = months(room).stream().anyMatch(m -> m.getMonth().equals(month) && m.getLandlordPaidOn() != null);
        if (paid) return false;
        String when = days == 0 ? RentMessages.TODAY : days == 1 ? RentMessages.TOMORROW : RentMessages.IN_DAYS.formatted(days);
        return notifications.send(room.getUserId(), OutgoingMessage.of(RentMessages.REMIND.formatted(when, room.getName(),
                VN_DAY.format(due), RentMessages.REMIND_TOTAL.formatted(money(bill(room, month).total())))),
                FeatureKind.RENT, RentConstants.TALK_STEP, "");
    }

    private static final java.time.format.DateTimeFormatter VN_DAY = java.time.format.DateTimeFormatter.ofPattern("dd/MM");

    /** Hạn đóng gần nhất từ hôm nay; tháng thiếu ngày thì lấy ngày cuối tháng. */
    public static LocalDate dueDate(RentRoom room, LocalDate today) {
        LocalDate thisMonth = today.withDayOfMonth(Math.min(room.getDueDay(), today.lengthOfMonth()));
        if (!thisMonth.isBefore(today)) return thisMonth;
        LocalDate next = today.plusMonths(1);
        return next.withDayOfMonth(Math.min(room.getDueDay(), next.lengthOfMonth()));
    }
}
