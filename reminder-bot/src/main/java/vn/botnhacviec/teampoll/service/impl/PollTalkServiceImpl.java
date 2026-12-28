package vn.botnhacviec.teampoll.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ItemWordPatterns;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.dto.GroupMessage;
import vn.botnhacviec.feature.service.GroupContextService;
import vn.botnhacviec.feature.service.GroupNoticeService;
import vn.botnhacviec.feature.service.WhenReader;
import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.team.dto.GroupMember;
import vn.botnhacviec.team.service.GroupMemberService;
import vn.botnhacviec.teampoll.constants.PollCodes;
import vn.botnhacviec.teampoll.constants.PollConstants;
import vn.botnhacviec.teampoll.constants.PollMessages;
import vn.botnhacviec.teampoll.constants.PollStatus;
import vn.botnhacviec.teampoll.dto.PollBoard;
import vn.botnhacviec.teampoll.service.PollTalkService;
import vn.botnhacviec.teampoll.service.TeamPollService;
import vn.botnhacviec.teampoll.utils.PollView;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

import static vn.botnhacviec.language.utils.SpendingText.money;
import static vn.botnhacviec.teampoll.constants.PollPatterns.*;

@Service
public class PollTalkServiceImpl implements PollTalkService {

    private final TeamPollService polls;
    private final GroupMemberService members;
    private final GroupContextService contexts;
    private final GroupNoticeService notices;
    private final WhenReader when;

    public PollTalkServiceImpl(TeamPollService polls, GroupMemberService members, GroupContextService contexts, GroupNoticeService notices, WhenReader when) {
        this.polls = polls;
        this.members = members;
        this.contexts = contexts;
        this.notices = notices;
        this.when = when;
    }

    private void open(GroupMessage message, String step, String value) {
        contexts.open(message.groupId(), FeatureKind.TEAM_POLL, step, value);
    }

    @Override
    public Optional<FeatureResult> answer(GroupMessage message, FeatureContext talk) {
        var latest = members.group(message.source().channel(), message.source().externalChatId()).flatMap(polls::latest);
        if (latest.isEmpty()) return Optional.empty();
        var board = latest.get();
        if (!talk.at(PollConstants.TALK_STEP)) {
            var answer = confirm(message, board, talk);
            if (answer.isPresent()) return answer;
        }
        var known = result(message, board).or(() -> afterwards(message, board));
        if (known.isPresent() || board.poll().getStatus() != PollStatus.OPEN) return known;
        return edit(message, board);
    }

    // ------------------------------------------------------------------ chỉnh cuộc đang mở

    private Optional<FeatureResult> edit(GroupMessage message, PollBoard board) {
        String said = message.folded();
        if (MULTIPLE.matcher(said).matches()) {
            polls.change(board.poll(), p -> p.setMultiple(true));
            return Optional.of(FeatureResult.of(PollCodes.POLL_SET).with(ResultFields.MULTIPLE, true).say(PollMessages.MULTIPLE));
        }
        if (ANONYMOUS.matcher(said).matches()) {
            polls.change(board.poll(), p -> p.setAnonymous(true));
            return Optional.of(FeatureResult.of(PollCodes.POLL_SET).with(ResultFields.ANONYMOUS, true).say(PollMessages.ANONYMOUS));
        }
        Matcher at = CLOSE_AT.matcher(said);
        if (at.matches()) return when.time(message.original(at, at.group(1) != null ? 1 : 2), message.now()).map(t -> closeAt(message, board, t));
        if (CANCEL.matcher(said).matches()) {
            polls.change(board.poll(), p -> p.setStatus(PollStatus.CANCELLED));
            contexts.close(message.groupId());
            return Optional.of(FeatureResult.of(PollCodes.POLL_CANCEL).say(PollMessages.CANCELLED));
        }
        if (CHANGE_QUESTION.matcher(said).matches()) return Optional.of(FeatureResult.ask(PollMessages.ASK_RECREATE));
        Matcher add = ADD.matcher(said);
        if (add.matches()) return Optional.of(add(message, board, message.original(add, 1)));
        Matcher remove = REMOVE.matcher(said);
        return remove.matches() ? TeamPollHandlerImpl.option(board, remove.group(1)).map(o -> {
            open(message, PollConstants.REMOVE_STEP, o.getId().toString());
            return FeatureResult.ask(PollMessages.ASK_REMOVE.formatted(o.getTitle()));
        }) : Optional.empty();
    }

