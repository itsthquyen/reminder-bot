package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.service.ReminderButtonService;
import vn.botnhacviec.conversation.utils.CallbackData;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.reminder.service.ReminderService.ActionOutcome;
import vn.botnhacviec.team.domain.WorkspaceChat;
import vn.botnhacviec.team.service.TeamNotificationService;
import vn.botnhacviec.team.service.TeamService;
import vn.botnhacviec.team.service.TeamService.ChangeOutcome;
import vn.botnhacviec.team.utils.TeamReplyBuilder;
import vn.botnhacviec.user.domain.AppUser;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class ReminderButtonServiceImpl implements ReminderButtonService {

    public static final String TASK_DONE = "td:";

    private final ReminderService reminders;
    private final TeamService team;
    private final TeamNotificationService notifier;
    private final TimeProvider time;

    public ReminderButtonServiceImpl(ReminderService reminders, TeamService team, TeamNotificationService notifier, TimeProvider time) {
        this.reminders = reminders;
        this.team = team;
        this.notifier = notifier;
        this.time = time;
    }

    @Override
    public void handle(IncomingMessage msg, ChannelAdapter adapter, AppUser user) {
        String data = msg.callbackData();
        if (data != null && data.startsWith(TASK_DONE)) {
            taskDone(msg, adapter, user, data.substring(TASK_DONE.length()));
            return;
        }
        Optional<CallbackData.Parsed> parsed = CallbackData.decode(data);
        if (parsed.isEmpty()) {
            adapter.acknowledge(msg, "Nút này không còn dùng được", null);
            return;
        }
        ActionOutcome outcome = reminders.act(user, parsed.get().reminderId(), parsed.get().action());
        if (!(outcome instanceof ActionOutcome.Ok ok)) {
            adapter.acknowledge(msg, "Nhắc này không còn nữa", null);
            return;
        }
        switch (parsed.get().action()) {
            case DONE -> {
                adapter.acknowledge(msg, "Tuyệt vời! 🎉", "✔️ Đã xong");
                Reminder r = ok.reminder();
                if (r.getGroupTaskId() != null) {
                    completeTask(r.getGroupTaskId(), user, msg);
                }
            }
            case CANCEL -> adapter.acknowledge(msg, "Đã hủy", "❌ Đã hủy nhắc này");
            default -> {
                String when = VnFormat.when(LocalDateTime.ofInstant(ok.newTime(), user.zone()),
                        time.nowIn(user.zone()).toLocalDate());
                adapter.acknowledge(msg, "Sẽ nhắc lại lúc " + when, "⏰ Nhắc lại lúc " + when);
            }
        }
    }

    private void taskDone(IncomingMessage msg, ChannelAdapter adapter, AppUser user, String idText) {
        long id;
        try {
            id = Long.parseLong(idText);
        } catch (NumberFormatException e) {
            adapter.acknowledge(msg, "Nút này không còn dùng được", null);
            return;
        }
        ChangeOutcome out = completeTask(id, user, msg);
        switch (out) {
            case ChangeOutcome.Ok ok -> adapter.acknowledge(msg, "Tuyệt vời! 🎉", "✔️ " + team.nameOf(user.getId()) + " đã xong");
            case ChangeOutcome.Forbidden f -> adapter.acknowledge(msg, "Chỉ người được giao hoặc trưởng nhóm mới bấm được", null);
            case ChangeOutcome.AlreadyClosed c -> adapter.acknowledge(msg, "Việc này đã đóng rồi", null);
            case ChangeOutcome.NotFound n -> adapter.acknowledge(msg, "Việc này không còn nữa", null);
        }
    }

    @Override
    public ChangeOutcome completeTask(long taskId, AppUser user, IncomingMessage msg) {
        ChangeOutcome out = team.complete(taskId, user, null);
        if (out instanceof ChangeOutcome.Ok ok) {
            boolean pressedInGroup = team.chatOf(ok.task().getWorkspaceId()).map(WorkspaceChat::getExternalChatId)
                    .filter(id -> id.equals(msg.externalChatId())).isPresent();
            if (!pressedInGroup) {
                notifier.sendToGroup(ok.task().getWorkspaceId(), TeamReplyBuilder.done(ok.task(), team.nameOf(user.getId())));
            }
        }
        return out;
    }
}
