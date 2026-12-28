package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.ConversationMessages;
import vn.botnhacviec.conversation.constants.ConversationPatterns;
import vn.botnhacviec.conversation.constants.FeedbackReason;
import vn.botnhacviec.conversation.dto.ChatReply;
import vn.botnhacviec.conversation.dto.ReadingTurn;
import vn.botnhacviec.conversation.service.ChatCommandService;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.ContextTalkService;
import vn.botnhacviec.conversation.service.ConversationFeedbackService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.EverydayPhraseService;
import vn.botnhacviec.conversation.service.FirstStepService;
import vn.botnhacviec.conversation.service.ItemEditService;
import vn.botnhacviec.conversation.service.LearnedPhraseService;
import vn.botnhacviec.conversation.service.PhotoRecallService;
import vn.botnhacviec.conversation.service.PhraseTeachingService;
import vn.botnhacviec.conversation.service.PlainQuestionTranslator;
import vn.botnhacviec.conversation.service.ReminderCommandService;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.conversation.service.UnderstandingService;
import vn.botnhacviec.conversation.utils.ChatInputParser;
import vn.botnhacviec.conversation.utils.ChatIntent;
import vn.botnhacviec.conversation.utils.ReplyBuilder;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.FinanceFocusService;
import vn.botnhacviec.expense.service.TransactionInterpreterService;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureRouterService;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.NaturalVietnamese;
import vn.botnhacviec.language.utils.NoteLanguage;
import vn.botnhacviec.language.utils.VietnameseTimeParser;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.planner.domain.Turn;
import vn.botnhacviec.user.dto.UserContext;

import java.util.Optional;

@Service
public class UnderstandingServiceImpl implements UnderstandingService {

    private final ContextTalkService contextTalk;
    private final AssistantService assistant;
    private final ItemEditService edits;
    private final ShownItemMemoryService shownItemMemoryService;
    private final PhraseTeachingService coach;
    private final ConversationFeedbackService feedback;
    private final TransactionInterpreterService interpreter;
    private final ExpenseConversationService spending;
    private final FinanceFocusService financeFocusService;
    private final EverydayPhraseService everyday;
    private final PlainQuestionTranslator plainQuestions;
    private final PhotoRecallService photoRecall;
    private final LearnedPhraseService learned;
    private final FeatureContextService featureContexts;
    private final ConversationMemoryService conversationMemoryService;
    private final ChoicePromptService choicePromptService;
    private final FeatureRouterService features;
    private final VietnameseTimeParser parser;
    private final TimeProvider time;
    private final ChatCommandService chatCommandService;
    private final ReminderCommandService reminderCommandService;
    private final FirstStepService firstSteps;

    public UnderstandingServiceImpl(ContextTalkService contextTalk, AssistantService assistant, ItemEditService edits, ShownItemMemoryService shownItemMemoryService,
            PhraseTeachingService coach, ConversationFeedbackService feedback, TransactionInterpreterService interpreter, ExpenseConversationService spending,
            FinanceFocusService financeFocusService, EverydayPhraseService everyday, PlainQuestionTranslator plainQuestions, PhotoRecallService photoRecall,
            LearnedPhraseService learned, FeatureContextService featureContexts, ConversationMemoryService conversationMemoryService, ChoicePromptService choicePromptService,
            FeatureRouterService features, VietnameseTimeParser parser, TimeProvider time, ChatCommandService chatCommandService,
            ReminderCommandService reminderCommandService, FirstStepService firstSteps) {
        this.contextTalk = contextTalk;
        this.assistant = assistant;
        this.edits = edits;
        this.shownItemMemoryService = shownItemMemoryService;
        this.coach = coach;
        this.feedback = feedback;
        this.interpreter = interpreter;
        this.spending = spending;
        this.financeFocusService = financeFocusService;
        this.everyday = everyday;
        this.plainQuestions = plainQuestions;
        this.photoRecall = photoRecall;
        this.learned = learned;
        this.featureContexts = featureContexts;
        this.conversationMemoryService = conversationMemoryService;
        this.choicePromptService = choicePromptService;
        this.features = features;
        this.parser = parser;
        this.time = time;
        this.chatCommandService = chatCommandService;
        this.reminderCommandService = reminderCommandService;
        this.firstSteps = firstSteps;
    }

