package vn.botnhacviec.conversation.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import vn.botnhacviec.account.constants.AccountLimits;
import vn.botnhacviec.account.service.AccountGuardService;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.constants.ItemActionsPatterns;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.ConversationMessages;
import vn.botnhacviec.conversation.constants.ConversationPatterns;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.ItemEditTextPatterns;
import vn.botnhacviec.conversation.dto.ChatReply;
import vn.botnhacviec.conversation.service.AssistantOutputService;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.conversation.service.EverydayPhraseService;
import vn.botnhacviec.conversation.service.GroupConversationService;
import vn.botnhacviec.conversation.service.GroupFeatureReplyService;
import vn.botnhacviec.conversation.service.IncomingFileService;
import vn.botnhacviec.conversation.service.ItemDeletionService;
import vn.botnhacviec.conversation.service.ItemEditService;
import vn.botnhacviec.conversation.service.MediaDraftService;
import vn.botnhacviec.conversation.service.MessageSendingService;
import vn.botnhacviec.conversation.service.PhraseTeachingService;
import vn.botnhacviec.conversation.service.PlannerReplyService;
import vn.botnhacviec.conversation.service.ReminderButtonService;
import vn.botnhacviec.conversation.service.ReminderCommandService;
import vn.botnhacviec.conversation.service.ReminderDraftService;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.conversation.service.TalkResetService;
import vn.botnhacviec.conversation.service.TeachingButtonService;
import vn.botnhacviec.conversation.service.UnderstandingService;
import vn.botnhacviec.conversation.utils.ClauseSplitter;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.conversation.utils.ReplyBuilder;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.feature.service.FeatureRouterService;
import vn.botnhacviec.feature.service.GroupFeatureRouter;
import vn.botnhacviec.language.utils.RegionalTime;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.VietnameseTimeParser;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.personalitem.service.PersonalItemConversationService;
import vn.botnhacviec.planner.service.PlannerTalkService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.service.UserService;
import vn.botnhacviec.voicereply.service.VoiceReplyService;

import java.util.Locale;
import java.util.Optional;

@Service
public class ConversationServiceImpl implements ConversationService {
    @Autowired
    @Lazy
    private PlannerReplyService planner;
    private final UnderstandingService understanding;
    private final ChannelRegistry channels;
    private final AssistantService assistant;
    private final ItemEditService edits;
    private final ShownItemMemoryService shownItemMemoryService;
    private final ItemDeletionService itemDeletionService;
    private final ReminderDraftService plans;
    private final PhraseTeachingService coach;
    private final PersonalItemConversationService organizer;
    private final AccountGuardService guard;
    private final ExpenseConversationService spending;
    private final EverydayPhraseService everyday;
    private final MediaDraftService mediaDrafts;
    private final IncomingFileService incomingFiles;
    private final TeachingButtonService teachingButtons;
    private final VoiceReplyService voiceReplies;
    private final TalkResetService talkReset;
    private final GroupFeatureReplyService groupFeatures;
    private final AssistantOutputService outputs;
    private final ConversationMemoryService conversationMemoryService;
    private final ChoicePromptService choicePromptService;
    private final FeatureRouterService features;
    private final UserService users;
    private final GroupConversationService group;
    private final ReminderButtonService callbacks;
    private final MessageSendingService sender;
    private final VietnameseTimeParser parser;
    private final TimeProvider time;
    private final ReminderCommandService reminderCommandService;

    public ConversationServiceImpl(ChannelRegistry channels, UserService users, GroupConversationService group, ReminderButtonService callbacks,
            MessageSendingService sender, VietnameseTimeParser parser, TimeProvider time, AssistantService assistant,
            ItemEditService edits, ShownItemMemoryService shownItemMemoryService, ItemDeletionService itemDeletionService, PhraseTeachingService coach,
            PersonalItemConversationService organizer, ExpenseConversationService spending, ReminderDraftService plans, AccountGuardService guard,
            EverydayPhraseService everyday, MediaDraftService mediaDrafts, IncomingFileService incomingFiles, TeachingButtonService teachingButtons,
            VoiceReplyService voiceReplies, TalkResetService talkReset, GroupFeatureReplyService groupFeatures, AssistantOutputService outputs,
            ConversationMemoryService conversationMemoryService, ChoicePromptService choicePromptService, ReminderCommandService reminderCommandService, FeatureRouterService features,
            UnderstandingService understanding) {
        this.understanding = understanding;
        this.features = features;
        this.reminderCommandService = reminderCommandService;
        this.everyday = everyday;
        this.mediaDrafts = mediaDrafts;
        this.incomingFiles = incomingFiles;
        this.teachingButtons = teachingButtons;
        this.voiceReplies = voiceReplies;
        this.talkReset = talkReset;
        this.groupFeatures = groupFeatures;
        this.outputs = outputs;
        this.conversationMemoryService = conversationMemoryService;
        this.choicePromptService = choicePromptService;
        this.channels = channels;
        this.assistant = assistant;
        this.edits = edits;
        this.shownItemMemoryService = shownItemMemoryService;
        this.itemDeletionService = itemDeletionService;
        this.plans = plans;
        this.coach = coach;
        this.organizer=organizer;
        this.guard = guard;
        this.spending = spending;
        this.users = users;
        this.group = group;
        this.callbacks = callbacks;
        this.sender = sender;
        this.parser = parser;
        this.time = time;
    }

