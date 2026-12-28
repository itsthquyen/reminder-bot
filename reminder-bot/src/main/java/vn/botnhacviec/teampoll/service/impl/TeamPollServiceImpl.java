package vn.botnhacviec.teampoll.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.GroupContextService;
import vn.botnhacviec.team.dto.GroupMember;
import vn.botnhacviec.team.service.GroupMemberService;
import vn.botnhacviec.team.service.TeamNotificationService;
import vn.botnhacviec.teampoll.constants.PollConstants;
import vn.botnhacviec.teampoll.constants.PollStatus;
import vn.botnhacviec.teampoll.domain.TeamPoll;
import vn.botnhacviec.teampoll.domain.TeamPollOption;
import vn.botnhacviec.teampoll.domain.TeamPollVote;
import vn.botnhacviec.teampoll.dto.PollBoard;
import vn.botnhacviec.teampoll.repository.TeamPollOptionRepository;
import vn.botnhacviec.teampoll.repository.TeamPollRepository;
import vn.botnhacviec.teampoll.repository.TeamPollVoteRepository;
import vn.botnhacviec.teampoll.service.TeamPollService;
import vn.botnhacviec.teampoll.utils.PollView;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;

@Service
@Transactional
public class TeamPollServiceImpl implements TeamPollService {

    private final TeamPollRepository polls;
    private final TeamPollOptionRepository options;
    private final TeamPollVoteRepository votes;
    private final GroupMemberService members;
    private final TeamNotificationService groups;
    private final GroupContextService contexts;
    private final TimeProvider time;

    public TeamPollServiceImpl(TeamPollRepository polls, TeamPollOptionRepository options, TeamPollVoteRepository votes,
            GroupMemberService members, TeamNotificationService groups, GroupContextService contexts, TimeProvider time) {
        this.polls = polls;
        this.options = options;
        this.votes = votes;
        this.members = members;
        this.groups = groups;
        this.contexts = contexts;
        this.time = time;
    }

    @Override
    public PollBoard create(long groupId, long userId, String question, List<String> titles) {
        polls.findByWorkspaceIdAndStatusOrderByIdDesc(groupId, PollStatus.OPEN).forEach(p -> change(p, x -> x.setStatus(PollStatus.CLOSED)));
        var poll = polls.save(new TeamPoll(groupId, question, userId, time.now().getEpochSecond()));
        titles.forEach(t -> options.save(new TeamPollOption(poll.getId(), t)));
        return board(poll);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PollBoard> open(long groupId) {
        return polls.findByWorkspaceIdAndStatusOrderByIdDesc(groupId, PollStatus.OPEN).stream().findFirst().map(this::board);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PollBoard> latest(long groupId) {
        return polls.findFirstByWorkspaceIdOrderByIdDesc(groupId).map(this::board);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PollBoard> before(long groupId, long pollId) {
        return polls.findByWorkspaceIdAndStatusOrderByIdDesc(groupId, PollStatus.CLOSED).stream().filter(p -> p.getId() < pollId).findFirst().map(this::board);
    }

    @Override
    @Transactional(readOnly = true)
    public PollBoard board(TeamPoll poll) {
        var names = members.members(poll.getWorkspaceId()).stream().collect(Collectors.toMap(GroupMember::userId, GroupMember::name));
        var all = votes.findByPollIdOrderById(poll.getId());
        var voters = all.stream().filter(v -> v.getOptionId() != null)
                .collect(Collectors.groupingBy(TeamPollVote::getOptionId,
                Collectors.mapping(v -> names.getOrDefault(v.getUserId(), "#" + v.getUserId()), Collectors.toList())));
        return new PollBoard(poll, options.findByPollIdOrderById(poll.getId()), voters, all.stream().map(TeamPollVote::getUserId).distinct().toList());
    }

    @Override
    public void change(TeamPoll poll, Consumer<TeamPoll> change) {
        change.accept(poll);
        polls.save(poll);
    }

    @Override
    public void addOption(TeamPoll poll, String title) {
        options.save(new TeamPollOption(poll.getId(), title));
    }

    @Override
    public void removeOption(TeamPoll poll, long optionId) {
        votes.deleteAll(votes.findByPollIdOrderById(poll.getId()).stream().filter(v -> Objects.equals(v.getOptionId(), optionId)).toList());
        votes.flush();
        options.deleteById(optionId);
    }

    @Override
    public void vote(TeamPoll poll, long optionId, long userId) {
        var mine = votes.findByPollIdAndUserId(poll.getId(), userId);
        var same = mine.stream().filter(v -> Objects.equals(v.getOptionId(), optionId)).toList();
        if (!poll.isMultiple()) {
            if (mine.size() == 1 && !same.isEmpty()) return;
            votes.deleteAll(mine);
        } else {
            votes.deleteAll(mine.stream().filter(v -> v.getOptionId() == null).toList());
            if (!same.isEmpty()) {
                votes.deleteAll(same);
                return;
            }
        }
        votes.save(new TeamPollVote(poll.getId(), optionId, userId));
    }

    @Override
    public void abstain(TeamPoll poll, long userId) {
        votes.deleteAll(votes.findByPollIdAndUserId(poll.getId(), userId));
        votes.save(new TeamPollVote(poll.getId(), null, userId));
    }

    @Override
    public void clearVotes(TeamPoll poll) {
        votes.deleteAll(votes.findByPollIdOrderById(poll.getId()));
    }

    @Override
    public int closeDue() {
        int closed = 0;
        for (var poll : polls.findByStatusAndCloseAtLessThanEqual(PollStatus.OPEN, time.now().getEpochSecond())) {
            change(poll, p -> p.setStatus(PollStatus.CLOSED));
            contexts.open(poll.getWorkspaceId(), FeatureKind.TEAM_POLL, PollConstants.TALK_STEP, "");
            if (groups.sendToGroup(poll.getWorkspaceId(), OutgoingMessage.of(PollView.result(board(poll))))) closed++;
        }
        return closed;
    }
}
