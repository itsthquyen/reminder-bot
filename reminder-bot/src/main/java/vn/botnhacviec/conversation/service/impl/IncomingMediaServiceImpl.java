package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.service.AssistantOutputService;
import vn.botnhacviec.conversation.service.IncomingFileService;
import vn.botnhacviec.conversation.service.IncomingMediaService;
import vn.botnhacviec.conversation.service.MediaDraftService;
import vn.botnhacviec.conversation.service.SpokenQuestionService;
import vn.botnhacviec.conversation.service.TalkResetService;
import vn.botnhacviec.conversation.service.UnderstandingService;
import vn.botnhacviec.messaging.dto.ChatReply;
import vn.botnhacviec.messaging.service.MessageSendingService;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.voicereply.service.VoiceReplyService;

@Service
public class IncomingMediaServiceImpl implements IncomingMediaService {

    private final TalkResetService talkReset;
    private final IncomingFileService files;
    private final UnderstandingService understanding;
    private final SpokenQuestionService spokenQuestions;
    private final MediaDraftService drafts;
    private final VoiceReplyService voiceReplies;
    private final AssistantOutputService outputs;
    private final MessageSendingService sender;

    public IncomingMediaServiceImpl(TalkResetService talkReset, IncomingFileService files,
            UnderstandingService understanding, SpokenQuestionService spokenQuestions, MediaDraftService drafts,
            VoiceReplyService voiceReplies, AssistantOutputService outputs, MessageSendingService sender) {
        this.talkReset = talkReset;
        this.files = files;
        this.understanding = understanding;
        this.spokenQuestions = spokenQuestions;
        this.drafts = drafts;
        this.voiceReplies = voiceReplies;
        this.outputs = outputs;
        this.sender = sender;
    }

    @Override
    public void receive(UserContext ctx, IncomingMessage msg, ChannelAdapter adapter) {
        long account = ctx.account().getId();
        var reply = new ChatReply(sender, adapter, msg.externalChatId(), account);
        var out = outputs.open(reply);
        talkReset.interrupted(account);
        var received = files.receive(ctx, msg, reply, adapter, out);
        if (received.feature() != null) understanding.answerFeature(ctx, msg, reply, out, received.feature());
        if (received.spoken() != null && !spokenQuestions.answerSpoken(msg, received.spoken()))
            reply.send(drafts.recognized(ctx.user(), account, true, received.spoken(), ""));
        voiceReplies.afterReply(ctx, adapter, msg.externalChatId(), reply.said(), received.spoken() != null);
    }
}