    @Override
    public void handle(IncomingMessage msg) {
        String menu = msg.privateChat() && msg.text() != null && !msg.hasPhoto() && !msg.isCallback()
                ? ReplyBuilder.menuCommand(msg.text().strip()) : null;
        route(menu == null ? msg : IncomingMessage.text(msg.channel(), msg.externalUserId(), msg.externalChatId(),
                true, msg.displayName(), menu).withUsername(msg.username()).withSourceId(msg.messageId()));
    }

    private void route(IncomingMessage msg) {
        ChannelAdapter adapter = channels.get(msg.channel())
                .orElseThrow(() -> new IllegalStateException(ConversationMessages.CHUA_CAU_HINH_KENH.formatted(msg.channel())));

        if (blocked(msg, adapter)) return;
        if (msg.isCallback()) {
            UserContext ctx = users.resolve(msg);
            if(msg.privateChat()) {
                organizer.clear(ctx.account().getId());
                plans.clear(ctx.account().getId());
            }
            handleButton(ctx, msg, adapter);
            return;
        }
        if (!msg.privateChat()) {
            group.handle(msg, adapter);
            return;
        }
        UserContext ctx = users.resolve(msg);
        ChatReply reply = new ChatReply(sender, adapter, msg.externalChatId(), ctx.account().getId());
        if (msg.event() == IncomingMessage.Event.FOLLOW) {
            reply.send(ReplyBuilder.welcome(msg.displayName()));
            return;
        }
        AssistantService.Out out = outputs.open(reply);
        if (msg.hasPhoto()) {
            file(ctx, msg, reply, out, adapter);
            return;
        }
        // Có máy gõ dấu tách rời khỏi chữ (NFD): ghép lại trước, nếu không các mẫu có dấu đều trượt
        String text = msg.text() == null ? "" : RegionalTime.standard(TextNormalizer.nfc(msg.text())).strip();
        if (text.isEmpty()) {
            shownItemMemoryService.clear(ctx.account().getId());
            reply.send(ReplyBuilder.text(ConversationMessages.BAN_GUI_TIN_NHAN_CHU));
            return;
        }
        if (text.length() > ConversationLimits.MAX_INPUT) {
            shownItemMemoryService.clear(ctx.account().getId());
            reply.send(ReplyBuilder.text(ConversationMessages.TIN_NHAN_DAI_QUA_KY));
            return;
        }
        typed(ctx, msg, reply, out, adapter, text);
    }

    /** Chặn khi nhắn quá nhanh, tài khoản bị khóa hoặc chat đang khóa bằng mã PIN. */
    private boolean blocked(IncomingMessage msg, ChannelAdapter adapter) {
        int gate = guard.inbound(msg);
        String command = msg.text() == null || msg.hasPhoto() || msg.isCallback() ? "" : msg.text().strip().toLowerCase(Locale.ROOT);
        if (gate != 0 && !(gate == AccountLimits.GATE_CHAT_LOCKED && ConversationPatterns.WHILE_LOCKED.contains(command))) {
            String reason = switch(gate) {
                case AccountLimits.GATE_BLOCKED -> ConversationMessages.TAI_KHOAN_DANG_BI_KHOA;
                case AccountLimits.GATE_CHAT_LOCKED -> ConversationMessages.CHAT_DA_KHOA_VAO_CAI.formatted(msg.channel().name());
                default -> ConversationMessages.BAN_GUI_QUA_NHANH_VUI;
            };
            if (gate != AccountLimits.GATE_TOO_FAST && msg.privateChat()) {
                if (msg.isCallback()) adapter.acknowledge(msg,reason,null);
                else adapter.send(msg.externalChatId(), ReplyBuilder.text(reason));
            }
            return true;
        }
        return false;
    }