    private FeatureResult add(GroupMessage message, PollBoard board, String title) {
        if (TeamPollHandlerImpl.option(board, title).isPresent()) return FeatureResult.ask(PollMessages.KNOWN_OPTION.formatted(title));
        if (board.options().size() >= PollConstants.MAX_OPTIONS) return FeatureResult.ask(PollMessages.TOO_MANY.formatted(PollConstants.MAX_OPTIONS));
        polls.addOption(board.poll(), title.length() > PollConstants.MAX_TITLE ? title.substring(0, PollConstants.MAX_TITLE) : title);
        open(message, PollConstants.TALK_STEP, "");
        return FeatureResult.of(PollCodes.POLL_ADD).with(ResultFields.OPTION, title).with(ResultFields.BY, message.name())
                .say(PollView.board(polls.board(board.poll())));
    }

    /** Giờ đã qua trong ngày thì hiểu là ngày mai. */
    private static LocalDateTime next(GroupMessage message, LocalTime at) {
        LocalDateTime today = message.today().atTime(at);
        return today.isAfter(message.now()) ? today : today.plusDays(1);
    }

    private static long epoch(GroupMessage message, LocalDateTime at) {
        return at.atZone(message.group().get().zone()).toEpochSecond();
    }

    private FeatureResult closeAt(GroupMessage message, PollBoard board, LocalTime at) {
        var close = next(message, at);
        polls.change(board.poll(), p -> p.setCloseAt(epoch(message, close)));
        return FeatureResult.of(PollCodes.POLL_SET).with(ResultFields.CLOSE_AT, at).say(PollMessages.CLOSE_AT.formatted(VnFormat.when(close, message.today())));
    }

    // ------------------------------------------------------------------ kết quả

    private Optional<FeatureResult> result(GroupMessage message, PollBoard board) {
        String said = message.folded();
        boolean open = board.poll().getStatus() == PollStatus.OPEN;
        if (open && CLOSE.matcher(said).matches()) {
            polls.change(board.poll(), p -> p.setStatus(PollStatus.CLOSED));
            open(message, PollConstants.TALK_STEP, "");
            return Optional.of(FeatureResult.of(PollCodes.POLL_CLOSE).say(PollView.result(board)));
        }
        if (LEADING.matcher(said).matches()) return Optional.of(FeatureResult.of(PollCodes.POLL_RESULT).say(PollView.leading(board)));
        if (MISSING.matcher(said).matches()) {
            String waiting = waiting(message, board);
            return Optional.of(FeatureResult.of(PollCodes.POLL_RESULT).with(ResultFields.FIELD, "missing")
                    .say(waiting.isEmpty() ? PollMessages.REMIND_NONE : PollMessages.MISSING.formatted(waiting)));
        }
        if (REMIND.matcher(said).matches()) {
            String waiting = waiting(message, board);
            return Optional.of(FeatureResult.of(PollCodes.POLL_REMIND)
                    .say(waiting.isEmpty() ? PollMessages.REMIND_NONE
                    : PollMessages.REMIND.formatted(waiting, board.poll().getQuestion())));
        }
        Matcher who = WHO.matcher(said);
        if (who.matches()) return TeamPollHandlerImpl.option(board, who.group(1))
                .map(o -> FeatureResult.of(PollCodes.POLL_RESULT).with(ResultFields.OPTION, o.getTitle())
                .say(board.poll().isAnonymous() ? PollMessages.HIDDEN : board.votes(o) == 0 ? PollMessages.WHO_NONE.formatted(o.getTitle())
                        : PollMessages.WHO.formatted(o.getTitle(), String.join(", ", board.voters().get(o.getId())))));
        if (TIE_HELP.matcher(said).matches()) return Optional.of(FeatureResult.of(PollCodes.POLL_HELP).with(ResultFields.TOPIC, "tie")
                .say(PollMessages.TIE_HELP));
        if (!TIE.matcher(said).matches() || board.leaders().isEmpty()) return Optional.empty();
        return Optional.of(FeatureResult.of(PollCodes.POLL_TIE)
                .say((board.leaders().size() > 1 ? PollMessages.TIE_NOW : PollMessages.TIE_NOT)
                .formatted(PollView.titles(board.leaders()))));
    }

    private String waiting(GroupMessage message, PollBoard board) {
        return members.members(message.groupId()).stream().filter(m -> !board.voted().contains(m.userId())).map(GroupMember::name)
                .collect(Collectors.joining(", "));
    }

