package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.dto.ButtonPress;
import vn.botnhacviec.conversation.service.IncomingMediaService;
import vn.botnhacviec.conversation.service.ButtonRouterService;
import vn.botnhacviec.conversation.service.PrivateMessageService;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.conversation.constants.ConversationMessages;
import vn.botnhacviec.conversation.constants.ConversationPatterns;
import vn.botnhacviec.conversation.service.AssistantOutputService;
import vn.botnhacviec.conversation.service.PhraseTeachingService;
import vn.botnhacviec.conversation.service.PlannerReplyService;
import vn.botnhacviec.conversation.service.UnderstandingService;
import vn.botnhacviec.conversation.utils.ClauseSplitter;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.messaging.dto.ChatReply;
import vn.botnhacviec.messaging.service.MessageSendingService;
import vn.botnhacviec.messaging.utils.ReplyBuilder;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.voicereply.service.VoiceReplyService;
import java.util.Optional;

@Service
public class PrivateMessageServiceImpl implements PrivateMessageService {

    private final PlannerReplyService planner;
    private final MessageSendingService sender;
    private final ButtonRouterService buttons;
    private final PhraseTeachingService coach;
    private final UnderstandingService understanding;
    private final AssistantOutputService outputs;
    private final VoiceReplyService voiceReplies;
    private final IncomingMediaService media;
    private final VietnameseTimeParser parser;
    private final TimeProvider time;

    public PrivateMessageServiceImpl(PlannerReplyService planner, MessageSendingService sender, ButtonRouterService buttons,
            PhraseTeachingService coach, UnderstandingService understanding, AssistantOutputService outputs,
            VoiceReplyService voiceReplies, IncomingMediaService media, VietnameseTimeParser parser, TimeProvider time) {
        this.planner = planner;
        this.sender = sender;
        this.buttons = buttons;
        this.coach = coach;
        this.understanding = understanding;
        this.outputs = outputs;
        this.voiceReplies = voiceReplies;
        this.media = media;
        this.parser = parser;
        this.time = time;
    }

    @Override
    public void file(UserContext ctx, IncomingMessage msg, ChannelAdapter adapter) {
        media.receive(ctx, msg, adapter);
    }

    /** Câu gõ chữ: trả lời theo số, bài đang dạy, rồi tới từng việc trong câu. */
    @Override
    public Optional<IncomingMessage> typed(UserContext ctx, IncomingMessage msg, ChannelAdapter adapter, String text) {
        if (planner.said(ctx, msg, adapter)) return Optional.empty();
        var reply = new ChatReply(sender, adapter, msg.externalChatId(), ctx.account().getId());
        // Nền tảng không có nút (Zalo): trả lời "1", "2"… = bấm nút tương ứng
        if (!adapter.supportsButtons()) {
            var choice = sender.resolveChoice(ctx.account().getId(), text);
            if (choice.isPresent()) return buttons.press(asButton(ctx, msg, adapter, choice.get()));
            if (ConversationPatterns.ROUTE_PATTERN.matcher(text).matches()) {
                reply.send(ReplyBuilder.text(ConversationMessages.KHONG_CO_LUA_CHON_HOP));
                return Optional.empty();
            }
        }
        var lesson = coach.answer(ctx.user().getId(), ctx.account().getId(), text);
        if (lesson.isPresent()) reply.send(ReplyBuilder.text(lesson.get()));
        else eachClause(ctx, msg, adapter, reply, text);
        return Optional.empty();
    }

    private static ButtonPress asButton(UserContext ctx, IncomingMessage msg, ChannelAdapter adapter, String data) {
        return new ButtonPress(ctx, IncomingMessage.callback(msg.channel(), msg.externalUserId(), msg.externalChatId(),
                msg.displayName(), null, data, null, null), adapter, data);
    }

    /** "ăn sáng 35k, nhắc mình 5h đón con": làm lần lượt từng việc. */
    private void eachClause(UserContext ctx, IncomingMessage msg, ChannelAdapter adapter, ChatReply reply, String text) {
        var out = outputs.open(reply);
        var parts = ClauseSplitter.split(text, time.nowIn(ctx.user().zone()), parser);
        if (parts.size() == 1) understanding.understand(ctx, msg, reply, out, text);
        else for (int i = 0; i < parts.size(); i++) {
            if (i == 0 && ctx.isNew()) reply.send(ReplyBuilder.welcome(msg.displayName()));
            understanding.understand(ctx, msg.withSourceId(msg.messageId() + "#" + i), reply, out, parts.get(i));
        }
        voiceReplies.afterReply(ctx, adapter, msg.externalChatId(), reply.said(), false);
    }
}
