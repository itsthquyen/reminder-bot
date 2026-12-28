package vn.botnhacviec.conversation.dto;

import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.conversation.service.ChatCommandService;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.ContextTalkService;
import vn.botnhacviec.conversation.service.ConversationFeedbackService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.EverydayPhraseService;
import vn.botnhacviec.conversation.service.ItemEditService;
import vn.botnhacviec.conversation.service.LearnedPhraseService;
import vn.botnhacviec.conversation.service.MessageSendingService;
import vn.botnhacviec.conversation.service.PhotoRecallService;
import vn.botnhacviec.conversation.service.PhraseTeachingService;
import vn.botnhacviec.conversation.service.PlainQuestionTranslator;
import vn.botnhacviec.conversation.service.ReminderCommandService;
import vn.botnhacviec.conversation.service.ReminderDraftService;
import vn.botnhacviec.conversation.service.SharedPhraseService;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.conversation.service.TalkResetService;
import vn.botnhacviec.conversation.utils.ReplyBuilder;
import vn.botnhacviec.daily.service.DailyInfoService;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.FinanceFocusService;
import vn.botnhacviec.expense.service.TransactionInterpreterService;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureRouterService;
import vn.botnhacviec.language.utils.VietnameseTimeParser;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.personalitem.service.PersonalItemConversationService;
import vn.botnhacviec.planner.domain.Turn;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;

/** Một câu đang được đọc. {@code depth} lớn hơn 0 khi câu đã được viết lại, để không viết lại mãi. */
public record ReadingTurn(UserContext ctx, IncomingMessage msg, ChatReply reply, AssistantService.Out out, int depth) {

    public AppUser user() {
        return ctx.user();
    }

    public long uid() {
        return ctx.user().getId();
    }

    public long account() {
        return ctx.account().getId();
    }

    public void say(String text) {
        reply.send(ReplyBuilder.text(text));
    }
}
