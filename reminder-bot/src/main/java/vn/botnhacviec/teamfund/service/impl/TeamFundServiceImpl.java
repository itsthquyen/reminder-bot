package vn.botnhacviec.teamfund.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.GroupContextService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.team.service.GroupMemberService;
import vn.botnhacviec.team.service.TeamNotificationService;
import vn.botnhacviec.team.service.TeamService;
import vn.botnhacviec.teamfund.constants.FundConstants;
import vn.botnhacviec.teamfund.constants.FundEntryKind;
import vn.botnhacviec.teamfund.constants.FundEntryStatus;
import vn.botnhacviec.teamfund.constants.FundMessages;
import vn.botnhacviec.teamfund.constants.FundStatus;
import vn.botnhacviec.teamfund.domain.TeamFund;
import vn.botnhacviec.teamfund.domain.TeamFundEntry;
import vn.botnhacviec.teamfund.domain.TeamFundLog;
import vn.botnhacviec.teamfund.domain.TeamFundMember;
import vn.botnhacviec.teamfund.dto.FundBoard;
import vn.botnhacviec.teamfund.repository.TeamFundEntryRepository;
import vn.botnhacviec.teamfund.repository.TeamFundLogRepository;
import vn.botnhacviec.teamfund.repository.TeamFundMemberRepository;
import vn.botnhacviec.teamfund.repository.TeamFundRepository;
import vn.botnhacviec.teamfund.service.TeamFundService;
import vn.botnhacviec.teamfund.utils.FundView;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import static vn.botnhacviec.language.utils.SpendingText.money;

@Service
@Transactional
public class TeamFundServiceImpl implements TeamFundService {

    private final TeamFundRepository funds;
    private final TeamFundMemberRepository people;
    private final TeamFundEntryRepository entries;
    private final TeamFundLogRepository logs;
    private final GroupMemberService members;
    private final TeamService team;
    private final TeamNotificationService groups;
    private final GroupContextService contexts;
    private final TimeProvider time;

    public TeamFundServiceImpl(TeamFundRepository funds, TeamFundMemberRepository people, TeamFundEntryRepository entries,
            TeamFundLogRepository logs, GroupMemberService members,
                               TeamService team, TeamNotificationService groups, GroupContextService contexts, TimeProvider time) {
        this.funds = funds;
        this.people = people;
        this.entries = entries;
        this.logs = logs;
        this.members = members;
        this.team = team;
        this.groups = groups;
        this.contexts = contexts;
        this.time = time;
    }

    @Override
    public FundBoard create(long groupId, long userId, String name, long amount, LocalDate due, LocalDate today) {
        var fund = new TeamFund(groupId, name, amount, userId, today, time.now().getEpochSecond());
        fund.setDueOn(due);
        return board(funds.save(fund));
    }

    @Override
    public Optional<FundBoard> open(long groupId) {
        return funds.findByWorkspaceIdAndStatusOrderByIdDesc(groupId, FundStatus.OPEN).stream().findFirst().map(this::board);
    }

    @Override
    public FundBoard board(TeamFund fund) {
        // Ai mới nhắn với bot trong nhóm cũng là người phải đóng
        members.members(fund.getWorkspaceId()).forEach(m -> member(fund, m.userId(), m.name()));
        return new FundBoard(fund, people.findByFundIdOrderById(fund.getId()), entries.findByFundIdOrderById(fund.getId()));
    }

    @Override
    public void change(TeamFund fund, Consumer<TeamFund> change) {
        change.accept(fund);
        funds.save(fund);
    }

    @Override
    public TeamFundMember member(TeamFund fund, String name) {
        var known = members.find(fund.getWorkspaceId(), name);
        if (known.isPresent()) return member(fund, known.get().userId(), known.get().name());
        String wanted = ChatLanguage.fold(name);
        return people.findByFundIdOrderById(fund.getId()).stream().filter(m -> ChatLanguage.fold(m.getName()).equals(wanted)).findFirst()
                .orElseGet(() -> people.save(new TeamFundMember(fund.getId(), null, name)));
    }