    /** Ảnh, tệp hoặc giọng nói. */
    private void file(UserContext ctx, IncomingMessage msg, ChatReply reply, AssistantService.Out out, ChannelAdapter adapter) {
        talkReset.interrupted(ctx.account().getId());
        var received = incomingFiles.receive(ctx, msg, reply, adapter, out);
        if (received.feature() != null) understanding.answerFeature(ctx, msg, reply, out, received.feature());
        if (received.spoken() != null && !answerSpoken(msg, received.spoken())) reply.send(recognized(ctx.user(), ctx.account().getId(), true, received.spoken(), ""));
        voiceReplies.afterReply(ctx, adapter, msg.externalChatId(), reply.said(), received.spoken() != null);
    }

    /** Câu gõ chữ: trả lời theo số, bài đang dạy, rồi tới từng việc trong câu. */
    private void typed(UserContext ctx, IncomingMessage msg, ChatReply reply, AssistantService.Out out, ChannelAdapter adapter, String text) {
        if (planner.said(ctx, msg, adapter)) return;
        // Nền tảng không có nút (Zalo): trả lời "1", "2"… = bấm nút tương ứng
        Optional<String> choice = adapter.supportsButtons() ? Optional.empty()
                : sender.resolveChoice(ctx.account().getId(), text);
        if(!adapter.supportsButtons() && ConversationPatterns.ROUTE_PATTERN.matcher(text).matches() && choice.isEmpty()) {
            reply.send(ReplyBuilder.text(ConversationMessages.KHONG_CO_LUA_CHON_HOP));
            return;
        }
        if (choice.isPresent()) {
            handleButton(ctx, IncomingMessage.callback(msg.channel(), msg.externalUserId(), msg.externalChatId(),
                    msg.displayName(), null, choice.get(), null, null), adapter);
            return;
        }

        var lesson = coach.answer(ctx.user().getId(), ctx.account().getId(), text);
        if (lesson.isPresent()) {
            reply.send(ReplyBuilder.text(lesson.get()));
            return;
        }
        // "ăn sáng 35k, nhắc mình 5h đón con": làm lần lượt từng việc
        var parts = ClauseSplitter.split(text, time.nowIn(ctx.user().zone()), parser);
        for (int i = 0; i < parts.size(); i++) {
            if (i == 0 && parts.size() > 1 && ctx.isNew()) reply.send(ReplyBuilder.welcome(msg.displayName()));
            understanding.understand(ctx, parts.size() == 1 ? msg : msg.withSourceId(msg.messageId() + "#" + i), reply, out, parts.size() == 1 ? text : parts.get(i));
        }
        voiceReplies.afterReply(ctx, adapter, msg.externalChatId(), reply.said(), false);
    }

    private void pressFeature(UserContext ctx, IncomingMessage msg, ChannelAdapter adapter, String data) {
        var result = features.press(ctx, data);
        if (result.isEmpty()) {
            adapter.acknowledge(msg, ConversationMessages.LUA_CHON_NAY_DA_HET, null);
            return;
        }
        if (result.get().image() != null) {
            adapter.acknowledgeTap(msg);
            new ChatReply(sender, adapter, msg.externalChatId(), ctx.account().getId()).sendImage(result.get().image(), result.get().reply());
        } else if (result.get().reply() != null) adapter.refresh(msg, result.get().reply());
        else adapter.acknowledgeTap(msg);
        if (result.get().command() == null) return;
        Long account = ctx.account().getId();
        var typed = IncomingMessage.text(msg.channel(), msg.externalUserId(), msg.externalChatId(), true, msg.displayName(), result.get().command())
                .withSourceId(msg.callbackId() == null ? data : msg.callbackId());
        var again = new ChatReply(sender, adapter, msg.externalChatId(), account);
        understanding.understand(ctx, typed, again, outputs.open(again), result.get().command());
    }

    /** Nút “1 = …” do bot đưa ra: chạy như người dùng tự gõ câu đó. */
    private void pressChoice(UserContext ctx, IncomingMessage msg, ChannelAdapter adapter, String data) {
        Long account = ctx.account().getId();
        String chosen = msg.privateChat() ? choicePromptService.option(account, data) : null;
        if (chosen == null) {
            adapter.acknowledge(msg, ConversationMessages.LUA_CHON_NAY_DA_HET, null);
            return;
        }
        adapter.acknowledgeTap(msg);
        var typed = IncomingMessage.text(msg.channel(), msg.externalUserId(), msg.externalChatId(), true, msg.displayName(), chosen)
                .withSourceId(msg.callbackId() == null ? data : msg.callbackId());
        var again = new ChatReply(sender, adapter, msg.externalChatId(), account);
        understanding.understand(ctx, typed, again, outputs.open(again), chosen);
    }

