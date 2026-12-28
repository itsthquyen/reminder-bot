package vn.botnhacviec.planner.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.planner.constants.FinancesText;
import vn.botnhacviec.planner.constants.HomeText;
import vn.botnhacviec.planner.constants.PlannerAsk;
import vn.botnhacviec.planner.domain.Board.Shift;
import vn.botnhacviec.planner.domain.LedgerEntry;
import vn.botnhacviec.planner.domain.Turn;
import vn.botnhacviec.planner.dto.PlannerOption;
import vn.botnhacviec.planner.repository.PlannerBoardRepository;
import vn.botnhacviec.planner.repository.PlannerLedgerRepository;
import vn.botnhacviec.planner.service.PlannerChoiceService;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.repository.ReminderRepository;
import vn.botnhacviec.team.service.TeamService;
import vn.botnhacviec.teampoll.service.TeamPollService;
import vn.botnhacviec.user.repository.WorkspaceMemberRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static vn.botnhacviec.language.utils.ChatLanguage.fold;
import static vn.botnhacviec.planner.constants.PlannerTalkText.AT_LABEL;
import static vn.botnhacviec.planner.constants.PlannerTalkText.MONEY;

/** Các mục có thật của người dùng hoặc nhóm, để chọn bằng tên thay vì nhớ mã số. */
@Service
public class PlannerChoiceServiceImpl implements PlannerChoiceService {
    private static final int LABEL = 45;
    private static final int RECENT_DAYS = 31;
    private static final int MAX_MERGE = 3;
    private final ReminderRepository reminders;
    private final PlannerLedgerRepository ledger;
    private final PlannerBoardRepository store;
    private final WorkspaceMemberRepository members;
    private final TeamService team;
    private final TeamPollService polls;

    public PlannerChoiceServiceImpl(ReminderRepository reminders, PlannerLedgerRepository ledger, PlannerBoardRepository store,
            WorkspaceMemberRepository members, TeamService team, TeamPollService polls) {
        this.reminders = reminders;
        this.ledger = ledger;
        this.store = store;
        this.members = members;
        this.team = team;
        this.polls = polls;
    }

    @Override
    public List<PlannerOption> list(PlannerAsk ask, Turn t, List<String> values) {
        var board = t.board;
        return switch (ask) {
            case REMINDER_ONCE -> reminders(t, Reminder.Status.PENDING, r -> !r.isRecurring());
            case REMINDER_ANY -> reminders(t, Reminder.Status.PENDING, r -> true);
            case REMINDER_REPEATING -> reminders(t, Reminder.Status.PENDING, Reminder::isRecurring);
            case REMINDER_OVERDUE -> reminders(t, Reminder.Status.SENT, r -> !r.isRecurring() && r.getEventAt().isBefore(t.now));
            case JOB -> names(board.jobs.values().stream().filter(j -> !j.done).map(j -> j.name).toList());
            case JOB_WAITING -> names(board.jobs.values().stream().filter(j -> !j.waiting.isEmpty()).map(j -> j.name).toList());
            case PROJECT -> names(board.jobs.values().stream().map(j -> j.project).filter(p -> !p.isBlank()).distinct().toList());
            case TEMPLATE -> names(board.templates.keySet());
            case CLAIM_DEPOSIT -> claims(t, false, FinancesText.DAT_COC);
            case CLAIM_COMPANY -> claims(t, true, FinancesText.UNG_HO);
            case ENTRY -> ledger.recent(t.uid, t.today.minusDays(RECENT_DAYS)).stream().filter(e -> e.amount() > e.refunded())
                    .map(e -> option(AT_LABEL.formatted(money(e.amount()), e.title()) + " · " + dayMonth(e.day()), e.id())).toList();
            case DUPLICATE -> duplicates(t, LocalDate.parse(values.getFirst()));
            case FLOW -> names(board.flows.keySet());
            case TRIP -> names(ledger.trips(t.uid));
            case STOCK -> names(board.stocks.keySet());
            case RECIPE -> names(board.recipes.keySet());
            case BOXED -> names(board.boxes.keySet());
            case BAG -> names(board.bags.keySet());
            case BAG_ITEM -> unpacked(t, fold(values.get(0)), fold(values.get(1)));
            case POLL, DECISION, PAYMENT, MEMBER, SHIFT, SHIFT_MINE, SWAP, SHARED_LIST -> inGroup(ask, t);
            case HISTORY -> history(t);
            case DEVICE -> names(board.links);
            default -> List.of();
        };
    }

    private List<PlannerOption> history(Turn t) {
        var all=new ArrayList<>(names(t.board.history.keySet()));
        if(t.group && t.admin && t.privateChannel) {
            var progress=team.progress(t.ws);
            Stream.concat(progress.open().stream(),progress.recentlyDone().stream())
                    .forEach(task->all.add(option(task.getTitle(),"#"+task.getId())));
        }
        return all;
    }

