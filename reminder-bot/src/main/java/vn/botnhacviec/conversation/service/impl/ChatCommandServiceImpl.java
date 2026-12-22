package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.account.service.AccountGuardService;
import vn.botnhacviec.account.service.WebAuthService;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.conversation.dto.ChatReply;
import vn.botnhacviec.conversation.service.BriefingSettingService;
import vn.botnhacviec.conversation.service.ChatCommandService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.ItemDeletionService;
import vn.botnhacviec.conversation.service.ReminderCommandService;
import vn.botnhacviec.conversation.utils.ChatInputParser;
import vn.botnhacviec.conversation.utils.ReplyBuilder;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.team.service.TeamService;
import vn.botnhacviec.team.utils.TeamReplyBuilder;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.service.UserService;
import vn.botnhacviec.user.service.UserService.LinkOutcome;

import java.util.Locale;

@Service
public class ChatCommandServiceImpl implements ChatCommandService {

    private final WebAuthService webAuth;
    private final AssistantService assistant;
    private final AccountGuardService guard;
    private final TimeProvider time;
    private final ConversationMemoryService conversationMemoryService;
    private final TeamService team;
    private final ItemDeletionService itemDeletionService;
    private final UserService users;
    private final BriefingSettingService briefingSettingService;
    private final ReminderCommandService reminderCommandService;

    public ChatCommandServiceImpl(
            WebAuthService webAuth,
            AssistantService assistant,
            AccountGuardService guard,
            TimeProvider time,
            ConversationMemoryService conversationMemoryService,
            TeamService team,
            ItemDeletionService itemDeletionService,
            UserService users,
            BriefingSettingService briefingSettingService,
            ReminderCommandService reminderCommandService) {
        this.webAuth = webAuth;
        this.assistant = assistant;
        this.guard = guard;
        this.time = time;
        this.conversationMemoryService = conversationMemoryService;
        this.team = team;
        this.itemDeletionService = itemDeletionService;
        this.users = users;
        this.briefingSettingService = briefingSettingService;
        this.reminderCommandService = reminderCommandService;
    }

    @Override
    public void handleCommand(UserContext ctx, String text, ChatReply reply, IncomingMessage msg, AssistantService.Out out) {
        String[] parts = text.split("\\s+", 2);
        String cmd = parts[0].substring(1).toLowerCase(Locale.ROOT);
        int at = cmd.indexOf('@'); // "/list@ten_bot" trong Telegram
        if (at >= 0) {
            cmd = cmd.substring(0, at);
        }
        String arg = parts.length > 1 ? parts[1].strip() : "";
        AppUser user = ctx.user();

        switch (cmd) {
            case "start" -> reply.send(ReplyBuilder.welcome(user.getDisplayName()));
            case "help", "huongdan", "trogiup" -> reply.send(ReplyBuilder.help());
            case "menu" -> reply.send(ReplyBuilder.menu());
            case "id" -> reply.send(ReplyBuilder.text("Mã " + msg.channel() + " của bạn là " + msg.externalUserId()));
            case "privacy" -> reply.send(ReplyBuilder.text("Quyền riêng tư, xuất và xóa dữ liệu: " + webAuth.dashboardUrl() + "privacy.html"));
            case "pin" -> reply.send(ReplyBuilder.text("Không gửi PIN vào chat. Nhắn /dangnhap rồi vào Cài đặt → Bảo mật để đặt PIN hoặc mở chat."));
            case "khoa" -> {
                assistant.clearMemory(user.getId());
                guard.lock(user.getId());
                reply.send(ReplyBuilder.text(guard.protectedByPin(user.getId()) ? "Đã khóa các phiên và chat riêng." : "Bạn chưa có PIN. Xem /pin."));
            }
            case "list", "ds", "danhsach" -> reminderCommandService.listReminders(user, out, 0);
            case "xoa", "del", "delete" -> reminderCommandService.delete(ctx, arg, reply);
            case "sua", "edit" -> reminderCommandService.edit(user, arg, reply);
            case "caidat", "settings" -> reply.send(ReplyBuilder.settings(user, ctx.personal(), time.now()));
            case "tomtat" -> briefingSettingService.digest(user, arg, reply);
            case "bantin" -> {
                briefingSettingService.briefing(user, arg, reply);
                ChatInputParser.clock(arg.strip().split("\\s+")[0]).ifPresent(t -> conversationMemoryService.topic(ctx.account().getId(), "G", t.toString()));
            }
            case "yenlang" -> briefingSettingService.quiet(user, arg, reply);
            case "cuatoi", "viec" -> reply.send(TeamReplyBuilder.myTasks(team.openTasksOf(user.getId()), user.zone(),
                    reminderCommandService.today(user), time.now()));
            case "xong", "done" -> reminderCommandService.completeTask(ctx, arg, reply, msg);
            case "lienket", "link" -> link(ctx, arg, reply);
            case "dangnhap", "login", "web", "app", "dashboard" -> reply.send(OutgoingMessage.login(webAuth.createLoginLink(user.getId())));
            case "ghi", "luu", "note" -> reply.send(assistant.saveText(user, arg, out));
            case "ghichu", "notes" -> assistant.list(user, out, 0);
            case "xoaghichu" -> reply.send(itemDeletionService.askNote(user, ctx.account().getId(), arg));
            case "tim", "timkiem", "search" -> {
                if (arg.isBlank()) {
                    reply.send(ReplyBuilder.text("Gõ /tim <từ khóa>, ví dụ: /tim wifi"));
                } else if (!assistant.search(user, arg, out)) {
                    reply.send(ReplyBuilder.text("🔎 Không tìm thấy ghi chú nào có \"" + arg + "\"."));
                }
            }
            case "hoi", "ask" -> {
                if (arg.isBlank()) {
                    reply.send(ReplyBuilder.text("Gõ /hoi <câu hỏi>, ví dụ: /hoi mật khẩu wifi nhà Nam là gì"));
                } else if (!assistant.answer(user, arg, out)) {
                    reply.send(ReplyBuilder.text("🤔 Mình không thấy bạn lưu thông tin này."));
                }
            }
            default -> reply.send(ReplyBuilder.text("Mình không biết lệnh /" + cmd + ". Gõ /help để xem các lệnh nhé."));
        }
    }

    private void link(UserContext ctx, String arg, ChatReply reply) {
        if (arg.isBlank()) {
            String code = users.createLinkCode(ctx.user().getId());
            reply.send(ReplyBuilder.text("🔗 Mã liên kết của bạn: " + code + " (hết hạn sau 10 phút)\n"
                    + "Mở bot trên nền tảng còn lại (Zalo/Telegram) và nhắn: /lienket " + code));
            return;
        }
        LinkOutcome out = users.redeemLinkCode(arg, ctx);
        reply.send(ReplyBuilder.text(switch (out) {
            case LinkOutcome.Linked l -> "✅ Đã liên kết tài khoản! Nhắc việc và việc nhóm của bạn giờ dùng chung "
                    + "trên các nền tảng. Gõ /list để xem.";
            case LinkOutcome.AlreadyLinked a -> "Hai tài khoản này đã là một rồi 👍";
            case LinkOutcome.Invalid i -> "❌ Mã không đúng hoặc đã hết hạn. Tạo mã mới bằng /lienket ở nền tảng kia.";
        }));
    }
}
