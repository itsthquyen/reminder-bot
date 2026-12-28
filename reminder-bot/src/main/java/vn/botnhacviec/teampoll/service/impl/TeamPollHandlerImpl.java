package vn.botnhacviec.teampoll.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.dto.GroupMessage;
import vn.botnhacviec.feature.service.GroupContextService;
import vn.botnhacviec.feature.service.GroupFeatureHandler;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.team.service.GroupMemberService;
import vn.botnhacviec.teampoll.constants.PollCodes;
import vn.botnhacviec.teampoll.constants.PollConstants;
import vn.botnhacviec.teampoll.constants.PollMessages;
import vn.botnhacviec.teampoll.constants.PollWords;
import vn.botnhacviec.teampoll.domain.TeamPollOption;
import vn.botnhacviec.teampoll.dto.PollBoard;
import vn.botnhacviec.teampoll.service.PollTalkService;
import vn.botnhacviec.teampoll.service.TeamPollService;
import vn.botnhacviec.teampoll.utils.PollReader;
import vn.botnhacviec.teampoll.utils.PollView;

import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;

import static vn.botnhacviec.teampoll.constants.PollPatterns.*;

/** Tạo bình chọn và nhận phiếu bằng nút hoặc bằng chữ. */
@Service
public class TeamPollHandlerImpl implements GroupFeatureHandler {

    private final TeamPollService polls;
    private final PollTalkService talks;
    private final GroupMemberService members;
    private final GroupContextService contexts;

    public TeamPollHandlerImpl(TeamPollService polls, PollTalkService talks, GroupMemberService members, GroupContextService contexts) {
        this.polls = polls;
        this.talks = talks;
        this.members = members;
        this.contexts = contexts;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.TEAM_POLL;
    }

    @Override
    public Optional<FeatureResult> handle(GroupMessage message) {
        var draft = PollReader.read(message);
        if (draft.isPresent()) return Optional.of(create(message, draft.get()));
        // Phiếu bằng chữ vẫn nhận khi nhóm đã nói sang chuyện khác, miễn là cuộc bình chọn còn mở
        var group = members.group(message.source().channel(), message.source().externalChatId());
        return group.flatMap(polls::open).filter(b -> recent(message, b)).flatMap(b -> vote(message, b));
    }

    private static boolean recent(GroupMessage message, PollBoard board) {
        long now = message.now().toEpochSecond(ZoneOffset.UTC);
        // Lệch múi giờ không đáng kể so với một ngày
        return now - board.poll().getCreatedAt() <= PollConstants.TEXT_VOTES_FOR.toSeconds() + ZoneOffset.MAX.getTotalSeconds();
    }

    private FeatureResult create(GroupMessage message, PollReader.Draft draft) {
        if (draft.options().size() > PollConstants.MAX_OPTIONS) return FeatureResult.ask(PollMessages.TOO_MANY.formatted(PollConstants.MAX_OPTIONS));
        var board = polls.create(message.groupId(), message.userId(), draft.question(), draft.options());
        contexts.open(message.groupId(), kind(), PollConstants.TALK_STEP, "");
        return FeatureResult.of(PollCodes.POLL_CREATE).say(PollView.board(board));
    }

    @Override
    public Optional<FeatureResult> followUp(GroupMessage message, FeatureContext talk) {
        return PollReader.read(message).isPresent() ? handle(message) : talks.answer(message, talk);
    }

    // ------------------------------------------------------------------ phiếu

    @Override
    public Optional<FeatureResult> press(GroupMessage message, String data) {
        long option = Long.parseLong(data);
        var board = polls.open(message.groupId()).filter(b -> b.options().stream().anyMatch(o -> o.getId() == option));
        if (board.isEmpty()) return Optional.empty();
        polls.vote(board.get().poll(), option, message.userId());
        return Optional.of(FeatureResult.of(PollCodes.POLL_VOTE).with(ResultFields.PERSON, message.name())
                .say(PollView.board(polls.board(board.get().poll()))));
    }