    private List<PlannerOption> inGroup(PlannerAsk ask, Turn t) {
        var board = t.board;
        return switch (ask) {
            case SHIFT -> shifts(t, s -> true);
            case SHIFT_MINE -> shifts(t, s -> s.assigned.contains(t.uid));
            case SWAP -> board.swaps.values().stream().filter(s -> s.other() == t.uid).map(s -> option(s.first() + " ↔ " + s.second(), s.first())).toList();
            case MEMBER -> members.findByWorkspaceId(t.ws).stream().map(m -> m.getUserId()).filter(id -> !store.role(t.ws, id).isEmpty())
                    .map(id -> option(team.nameOf(id), id)).toList();
            case POLL -> polls.latest(t.ws).map(p -> IntStream.range(0, p.options().size())
                    .mapToObj(i -> option(p.options().get(i).getTitle(), (char) ('A' + i))).toList()).orElse(List.of());
            case DECISION -> board.minutes.entrySet().stream().map(e -> option(e.getValue().lines().findFirst().orElse(e.getKey()), e.getKey())).toList();
            case PAYMENT -> board.payouts.entrySet().stream().filter(e -> !e.getValue().paid())
                    .map(e -> option(AT_LABEL.formatted(e.getKey(), money(e.getValue().amount())), e.getKey())).toList();
            case SHARED_LIST -> names(board.lists.keySet());
            default -> List.of();
        };
    }

    private List<PlannerOption> reminders(Turn t, Reminder.Status status, Predicate<Reminder> which) {
        return reminders.findPersonal(t.uid, status).stream().filter(r -> r.getDebtId() == null && r.getGroupTaskId() == null).filter(which)
                .sorted(Comparator.comparing(Reminder::getEventAt)).map(r -> {
                    var at = t.local(r.getEventAt());
                    return option("%02d:%02d %s · %s".formatted(at.getHour(), at.getMinute(), dayMonth(at.toLocalDate()), r.getContent()), r.getId());
                }).toList();
    }

    private static List<PlannerOption> claims(Turn t, boolean company, String prefix) {
        return t.board.claims.entrySet().stream().filter(e -> e.getValue().company() == company && e.getValue().amount() > e.getValue().returned())
                .map(e -> option(AT_LABEL.formatted(e.getKey().substring(prefix.length()),
                        money(e.getValue().amount() - e.getValue().returned())), e.getKey().substring(prefix.length()))).toList();
    }

    private List<PlannerOption> duplicates(Turn t, LocalDate day) {
        Map<Long, List<LedgerEntry>> same = ledger.entries(t.uid, day, null).stream().filter(e -> !e.linked())
                .collect(Collectors.groupingBy(LedgerEntry::amount));
        return same.values().stream().filter(l -> l.size() > 1 && l.size() <= MAX_MERGE)
                .map(l -> option(AT_LABEL.formatted(money(l.getFirst().amount()), l.stream().map(LedgerEntry::title).collect(Collectors.joining(" + "))),
                        l.stream().map(e -> String.valueOf(e.id())).collect(Collectors.joining(",")))).toList();
    }

    private static List<PlannerOption> unpacked(Turn t, String bag, String side) {
        var done = t.board.packed.getOrDefault(bag + "|" + side, Set.of());
        return t.board.bags.getOrDefault(bag, Set.of()).stream().filter(i -> !done.contains(i)).map(i -> option(i, i.split(HomeText.TEXT_)[0])).toList();
    }

    private static List<PlannerOption> shifts(Turn t, Predicate<Shift> which) {
        var now = t.local(t.now);
        return t.board.shifts.entrySet().stream().filter(e -> e.getValue().start.isAfter(now) && which.test(e.getValue()))
                .map(e -> option("%s · %02d:%02d %s · %d/%d".formatted(e.getKey(), e.getValue().start.getHour(), e.getValue().start.getMinute(),
                        dayMonth(e.getValue().start.toLocalDate()), e.getValue().assigned.size(), e.getValue().capacity), e.getKey())).toList();
    }

    private static List<PlannerOption> names(Collection<String> names) {
        return names.stream().map(n -> option(n, n)).toList();
    }

    private static PlannerOption option(String label, Object value) {
        return new PlannerOption(label.length() > LABEL ? label.substring(0, LABEL - 1) + "…" : label, String.valueOf(value));
    }

    private static String dayMonth(LocalDate day) {
        return day.getDayOfMonth() + "/" + day.getMonthValue();
    }

    private static String money(long amount) {
        return MONEY.formatted(amount).replace(',', '.');
    }
}