    @Override
    public void answerFeature(UserContext ctx, IncomingMessage msg, ChatReply reply, AssistantService.Out out, FeatureResult result) {
        if (result.image() != null) reply.sendImage(result.image(), result.reply());
        else if (result.reply() != null) reply.send(result.reply());
        if (result.command() == null) return;
        var talking = featureContexts.current(ctx.account().getId());
        var step = everyday.early(ctx, result.command(), false);
        if (step.reply() != null) reply.send(step.reply());
        else answer(new ReadingTurn(ctx, msg, reply, out, 0), step.text() == null ? result.command() : step.text());
        // Ghi hộ một khoản chi xong vẫn đang nói về việc cũ
        talking.ifPresent(t -> featureContexts.open(ctx.account().getId(), t.kind(), t.step(), t.value()));
    }

    @Override
    public void understand(UserContext ctx, IncomingMessage msg, ChatReply reply, AssistantService.Out out, String text) {
        attempt(ctx, msg, reply, out, text, 0);
    }

    private void attempt(UserContext ctx, IncomingMessage msg, ChatReply reply, AssistantService.Out out, String text, int depth) {
        boolean choosing = choicePromptService.waiting(ctx.account().getId(), text);
        if (!choosing && depth == 0 && msg.replyTo() == null) text = contextTalk.correction(ctx.account().getId(), text);
        var feature = choosing || msg.replyTo() != null ? Optional.<FeatureResult>empty() : features.route(ctx, text);
        if (feature.isPresent()) {
            answerFeature(ctx, msg, reply, out, feature.get());
            return;
        }
        var plain = plainQuestions.translate(ctx, text);
        if (plain.reply() != null) {
            reply.send(plain.reply());
            return;
        }
        String said = plain.text() == null ? text : plain.text();
        var step = everyday.early(ctx, said, msg.replyTo() != null);
        if (step.reply() != null) reply.send(step.reply());
        else if (choosing && step.text() != null && !step.text().equals(text)) attempt(ctx, msg, reply, out, step.text(), depth);
        else answer(new ReadingTurn(ctx, msg, reply, out, depth), step.text() == null ? said : step.text());
    }

    /** Câu không bộ nào hiểu: thử lớp đời thường lần cuối trước khi trả lời "chưa hiểu". */
    private boolean understoodLate(UserContext ctx, IncomingMessage msg, ChatReply reply, AssistantService.Out out, String text, int depth) {
        if (depth > 0) return false;
        String plain = contextTalk.plain(ctx.account().getId(), text);
        if (!plain.equals(text)) {
            attempt(ctx, msg, reply, out, plain, depth + 1);
            return true;
        }
        var step = everyday.late(ctx, text);
        if (step.reply() != null) reply.send(step.reply());
        else if (step.text() != null) answer(new ReadingTurn(ctx, msg, reply, out, depth + 1), step.text());
        else {
            if (learned.hasNoTime(ctx, text) && assistant.answer(ctx.user(), text, out)) return true;
            var guess = learned.lastTry(ctx, text).orElse(null);
            if (guess != null && guess.command() != null) attempt(ctx, msg, reply, out, guess.command(), depth + 1);
            else if (guess != null) answerFeature(ctx, msg, reply, out, guess);
            return guess != null;
        }
        return true;
    }

    @Override
    public void answer(UserContext ctx, IncomingMessage msg, ChatReply reply, AssistantService.Out out, String text) {
        answer(new ReadingTurn(ctx, msg, reply, out, 0), text);
    }

