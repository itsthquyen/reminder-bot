package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.service.SpokenQuestionService;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.constants.ConversationMessages;
import vn.botnhacviec.conversation.constants.ConversationPatterns;
import vn.botnhacviec.conversation.service.AssistantOutputService;
import vn.botnhacviec.conversation.service.EverydayPhraseService;
import vn.botnhacviec.conversation.service.UnderstandingService;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.messaging.dto.ChatReply;
import vn.botnhacviec.messaging.service.MessageSendingService;
import vn.botnhacviec.messaging.utils.ReplyBuilder;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.service.UserService;
import vn.botnhacviec.voicereply.service.VoiceReplyService;

@Service
public class SpokenQuestionServiceImpl implements SpokenQuestionService {

    private final ChannelRegistry channels;
    private final UserService users;
    private final MessageSendingService sender;
    private final EverydayPhraseService everyday;
    private final UnderstandingService understanding;
    private final AssistantOutputService outputs;
    private final VoiceReplyService voiceReplies;

    public SpokenQuestionServiceImpl(ChannelRegistry channels, UserService users, MessageSendingService sender,
            EverydayPhraseService everyday, UnderstandingService understanding, AssistantOutputService outputs,
            VoiceReplyService voiceReplies) {
        this.channels = channels;
        this.users = users;
        this.sender = sender;
        this.everyday = everyday;
        this.understanding = understanding;
        this.outputs = outputs;
        this.voiceReplies = voiceReplies;
    }

    @Override
    public boolean answerSpoken(IncomingMessage msg,String raw) {
        if (!EverydayText.readOnly(raw)) return false;
        String text = ConversationPatterns.ANSWER_SPOKEN_PATTERN.matcher(raw.strip()).replaceFirst("");
        ChannelAdapter adapter = channels.get(msg.channel()).orElseThrow();
        UserContext ctx = users.resolve(msg);
        ChatReply reply = new ChatReply(sender,adapter,msg.externalChatId(),ctx.account().getId());
        reply.send(ReplyBuilder.text(ConversationMessages.ANSWER_SPOKEN_TEXT.formatted(text)));
        var typed = IncomingMessage.text(msg.channel(),msg.externalUserId(),msg.externalChatId(),true,msg.displayName(),text + "?")
                .withSourceId(msg.messageId());
        var step = everyday.early(ctx,text + "?");
        if (step.reply() != null) reply.send(step.reply());
        else understanding.answer(ctx,typed,reply,outputs.open(reply),step.text() == null ? text + "?" : step.text());
        voiceReplies.afterReply(ctx, adapter, msg.externalChatId(), reply.said(), true);
        return true;
    }
}