    /** Việc hay làm sau khi chốt: đặt nhắc cho nhóm, chia tiền, mở lại. */
    private Optional<FeatureResult> afterwards(GroupMessage message, PollBoard board) {
        String said = message.folded();
        if (REOPEN.matcher(said).matches()) {
            polls.change(board.poll(), p -> {
                p.setStatus(PollStatus.OPEN);
                p.setCloseAt(null);
            });
            return Optional.of(FeatureResult.of(PollCodes.POLL_REOPEN).say(PollView.board(polls.board(board.poll()))));
        }
        if (RESTART.matcher(said).matches()) {
            open(message, PollConstants.RESTART_STEP, "");
            return Optional.of(FeatureResult.ask(PollMessages.ASK_RESTART));
        }
        if (HISTORY.matcher(said).matches()) return Optional.of(FeatureResult.of(PollCodes.POLL_HISTORY)
                .say(polls.before(message.groupId(), board.poll().getId())
                .map(b -> PollMessages.HISTORY.formatted(b.poll().getQuestion(), b.leaders().isEmpty() ? PollMessages.NOTHING
                        : PollView.titles(b.leaders()))).orElse(PollMessages.HISTORY_NONE)));
        Matcher split = SPLIT.matcher(said);
        if (split.matches()) return split(message, board, split);
        Matcher time = SET_TIME.matcher(said);
        if (!time.matches()) return Optional.empty();
        String at = message.original(time, time.group(1) != null ? 1 : 2);
        return when.time(at, message.now()).map(t -> notice(message, board, at, t));
    }

    private FeatureResult notice(GroupMessage message, PollBoard board, String said, LocalTime at) {
        LocalDateTime fire = when.date(said, message.now()).map(d -> d.atTime(at)).orElseGet(() -> next(message, at));
        String chosen = board.leaders().size() == 1 ? board.poll().getQuestion() + ", " + board.leaders().getFirst().getTitle() : board.poll().getQuestion();
        notices.schedule(message.groupId(), PollMessages.NOTICE.formatted(chosen), fire.atZone(message.group().get().zone()).toInstant());
        return FeatureResult.of(PollCodes.TEAM_REMINDER_ADD).with(ResultFields.TIME, at)
                .say(PollMessages.NOTICE_SET.formatted(VnFormat.when(fire, message.today()), chosen));
    }

    private Optional<FeatureResult> split(GroupMessage message, PollBoard board, Matcher split) {
        var total = MoneyWordsReader.first(message.original(split, 1));
        if (total.isEmpty()) return Optional.empty();
        int people = split.group(2) != null ? Integer.parseInt(split.group(2)) : board.voted().size();
        var result = FeatureResult.of(PollCodes.EXPENSE_SPLIT).with(ResultFields.AMOUNT, total.getAsLong());
        if (people < 2) return Optional.of(result.say(PollMessages.SHARED_UNKNOWN.formatted(message.original(split, 1))));
        long each = total.getAsLong() / people / 1000 * 1000;
        long rest = total.getAsLong() - each * people;
        return Optional.of(result.say(PollMessages.SHARED_BILL.formatted(money(total.getAsLong()), people, money(each), rest == 0 ? ""
                : PollMessages.SHARED_REST.formatted(money(rest)))));
    }

    private Optional<FeatureResult> confirm(GroupMessage message, PollBoard board, FeatureContext talk) {
        boolean yes = ItemWordPatterns.YES.matcher(message.folded()).matches();
        if (!yes && !ItemWordPatterns.NO.matcher(message.folded()).matches()) return Optional.empty();
        open(message, PollConstants.TALK_STEP, "");
        if (!yes) return Optional.of(FeatureResult.of(PollCodes.NONE).say(PollMessages.KEPT));
        if (talk.at(PollConstants.RESTART_STEP)) {
            polls.clearVotes(board.poll());
            polls.change(board.poll(), p -> p.setStatus(PollStatus.OPEN));
            return Optional.of(FeatureResult.of(PollCodes.POLL_RESTART).say(PollView.board(polls.board(board.poll()))));
        }
        var option = board.options().stream().filter(o -> o.getId().toString().equals(talk.value())).findFirst();
        if (option.isEmpty()) return Optional.empty();
        polls.removeOption(board.poll(), option.get().getId());
        return Optional.of(FeatureResult.of(PollCodes.POLL_REMOVE).with(ResultFields.OPTION, option.get().getTitle())
                .say(PollView.board(polls.board(board.poll()))));
    }
}