    /** Thứ tự ở đây là thứ tự ưu tiên: việc đang chờ xác nhận trước, câu chung chung sau cùng. */
    private void answer(ReadingTurn t, String text) {
        if (firstSteps.handled(t, text) || recallNote(t, text)) return;
        text = NaturalVietnamese.expand(text);
        if (editsShownItem(t, text)) return;
        shownItemMemoryService.clear(t.account());
        if (text.startsWith("/") || interpreter.requested(text)) {
            command(t, text);
            return;
        }
        if (t.ctx().isNew()) t.reply().send(ReplyBuilder.welcome(t.msg().displayName()));
        text = coach.expand(t.uid(), text).orElse(text);
        if (text.length() > ConversationLimits.MAX_INPUT) {
            t.say(ConversationMessages.CAU_SAU_KHI_AP_DUNG);
            return;
        }
        var linkedDebt = financeFocusService.debtForReminder(t.uid(), t.account(), text);
        if (reminds(t, text, linkedDebt)) return;
        var correction = t.depth() == 0 ? contextTalk.correctionToConfirm(t.account(), text) : Optional.<FeatureResult>empty();
        if (correction.isPresent()) {
            answerFeature(t.ctx(), t.msg(), t.reply(), t.out(), correction.get());
            return;
        }
        if (!money(t, text)) plainTalk(t, text, linkedDebt);
    }

    /** Hỏi lại điều đã ghi, hoặc nhắc tới một ghi chú vừa hiện. */
    private boolean recallNote(ReadingTurn t, String text) {
        var reference = shownItemMemoryService.noteReference(t.user(), t.account(), text);
        if (reference.isPresent()) {
            spending.clear(t.account());
            if (reference.get().isBlank() || !assistant.search(t.user(), reference.get(), t.out())) t.say(ConversationMessages.KHONG_TIM_THAY_MUC_NAY);
            return true;
        }
        if (!NoteLanguage.recall(text) && !NoteLanguage.fieldQuestion(text)) return false;
        var kind = ChatIntent.detect(text);
        if (kind == ChatIntent.NOTES || kind == ChatIntent.REMIND) return false;
        spending.clear(t.account());
        shownItemMemoryService.clear(t.account());
        if (!assistant.answer(t.user(), text, t.out())) t.say(ConversationMessages.MINH_KHONG_THAY_BAN_LUU);
        return true;
    }

    private boolean editsShownItem(ReadingTurn t, String text) {
        if (text.startsWith("/")) return false;
        Optional<OutgoingMessage> response = edits.handle(t.user(), t.account(), text);
        if (response.isEmpty()) return false;
        if (learned.betterThan(t.ctx(), response.get().text(), text) && understoodLate(t, text)) return true;
        spending.clear(t.account());
        t.reply().send(response.get());
        return true;
    }

    /** Lệnh gõ bằng dấu / và yêu cầu nhờ AI tách nhiều khoản. */
    private void command(ReadingTurn t, String text) {
        var expense = spending.handle(t.user(), t.account(), text, t.msg(), interpreter.prepare(text));
        if (expense.isEmpty()) {
            chatCommandService.handleCommand(t.ctx(), text, t.reply(), t.msg(), t.out());
            return;
        }
        conversationMemoryService.touchedMoney(t.account(), expense.get().text(), text, reminderCommandService.today(t.user()));
        if (t.reply().send(expense.get())) spending.delivered(t.account(), t.msg().messageId());
    }

    /** Câu bắt đầu bằng giờ có thể chứa trọn một câu tiền nong kèm tên và số tiền, nên phải xét trước phần thu chi. */
    private boolean reminds(ReadingTurn t, String text, Optional<Long> linkedDebt) {
        if (ChatInputParser.notePrefix(text).isPresent() || ChatIntent.detect(text) != ChatIntent.REMIND) return false;
        spending.clear(t.account());
        // “Tới 16h chủ nhật hãy nhắc”: không nêu việc thì là nói về lời nhắc đang bàn, đừng đặt lịch tên “tới hãy”
        if (linkedDebt.isEmpty() && learned.namesNoTask(t.ctx(), text)) {
            if (!understoodLate(t, text)) t.say(ConversationMessages.REMIND_WHAT);
            return true;
        }
        if (linkedDebt.isPresent() || !learned.doubtsReminder(text) || !understoodLate(t, text))
            reminderCommandService.createReminder(t.ctx(), text, t.reply(), linkedDebt.orElse(null));
        return true;
    }

