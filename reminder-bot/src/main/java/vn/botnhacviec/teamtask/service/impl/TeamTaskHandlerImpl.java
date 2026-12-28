package vn.botnhacviec.teamtask.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.domain.ChannelAccount;
import vn.botnhacviec.channel.telegram.TelegramProperties;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.dto.GroupMessage;
import vn.botnhacviec.feature.service.GroupFeatureHandler;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.team.dto.GroupMember;
import vn.botnhacviec.team.service.GroupMemberService;
import vn.botnhacviec.team.service.TeamService;
import vn.botnhacviec.team.utils.TeamReplyBuilder;
import vn.botnhacviec.teamtask.constants.TeamTaskCodes;
import vn.botnhacviec.teamtask.constants.TeamTaskPatterns;
import vn.botnhacviec.user.service.UserService;

import java.time.Instant;
import java.util.Arrays;
import java.util.Optional;
import java.util.regex.Matcher;

/** “Giao Lan mua nước hạn thứ 6”: giao việc cho người bot đã biết tên, không cần gắn @. */
@Service
public class TeamTaskHandlerImpl implements GroupFeatureHandler {

    private final TeamService team;
    private final GroupMemberService members;
    private final UserService users;
    private final VietnameseTimeParser parser;
    private final TimeProvider time;
    private final TelegramProperties telegram;

    public TeamTaskHandlerImpl(TeamService team, GroupMemberService members, UserService users, VietnameseTimeParser parser,
            TimeProvider time, TelegramProperties telegram) {
        this.team = team;
        this.members = members;
        this.users = users;
        this.parser = parser;
        this.time = time;
        this.telegram = telegram;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.TEAM_TASK;
    }

    /** Gắn @tên thì phần giao việc có sẵn lo; tên lạ thì không đoán. */
    @Override
    public Optional<FeatureResult> handle(GroupMessage message) {
        Matcher assign = TeamTaskPatterns.ASSIGN.matcher(message.folded());
        if (!assign.matches() || message.said().question() || !message.source().mentions().isEmpty()) return Optional.empty();
        var group = members.group(message.source().channel(), message.source().externalChatId());
        if (group.isEmpty()) return Optional.empty();
        String[] words = message.original(assign, 1).split(" ");
        for (int n = Math.min(TeamTaskPatterns.MAX_NAME_WORDS, words.length - 1); n > 0; n--) {
            var member = members.find(group.get(), String.join(" ", Arrays.copyOf(words, n)));
            if (member.isPresent()) return Optional.of(assign(message, member.get(), String.join(" ", Arrays.copyOfRange(words, n, words.length))));
        }
        return Optional.empty();
    }

    private FeatureResult assign(GroupMessage message, GroupMember member, String work) {
        var ws = message.group().get();
        var now = time.nowIn(ws.zone());
        var due = parser.parse(TeamTaskPatterns.DUE_WORDS.matcher(work).replaceAll(""), now);
        boolean dated = due.ok() && due.recurrence() == null;
        String said = dated && due.content() != null && !due.content().isBlank() ? due.content() : work;
        String title = Character.toUpperCase(said.charAt(0)) + said.substring(1);
        Instant deadline = dated ? due.eventAt().atZone(ws.zone()).toInstant() : null;
        var assignee = users.find(member.userId()).orElseThrow();
        var made = team.assign(ws, message.speaker().get().user(), assignee, title, deadline);
        boolean reachable = users.accountsOf(member.userId()).stream().anyMatch(ChannelAccount::isDmOpen);
        return FeatureResult.of(TeamTaskCodes.TASK_ASSIGN).with(ResultFields.PERSON, member.name())
                .with(ResultFields.DUE, dated ? due.eventAt().toLocalDate() : null).with(ResultFields.ITEM, title)
                .say(TeamReplyBuilder.assigned(made.task(), team.nameOf(member.userId()), reachable, made.reminders(), telegram.username(),
                        ws.zone(), now.toLocalDate()));
    }
}
