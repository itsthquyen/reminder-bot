package vn.botnhacviec.teampoll.utils;

import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.GroupFeatureRouter;
import vn.botnhacviec.teampoll.constants.PollMessages;
import vn.botnhacviec.teampoll.constants.PollStatus;
import vn.botnhacviec.teampoll.domain.TeamPollOption;
import vn.botnhacviec.teampoll.dto.PollBoard;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public final class PollView {

    private static final String BUTTON = GroupFeatureRouter.BUTTON_PREFIX + FeatureKind.TEAM_POLL.key() + ":";

    private PollView() {
    }

    public static OutgoingMessage board(PollBoard board) {
        var options = board.options();
        String lines = IntStream.range(0, options.size())
                .mapToObj(i -> PollMessages.OPTION.formatted(i + 1, options.get(i).getTitle(), votes(board, options.get(i))))
                .collect(Collectors.joining());
        String how = board.poll().isMultiple() ? PollMessages.HOW_MANY : PollMessages.HOW;
        if (board.poll().getStatus() != PollStatus.OPEN) return OutgoingMessage.of(PollMessages.BOARD.formatted(board.poll().getQuestion(),
                lines, "", result(board)));
        var buttons = IntStream.range(0, options.size())
                .mapToObj(i -> List.of(new Button(PollMessages.BUTTON.formatted(i + 1, options.get(i).getTitle()), BUTTON + options.get(i)
                .getId()))).toList();
        return new OutgoingMessage(PollMessages.BOARD.formatted(board.poll().getQuestion(), lines, "", how), buttons);
    }

    private static String votes(PollBoard board, TeamPollOption option) {
        int votes = board.votes(option);
        return votes == 0 ? "" : PollMessages.VOTES.formatted(votes, names(board, option));
    }

    private static String names(PollBoard board, TeamPollOption option) {
        return board.poll().isAnonymous() ? "" : PollMessages.VOTERS.formatted(String.join(", ", board.voters().getOrDefault(option.getId(), List.of())));
    }

    public static String titles(List<TeamPollOption> options) {
        return options.stream().map(TeamPollOption::getTitle).collect(Collectors.joining(", "));
    }

    /** Kết quả khi đã chốt; hòa thì nói là hòa. */
    public static String result(PollBoard board) {
        var leaders = board.leaders();
        if (leaders.isEmpty()) return PollMessages.NO_VOTES;
        int votes = board.votes(leaders.getFirst());
        if (leaders.size() > 1) return PollMessages.TIE.formatted(votes, titles(leaders));
        return PollMessages.WINNER.formatted(leaders.getFirst().getTitle(), votes, board.total(), names(board, leaders.getFirst()));
    }

    public static String leading(PollBoard board) {
        var leaders = board.leaders();
        if (leaders.isEmpty()) return PollMessages.NOBODY_YET;
        int votes = board.votes(leaders.getFirst());
        String rest = board.options().stream().filter(o -> !leaders.contains(o) && board.votes(o) > 0)
                .map(o -> " " + o.getTitle() + " " + board.votes(o) + ".").collect(Collectors.joining());
        return leaders.size() > 1 ? PollMessages.LEADING_TIE.formatted(titles(leaders), votes, rest)
                : PollMessages.LEADING.formatted(leaders.getFirst().getTitle(), votes, rest);
    }
}