    private boolean money(ReadingTurn t, String text) {
        var expense = spending.handle(t.user(), t.account(), text, t.msg(), null);
        if (expense.isEmpty()) return false;
        if (learned.betterThan(t.ctx(), expense.get().text(), text) && understoodLate(t, text)) return true;
        conversationMemoryService.touchedMoney(t.account(), expense.get().text(), text, reminderCommandService.today(t.user()));
        if (t.reply().send(choicePromptService.choices(t.uid(), t.account(), text, expense.get()))) spending.delivered(t.account(), t.msg().messageId());
        return true;
    }

    /** Không tính năng nào nhận: đoán ý chung của câu. */
    private void plainTalk(ReadingTurn t, String text, Optional<Long> linkedDebt) {
        Optional<String> note = ChatInputParser.notePrefix(text);
        if (note.isPresent()) {
            t.reply().send(assistant.saveText(t.user(), note.get(), t.out()));
            return;
        }
        if (ConversationPatterns.GUI_LAI_XEM_ANH.matcher(ChatLanguage.fold(text)).matches()) {
            photoRecall.latest(t.ctx(), t.out(), t.reply());
            return;
        }
        switch (ChatIntent.detect(text)) {
            case SAVE -> {
                if (!learned.doubtsNote(t.ctx(), text)) t.reply().send(assistant.saveText(t.user(), text, t.out()));
                else if (!understoodLate(t, text)) t.reply().send(choicePromptService.unsure(t.account(), text, false, ReplyBuilder.noTime()));
            }
            case NOTES -> assistant.list(t.user(), t.out(), 0);
            case SCHEDULE -> reminderCommandService.listReminders(t.user(), t.out(), 0);
            case IGNORE -> {
                if (!understoodLate(t, text)) t.say(ConversationMessages.MINH_KHONG_TAO_HAY_THAY);
            }
            case ASK -> question(t, text);
            case REMIND -> reminderCommandService.createReminder(t.ctx(), text, t.reply(), linkedDebt.orElse(null));
            case TRY_TIME -> tryTime(t, text);
        }
    }

    private void question(ReadingTurn t, String text) {
        if (learned.doubtsAgenda(text) && understoodLate(t, text) || reminderCommandService.answerSchedule(t.ctx(), text, t.reply())
                || assistant.answer(t.user(), text, t.out()) || understoodLate(t, text)) return;
        unclear(t, text, true, ReplyBuilder.text(ConversationMessages.MINH_KHONG_THAY_BAN_LUU_2));
    }

    private void tryTime(ReadingTurn t, String text) {
        var parsed = parser.parse(ChatLanguage.reminder(text), time.nowIn(t.user().zone()));
        if (understoodLate(t, text)) return;
        if (parsed.ok() || parsed.error() == ParseResult.Error.PAST) t.reply().send(choicePromptService.propose(t.ctx(), text, parsed));
        else if (t.depth() == 0 || !assistant.answer(t.user(), text, t.out())) unclear(t, text, false, ReplyBuilder.noTime());
    }

    /** Ghi nhận là chưa hiểu, rồi mời người dùng chọn hoặc dạy lại. */
    private void unclear(ReadingTurn t, String text, boolean question, OutgoingMessage plain) {
        feedback.record(t.uid(), reminderCommandService.today(t.user()), FeedbackReason.UNCLEAR);
        t.reply().send(coach.offer(t.uid(), t.account(), text, choicePromptService.unsure(t.account(), text, question, plain)));
    }

    private boolean understoodLate(ReadingTurn t, String text) {
        return understoodLate(t.ctx(), t.msg(), t.reply(), t.out(), text, t.depth());
    }
}