    private Optional<FeatureResult> vote(GroupMessage message, PollBoard board) {
        String said = message.folded();
        if (message.said().question()) return Optional.empty();
        if (ABSTAIN.matcher(said).matches()) {
            polls.abstain(board.poll(), message.userId());
            return Optional.of(FeatureResult.of(PollCodes.POLL_ABSTAIN).with(ResultFields.PERSON, message.name())
                    .say(PollMessages.ABSTAINED.formatted(message.name())));
        }
        Matcher two = TWO_NUMBERS.matcher(said);
        if (two.matches()) return Optional.of(two(message, board, Integer.parseInt(two.group(1)), Integer.parseInt(two.group(2))));
        Matcher number = NUMBER_VOTE.matcher(said);
        if (number.matches()) {
            int n = Integer.parseInt(number.group(1));
            if (n < 1 || n > board.options().size()) return Optional.of(FeatureResult.ask(PollMessages.NO_OPTION.formatted(board.options()
                    .size(), board.options().size())));
            return Optional.of(record(message, board, board.options().get(n - 1)));
        }
        Matcher ordinal = ORDINAL_VOTE.matcher(said);
        if (ordinal.matches()) return ordinal(ordinal.group(1), board.options()).map(o -> record(message, board, o));
        Matcher same = SAME_AS.matcher(said);
        if (same.matches()) {
            var chosen = chosenBy(board, message.original(same, 1));
            if (chosen.isPresent()) return Optional.of(record(message, board, chosen.get()));
        }
        Matcher word = WORD_VOTE.matcher(said);
        return word.matches() ? option(board, word.group(1)).map(o -> record(message, board, o)) : Optional.empty();
    }

    private FeatureResult two(GroupMessage message, PollBoard board, int a, int b) {
        int size = board.options().size();
        if (Math.min(a, b) < 1 || Math.max(a, b) > size) return FeatureResult.ask(PollMessages.NO_OPTION.formatted(size, size));
        if (!board.poll().isMultiple()) return FeatureResult.ask(PollMessages.ONE_ONLY);
        record(message, board, board.options().get(a - 1));
        return record(message, board, board.options().get(b - 1));
    }

    private FeatureResult record(GroupMessage message, PollBoard board, TeamPollOption option) {
        // Người bỏ phiếu bằng chữ cũng được ghi vào danh sách người bot biết
        message.groupId();
        polls.vote(board.poll(), option.getId(), message.userId());
        contexts.open(message.groupId(), kind(), PollConstants.TALK_STEP, "");
        String title = board.poll().isAnonymous() ? "" : option.getTitle();
        return FeatureResult.of(PollCodes.POLL_VOTE).with(ResultFields.OPTION, option.getTitle()).with(ResultFields.PERSON, message.name())
                .say(title.isEmpty() ? PollMessages.VOTED_HIDDEN.formatted(message.name()) : PollMessages.VOTED.formatted(message.name(), title));
    }

    private static Optional<TeamPollOption> ordinal(String said, List<TeamPollOption> options) {
        int at = switch (said) {
            case PollWords.HAI -> 2;
            case PollWords.BA -> 3;
            case PollWords.TU -> 4;
            case PollWords.CUOI, PollWords.CUOI_CUNG -> options.size();
            default -> 1;
        };
        return at <= options.size() ? Optional.of(options.get(at - 1)) : Optional.empty();
    }

    public static Optional<TeamPollOption> option(PollBoard board, String said) {
        String wanted = ChatLanguage.fold(said);
        return board.options().stream().filter(o -> ChatLanguage.fold(o.getTitle()).equals(wanted)).findFirst();
    }

    private Optional<TeamPollOption> chosenBy(PollBoard board, String person) {
        String wanted = ChatLanguage.fold(person);
        return board.options().stream().filter(o -> board.voters().getOrDefault(o.getId(), List.of()).stream()
                .anyMatch(n -> ChatLanguage.fold(n).equals(wanted))).findFirst();
    }
}
