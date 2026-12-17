package vn.botnhacviec.conversation;

import org.springframework.stereotype.Component;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.VnFormat;
import vn.botnhacviec.reminder.Reminder;
import vn.botnhacviec.reminder.ReminderService;
import vn.botnhacviec.reminder.ReminderService.ActionOutcome;
import vn.botnhacviec.team.TeamNotifier;
import vn.botnhacviec.team.TeamReplies;
import vn.botnhacviec.team.TeamService;
import vn.botnhacviec.team.TeamService.ChangeOutcome;
import vn.botnhacviec.team.WorkspaceChat;
import vn.botnhacviec.user.AppUser;

import java.time.LocalDateTime;
import java.util.Optional;

/** Xử lý bấm nút (hoặc trả lời số trên Zalo), dùng chung cho chat riêng và chat nhóm. */
@Component
public class CallbackHandler {

    static final String TASK_DONE = "td:";

    private final ReminderService reminders;
    private final TeamService team;
    private final TeamNotifier notifier;
    private final TimeProvider time;

    public CallbackHandler(ReminderService reminders, TeamService team, TeamNotifier notifier, TimeProvider time) {
        this.reminders = reminders;
        this.team = team;
        this.notifier = notifier;
        this.time = time;
    }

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

    /** Hoàn thành việc nhóm và báo vào nhóm (trừ khi người dùng bấm ngay trong nhóm đó — tin đã được sửa). */
    ChangeOutcome completeTask(long taskId, AppUser user, IncomingMessage msg) {
        ChangeOutcome out = team.complete(taskId, user, null);
        if (out instanceof ChangeOutcome.Ok ok) {
            boolean pressedInGroup = team.chatOf(ok.task().getWorkspaceId()).map(WorkspaceChat::getExternalChatId)
                    .filter(id -> id.equals(msg.externalChatId())).isPresent();
            if (!pressedInGroup) {
                notifier.sendToGroup(ok.task().getWorkspaceId(), TeamReplies.done(ok.task(), team.nameOf(user.getId())));
            }
        }
        return out;
    }
}