    @Override
    public TeamFundMember member(TeamFund fund, long userId, String name) {
        var all = people.findByFundIdOrderById(fund.getId());
        var same = all.stream().filter(m -> m.getUserId() != null && m.getUserId() == userId).findFirst();
        if (same.isPresent()) return same.get();
        // Thủ quỹ đã ghi tên người này từ trước khi bot gặp họ
        var named = all.stream().filter(m -> m.getUserId() == null && ChatLanguage.fold(m.getName()).equals(ChatLanguage.fold(name))).findFirst();
        named.ifPresent(m -> changeMember(m, x -> x.setUserId(userId)));
        return named.orElseGet(() -> people.save(new TeamFundMember(fund.getId(), userId, name)));
    }

    @Override
    public void changeMember(TeamFundMember member, Consumer<TeamFundMember> change) {
        change.accept(member);
        people.save(member);
    }

    @Override
    public TeamFundEntry add(TeamFund fund, FundEntryKind kind, FundEntryStatus status, Long memberId, long amount, String label, LocalDate day, long by) {
        return entries.save(new TeamFundEntry(fund.getId(), kind, status, memberId, amount, label, day, by));
    }

    @Override
    public void changeEntry(TeamFundEntry entry, Consumer<TeamFundEntry> change) {
        change.accept(entry);
        entries.save(entry);
    }

    @Override
    public void log(TeamFund fund, String text) {
        logs.save(new TeamFundLog(fund.getId(), time.now().getEpochSecond(), text));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeamFundLog> history(TeamFund fund) {
        return logs.findByFundIdOrderByIdDesc(fund.getId());
    }

    // ------------------------------------------------------------------ theo giờ

    @Override
    public int runDue() {
        int sent = 0;
        for (var fund : funds.findByStatus(FundStatus.OPEN)) {
            var group = team.workspace(fund.getWorkspaceId());
            if (group.isEmpty()) continue;
            LocalDateTime now = time.nowIn(group.get().zone());
            if (now.getHour() < FundConstants.REMIND_FROM_HOUR || now.getHour() >= FundConstants.REMIND_UNTIL_HOUR) continue;
            if (newPeriod(fund, now.toLocalDate()) || remind(fund, now.toLocalDate())) sent++;
        }
        return sent;
    }

    private boolean newPeriod(TeamFund fund, LocalDate today) {
        LocalDate first = today.withDayOfMonth(1);
        if (!fund.isMonthly() || !fund.getPeriodFrom().isBefore(first)) return false;
        change(fund, f -> {
            f.setPeriodFrom(first);
            while (f.getDueOn() != null && f.getDueOn().isBefore(first)) f.setDueOn(f.getDueOn().plusMonths(1));
        });
        return say(fund, FundMessages.NEW_PERIOD.formatted(fund.getName(), today.getMonthValue(), money(fund.getAmount()), FundView.due(board(fund))));
    }

    private boolean remind(TeamFund fund, LocalDate today) {
        if (fund.getDueOn() == null || today.isBefore(fund.getDueOn().minusDays(fund.getRemindBefore())) || today.isAfter(fund.getDueOn())
                || today.equals(fund.getRemindedOn())) return false;
        var board = board(fund);
        if (board.unpaid().isEmpty()) return false;
        change(fund, f -> f.setRemindedOn(today));
        return say(fund, FundMessages.REMIND.formatted(fund.getName(), FundView.names(board.unpaid()), money(fund.getAmount()), FundView.due(board)));
    }

    private boolean say(TeamFund fund, String text) {
        contexts.open(fund.getWorkspaceId(), FeatureKind.TEAM_FUND, FundConstants.TALK_STEP, "");
        return groups.sendToGroup(fund.getWorkspaceId(), OutgoingMessage.of(text));
    }
}