    /** Nút sửa, xóa dưới một mục và nút xem thêm. */
    private boolean pressItem(UserContext ctx, IncomingMessage msg, ChannelAdapter adapter, String data) {
        Long account = ctx.account().getId();
        var item = ItemActionsPatterns.ACTION.matcher(data);
        var more = ItemActionsPatterns.MORE.matcher(data);
        if (!item.matches() && !more.matches()) return false;
        adapter.acknowledgeTap(msg);
        var out = outputs.open(new ChatReply(sender, adapter, msg.externalChatId(), account));
        if (item.matches()) {
            out.send(edits.selectItem(ctx.user(), account, item.group(1).equals(ConversationWords.REMINDER),
                    Long.parseLong(item.group(3)), item.group(2).equals(ConversationWords.DELETE)));
        } else {
            shownItemMemoryService.clear(account);
            int offset = Integer.parseInt(more.group(2));
            if (more.group(1).equals(ConversationWords.NOTE)) assistant.list(ctx.user(), out, offset);
            else reminderCommandService.listReminders(ctx.user(), out, offset);
        }
        return true;
    }

    private void handleButton(UserContext ctx, IncomingMessage msg, ChannelAdapter adapter) {
        Long account = ctx.account().getId();
        String data = msg.callbackData() == null ? "" : msg.callbackData();
        if (data.startsWith("spend:") || data.startsWith("batch:")) {
            String result = msg.privateChat() ? spending.confirm(ctx.user().getId(), account, data)
                    : ConversationMessages.CHI_XAC_NHAN_TRONG_CHAT;
            if (msg.privateChat()) conversationMemoryService.touchedBatch(ctx.user().getId(), account, result);
            adapter.acknowledge(msg, result, result);
            return;
        }
        if (data.startsWith(PlannerTalkService.BUTTON_PREFIX)) {
            planner.press(ctx, msg, adapter);
            return;
        }
        if (data.startsWith("opt:")) {
            pressChoice(ctx, msg, adapter, data);
            return;
        }
        if (data.startsWith(GroupFeatureRouter.BUTTON_PREFIX) && !msg.privateChat()) {
            groupFeatures.press(msg, adapter);
            return;
        }
        if (data.startsWith(FeatureRouterService.BUTTON_PREFIX) && msg.privateChat()) {
            pressFeature(ctx, msg, adapter, data);
            return;
        }
        spending.clear(account);
        var taught = teachingButtons.press(ctx, msg.privateChat(), data);
        if (taught.isPresent()) {
            adapter.acknowledge(msg, taught.get(), taught.get());
            return;
        }
        coach.clear(account);
        if (msg.privateChat() && ReplyBuilder.tapped(data) != null) {
            adapter.acknowledgeTap(msg);
            // Chạy như người dùng tự gõ câu lệnh.
            handle(IncomingMessage.text(msg.channel(), msg.externalUserId(), msg.externalChatId(), true,
                    msg.displayName(), ReplyBuilder.tapped(data)));
            return;
        }
        if (msg.privateChat() && pressItem(ctx, msg, adapter, data)) return;
        if (msg.callbackData() != null && msg.callbackData().startsWith(ItemEditTextPatterns.DELETE_BUTTON)) {
            String result = msg.privateChat() ? itemDeletionService.pressDelete(ctx.user(), account, msg.callbackData())
                    : ConversationMessages.CHI_XAC_NHAN_XOA_TRONG;
            adapter.acknowledge(msg, result, result);
            return;
        }
        shownItemMemoryService.clear(account);
        callbacks.handle(msg, adapter, ctx.user());
    }

    @Override
    public boolean answerSpoken(IncomingMessage msg,String raw) {
        if (!EverydayText.readOnly(raw)) return false;
        String text = ConversationPatterns.ANSWER_SPOKEN_PATTERN.matcher(raw.strip()).replaceFirst("");
        ChannelAdapter adapter = channels.get(msg.channel()).orElseThrow();
        UserContext ctx = users.resolve(msg);
        ChatReply reply = new ChatReply(sender,adapter,msg.externalChatId(),ctx.account().getId());
        reply.send(ReplyBuilder.text(ConversationMessages.ANSWER_SPOKEN_TEXT.formatted(text)));
        var typed = IncomingMessage.text(msg.channel(),msg.externalUserId(),msg.externalChatId(),true,msg.displayName(),text + "?").withSourceId(msg.messageId());
        var step = everyday.early(ctx,text + "?");
        if (step.reply() != null) reply.send(step.reply());
        else understanding.answer(ctx,typed,reply,outputs.open(reply),step.text() == null ? text + "?" : step.text());
        voiceReplies.afterReply(ctx, adapter, msg.externalChatId(), reply.said(), true);
        return true;
    }

    @Override
    public OutgoingMessage recognized(AppUser user,long account,boolean voice,String raw,String direction) {
        return mediaDrafts.recognized(user, account, voice, raw, direction);
    }
}
