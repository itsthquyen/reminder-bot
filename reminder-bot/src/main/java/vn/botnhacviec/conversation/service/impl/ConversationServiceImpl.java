package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.ConversationMessages;
import vn.botnhacviec.conversation.constants.ConversationPatterns;
import vn.botnhacviec.conversation.dto.ButtonPress;
import vn.botnhacviec.conversation.service.ButtonRouterService;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.conversation.service.EditedMessageService;
import vn.botnhacviec.conversation.service.GroupConversationService;
import vn.botnhacviec.conversation.service.OpenDraftService;
import vn.botnhacviec.conversation.service.PrivateMessageService;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.guard.constants.GuardLimits;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.language.utils.RegionalTime;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.messaging.dto.ChatReply;
import vn.botnhacviec.messaging.service.MessageSendingService;
import vn.botnhacviec.messaging.utils.ReplyBuilder;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.service.UserService;
import java.util.Locale;

@Service
public class ConversationServiceImpl implements ConversationService {

    private final ChannelRegistry channels;
    private final AccountGuardService guard;
    private final UserService users;
    private final GroupConversationService group;
    private final PrivateMessageService privateMessages;
    private final ButtonRouterService buttons;
    private final OpenDraftService drafts;
    private final EditedMessageService edits;
    private final ShownItemMemoryService shownItems;
    private final MessageSendingService sender;

    public ConversationServiceImpl(ChannelRegistry channels, AccountGuardService guard, UserService users, GroupConversationService group,
            PrivateMessageService privateMessages, ButtonRouterService buttons, OpenDraftService drafts,
            EditedMessageService edits, ShownItemMemoryService shownItems, MessageSendingService sender) {
        this.channels = channels;
        this.guard = guard;
        this.users = users;
        this.group = group;
        this.privateMessages = privateMessages;
        this.buttons = buttons;
        this.drafts = drafts;
        this.edits = edits;
        this.shownItems = shownItems;
        this.sender = sender;
    }

    @Override
    public void handle(IncomingMessage msg) {
        String menu = msg.privateChat() && msg.event() != IncomingMessage.Event.EDITED && msg.text() != null && !msg.hasPhoto() && !msg.isCallback()
                ? ReplyBuilder.menuCommand(msg.text().strip()) : null;
        route(menu == null ? msg : IncomingMessage.text(msg.channel(), msg.externalUserId(), msg.externalChatId(),
                true, msg.displayName(), menu).withUsername(msg.username()).withSourceId(msg.messageId()));
    }

    /** Chặn → bấm nút → tin nhóm → chat riêng. */
    private void route(IncomingMessage msg) {
        ChannelAdapter adapter = channels.get(msg.channel())
                .orElseThrow(() -> new IllegalStateException(ConversationMessages.CHUA_CAU_HINH_KENH.formatted(msg.channel())));
        if (blocked(msg, adapter)) return;
        if (msg.isCallback()) button(msg, adapter);
        else if (msg.event() == IncomingMessage.Event.EDITED) edits.edited(users.resolve(msg), msg, adapter);
        else if (!msg.privateChat()) group.handle(msg, adapter);
        else privateChat(msg, adapter);
    }

    private void button(IncomingMessage msg, ChannelAdapter adapter) {
        UserContext ctx = users.resolve(msg);
        if (msg.privateChat()) drafts.clear(ctx.account().getId());
        buttons.press(new ButtonPress(ctx, msg, adapter, msg.callbackData() == null ? "" : msg.callbackData())).ifPresent(this::handle);
    }

    private void privateChat(IncomingMessage msg, ChannelAdapter adapter) {
        UserContext ctx = users.resolve(msg);
        ChatReply reply = new ChatReply(sender, adapter, msg.externalChatId(), ctx.account().getId());
        if (msg.event() == IncomingMessage.Event.FOLLOW) {
            reply.send(ReplyBuilder.welcome(msg.displayName()));
            return;
        }
        if (msg.hasPhoto()) {
            privateMessages.file(ctx, msg, adapter);
            return;
        }
        // Có máy gõ dấu tách rời khỏi chữ (NFD): ghép lại trước, nếu không các mẫu có dấu đều trượt
        String text = msg.text() == null ? "" : RegionalTime.standard(TextNormalizer.nfc(msg.text())).strip();
        if (text.isEmpty() || text.length() > ConversationLimits.MAX_INPUT) {
            shownItems.clear(ctx.account().getId());
            reply.send(ReplyBuilder.text(text.isEmpty() ? ConversationMessages.BAN_GUI_TIN_NHAN_CHU : ConversationMessages.TIN_NHAN_DAI_QUA_KY));
            return;
        }
        privateMessages.typed(ctx, msg, adapter, text).ifPresent(this::handle);
    }

    /** Chặn khi nhắn quá nhanh, tài khoản bị khóa hoặc chat đang khóa bằng mã PIN. */
    private boolean blocked(IncomingMessage msg, ChannelAdapter adapter) {
        int gate = guard.inbound(msg);
        String command = msg.text() == null || msg.hasPhoto() || msg.isCallback() ? "" : msg.text().strip().toLowerCase(Locale.ROOT);
        if (gate != 0 && !(gate == GuardLimits.GATE_CHAT_LOCKED && ConversationPatterns.WHILE_LOCKED.contains(command))) {
            String reason = switch(gate) {
                case GuardLimits.GATE_BLOCKED -> ConversationMessages.TAI_KHOAN_DANG_BI_KHOA;
                case GuardLimits.GATE_CHAT_LOCKED -> ConversationMessages.CHAT_DA_KHOA_VAO_CAI.formatted(msg.channel().name());
                default -> ConversationMessages.BAN_GUI_QUA_NHANH_VUI;
            };
            if (gate != GuardLimits.GATE_TOO_FAST && msg.privateChat()) {
                if (msg.isCallback()) adapter.acknowledge(msg,reason,null);
                else adapter.send(msg.externalChatId(), ReplyBuilder.text(reason));
            }
            return true;
        }
        return false;
    }
}
