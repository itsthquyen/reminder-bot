package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.account.service.WebAuthService;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.conversation.constants.ChatCommandMessages;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.TopicKind;
import vn.botnhacviec.conversation.service.BriefingSettingService;
import vn.botnhacviec.conversation.service.ChatCommandService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.ItemDeletionService;
import vn.botnhacviec.conversation.service.ReminderCommandService;
import vn.botnhacviec.conversation.utils.ChatInputParser;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.messaging.dto.ChatReply;
import vn.botnhacviec.messaging.utils.ReplyBuilder;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.team.service.TeamService;
import vn.botnhacviec.team.utils.TeamReplyBuilder;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.service.UserService.LinkOutcome;
import vn.botnhacviec.user.service.UserService;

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
        // "/list@ten_bot" trong Telegram
        String cmd = parts[0].substring(1).toLowerCase(Locale.ROOT).split("@", 2)[0];
        String arg = parts.length > 1 ? parts[1].strip() : "";
        AppUser user = ctx.user();

        switch (cmd) {
            case ConversationWords.START -> {
                reply.send(ReplyBuilder.start(user.getDisplayName()));
                reply.send(ReplyBuilder.tryOut());
            }
            case ConversationWords.HELP, ConversationWords.HUONGDAN, ConversationWords.TROGIUP -> reply.send(ReplyBuilder.help());
            case ConversationWords.MENU -> reply.send(ReplyBuilder.menu());
            case ConversationWords.ID -> reply.send(ReplyBuilder.text(ChatCommandMessages.MA_CUA_BAN_LA.formatted(msg.channel(), msg.externalUserId())));
            case ConversationWords.PRIVACY -> reply.send(ReplyBuilder.text(ChatCommandMessages.QUYEN_RIENG_TU_XUAT_VA.formatted(webAuth.dashboardUrl())));
            case ConversationWords.PIN -> reply.send(ReplyBuilder.text(ChatCommandMessages.KHONG_GUI_PIN_VAO_CHAT));
            case ConversationWords.KHOA -> {
                assistant.clearMemory(user.getId());
                guard.lock(user.getId());
                reply.send(ReplyBuilder.text(guard.protectedByPin(user.getId()) ? ChatCommandMessages.DA_KHOA_CAC_PHIEN_VA
                        : ChatCommandMessages.BAN_CHUA_CO_PIN_XEM));
            }
            case ConversationWords.LIST, ConversationWords.DS, ConversationWords.DANHSACH -> reminderCommandService.listReminders(user, out, 0);
            case ConversationWords.XOA, ConversationWords.DEL, ConversationWords.DELETE -> reminderCommandService.delete(ctx, arg, reply);
            case ConversationWords.SUA, ConversationWords.EDIT -> reminderCommandService.edit(user, arg, reply);
            case ConversationWords.CAIDAT, ConversationWords.SETTINGS -> reply.send(ReplyBuilder.settings(user, ctx.personal(), time.now()));
            case ConversationWords.TOMTAT -> briefingSettingService.digest(user, arg, reply);
            case ConversationWords.BANTIN -> {
                briefingSettingService.briefing(user, arg, reply);
                ChatInputParser.clock(arg.strip().split("\\s+")[0])
                        .ifPresent(t -> conversationMemoryService.topic(ctx.account().getId(), TopicKind.BRIEFING, t.toString()));
            }
            case ConversationWords.YENLANG -> briefingSettingService.quiet(user, arg, reply);
            case ConversationWords.CUATOI, ConversationWords.VIEC -> reply.send(TeamReplyBuilder.myTasks(team.openTasksOf(user.getId()), user.zone(),
                    reminderCommandService.today(user), time.now()));
            case ConversationWords.XONG, ConversationWords.DONE -> reminderCommandService.completeTask(ctx, arg, reply, msg);
            case ConversationWords.LIENKET, ConversationWords.LINK -> link(ctx, arg, reply);
            case ConversationWords.DANGNHAP, ConversationWords.LOGIN, ConversationWords.WEB, ConversationWords.APP,
                    ConversationWords.DASHBOARD -> reply.send(OutgoingMessage.login(webAuth.createLoginLink(user.getId())));
            default -> noteCommand(ctx, cmd, arg, reply, out);
        }
    }

    /** Lưu, xem, tìm, hỏi ghi chú. */
    private void noteCommand(UserContext ctx, String cmd, String arg, ChatReply reply, AssistantService.Out out) {
        AppUser user = ctx.user();
        switch (cmd) {
            case ConversationWords.GHI, ConversationWords.LUU, ConversationWords.NOTE -> reply.send(assistant.saveText(user, arg, out));
            case ConversationWords.GHICHU, ConversationWords.NOTES -> assistant.list(user, out, 0);
            case ConversationWords.XOAGHICHU -> reply.send(itemDeletionService.askNote(user, ctx.account().getId(), arg));
            case ConversationWords.TIM, ConversationWords.TIMKIEM, ConversationWords.SEARCH -> {
                if (arg.isBlank()) {
                    reply.send(ReplyBuilder.text(ChatCommandMessages.GO_TIM_TU_KHOA_VI));
                } else if (!assistant.search(user, arg, out)) {
                    reply.send(ReplyBuilder.text(ChatCommandMessages.KHONG_TIM_THAY_GHI_CHU.formatted(arg)));
                }
            }
            case ConversationWords.HOI, ConversationWords.ASK -> {
                if (arg.isBlank()) {
                    reply.send(ReplyBuilder.text(ChatCommandMessages.GO_HOI_CAU_VI_DU));
                } else if (!assistant.answer(user, arg, out)) {
                    reply.send(ReplyBuilder.text(ChatCommandMessages.MINH_KHONG_THAY_BAN_LUU));
                }
            }
            default -> reply.send(ReplyBuilder.text(ChatCommandMessages.MINH_KHONG_BIET_LENH_GO.formatted(cmd)));
        }
    }

    private void link(UserContext ctx, String arg, ChatReply reply) {
        if (arg.isBlank()) {
            String code = users.createLinkCode(ctx.user().getId());
            reply.send(ReplyBuilder.text(ChatCommandMessages.MA_LIEN_KET_CUA_BAN.formatted(code, code)));
            return;
        }
        LinkOutcome out = users.redeemLinkCode(arg, ctx);
        reply.send(ReplyBuilder.text(switch (out) {
            case LinkOutcome.Linked l -> ChatCommandMessages.DA_LIEN_KET_TAI_KHOAN;
            case LinkOutcome.AlreadyLinked a -> ChatCommandMessages.HAI_TAI_KHOAN_NAY_DA;
            case LinkOutcome.Invalid i -> ChatCommandMessages.MA_KHONG_DUNG_HOAC_DA;
        }));
    }
}
