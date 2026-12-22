package vn.botnhacviec.conversation.service.impl;

import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureRouterService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import vn.botnhacviec.account.service.AccountGuardService;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.ItemActions;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.constants.ItemActionsPatterns;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.conversation.constants.ConversationMessages;
import vn.botnhacviec.conversation.constants.ConversationPatterns;
import vn.botnhacviec.conversation.constants.FeedbackReason;
import vn.botnhacviec.conversation.constants.ItemEditTextPatterns;
import vn.botnhacviec.conversation.dto.ChatReply;
import vn.botnhacviec.conversation.service.ChatCommandService;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.ConversationFeedbackService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.conversation.service.EverydayPhraseService;
import vn.botnhacviec.conversation.service.GroupConversationService;
import vn.botnhacviec.conversation.service.ItemDeletionService;
import vn.botnhacviec.conversation.service.ItemEditService;
import vn.botnhacviec.conversation.service.MessageSendingService;
import vn.botnhacviec.conversation.service.MoneyPhraseTranslator;
import vn.botnhacviec.conversation.service.PhraseTeachingService;
import vn.botnhacviec.conversation.service.ReminderButtonService;
import vn.botnhacviec.conversation.service.ReminderCommandService;
import vn.botnhacviec.conversation.service.ReminderDraftService;
import vn.botnhacviec.conversation.service.SharedPhraseService;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.conversation.utils.ChatInputParser;
import vn.botnhacviec.conversation.utils.ChatIntent;
import vn.botnhacviec.conversation.utils.ClauseSplitter;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.conversation.utils.ReplyBuilder;
import vn.botnhacviec.daily.service.DailyInfoService;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.FinanceFocusService;
import vn.botnhacviec.expense.service.TransactionInterpreterService;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.NaturalVietnamese;
import vn.botnhacviec.language.utils.NoteLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.VietnameseTimeParser;
import vn.botnhacviec.note.dto.NoteView;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.note.service.NoteService;
import vn.botnhacviec.personalfile.service.PersonalFileService;
import vn.botnhacviec.personalitem.service.PersonalItemConversationService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.service.UserService;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class ConversationServiceImpl implements ConversationService {

    private static final Logger log = LoggerFactory.getLogger(ConversationServiceImpl.class);
    private static final int MAX_INPUT = 4000;

    private final ChannelRegistry channels;
    private final AssistantService assistant;
    private final NoteService notes;
    private final ItemEditService edits;
    private final ShownItemMemoryService shownItemMemoryService;
    private final ItemDeletionService itemDeletionService;
    private final ReminderDraftService plans;
    private final PhraseTeachingService coach;
    private final ConversationFeedbackService feedback;
    private final PersonalItemConversationService organizer;
    private final PersonalFileService files;
    private final TransactionInterpreterService interpreter;
    private final AccountGuardService guard;
    private final ExpenseConversationService spending;
    private final FinanceFocusService financeFocusService;
    private final DailyInfoService dailyInfo;
    private final EverydayPhraseService everyday;
    private final MoneyPhraseTranslator moneyPhraseTranslator;
    private final ConversationMemoryService conversationMemoryService;
    private final ChoicePromptService choicePromptService;
    private final SharedPhraseService shared;
    private final FeatureRouterService features;
    private final UserService users;
    private final GroupConversationService group;
    private final ReminderButtonService callbacks;
    private final MessageSendingService sender;
    private final VietnameseTimeParser parser;
    private final TimeProvider time;

    private final ChatCommandService chatCommandService;
    private final ReminderCommandService reminderCommandService;

    public ConversationServiceImpl(ChannelRegistry channels, UserService users, GroupConversationService group, ReminderButtonService callbacks,
                               MessageSendingService sender, VietnameseTimeParser parser, TimeProvider time,
                               AssistantService assistant, NoteService notes, ItemEditService edits, ShownItemMemoryService shownItemMemoryService, ItemDeletionService itemDeletionService, PhraseTeachingService coach, ConversationFeedbackService feedback, PersonalItemConversationService organizer, PersonalFileService files, TransactionInterpreterService interpreter,
                               ExpenseConversationService spending, FinanceFocusService financeFocusService, ReminderDraftService plans,
                               AccountGuardService guard,
                               DailyInfoService dailyInfo,
                               EverydayPhraseService everyday, MoneyPhraseTranslator moneyPhraseTranslator, ConversationMemoryService conversationMemoryService, ChoicePromptService choicePromptService,
                               SharedPhraseService shared, ChatCommandService chatCommandService, ReminderCommandService reminderCommandService,
                               FeatureRouterService features) {
        this.features = features;
        this.chatCommandService = chatCommandService;
        this.reminderCommandService = reminderCommandService;
        this.dailyInfo = dailyInfo;
        this.everyday = everyday;
        this.moneyPhraseTranslator = moneyPhraseTranslator;
        this.conversationMemoryService = conversationMemoryService;
        this.choicePromptService = choicePromptService;
        this.shared = shared;
        this.channels = channels;
        this.assistant = assistant;
        this.notes = notes;
        this.edits = edits;
        this.shownItemMemoryService = shownItemMemoryService;
        this.itemDeletionService = itemDeletionService;
        this.plans = plans;
        this.coach = coach;
        this.files=files;
        this.organizer=organizer;
        this.feedback=feedback;
        this.interpreter=interpreter;
        this.guard = guard;
        this.spending = spending;
        this.financeFocusService = financeFocusService;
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

        int gate = guard.inbound(msg);
        String command = msg.text() == null || msg.hasPhoto() || msg.isCallback() ? "" : msg.text().strip().toLowerCase(Locale.ROOT);
        if (gate != 0 && !(gate == 4 && List.of("/dangnhap","/login","/pin","/khoa","/privacy","/help","/start","/id").contains(command))) {
            String reason = switch(gate) {
                case 3 -> ConversationMessages.TAI_KHOAN_DANG_BI_KHOA;
                case 4 -> ConversationMessages.CHAT_DA_KHOA_VAO_CAI.formatted(msg.channel().name());
                default -> ConversationMessages.BAN_GUI_QUA_NHANH_VUI;
            };
            if (gate != 2 && msg.privateChat()) {
                if (msg.isCallback()) adapter.acknowledge(msg,reason,null);
                else adapter.send(msg.externalChatId(), ReplyBuilder.text(reason));
            }
            return;
        }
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
        AssistantService.Out out = out(adapter, msg.externalChatId(), ctx.account().getId());
        if (msg.hasPhoto()) {
            plans.clear(ctx.account().getId());
            organizer.clear(ctx.account().getId());
            spending.clear(ctx.account().getId());
            coach.clear(ctx.account().getId());
            shownItemMemoryService.clear(ctx.account().getId());
            boolean voice=msg.photoRef().startsWith("voice:");
            boolean document=msg.photoRef().startsWith("file:");
            String caption = msg.text() == null ? "" : ChatLanguage.fold(msg.text());
            boolean receipt=ConversationPatterns.OCR_THU_CHI_DOC.matcher(caption).matches();
            if(voice || document || receipt) {
                String[] parts=msg.photoRef().split(":",3);
                var data=adapter.downloadPhoto(document?parts[2]:voice?parts[1]:msg.photoRef());
                if(data.isEmpty()) {reply.send(ReplyBuilder.text(ConversationMessages.KHONG_TAI_DUOC_TEP));return;}
                try {
                    if(document) {
                        String name=new String(java.util.Base64.getUrlDecoder().decode(parts[1]),java.nio.charset.StandardCharsets.UTF_8);
                        var saved=files.store(ctx.user().getId(),name,data.get());
                        reply.send(ReplyBuilder.text(ConversationMessages.DA_LUU_TAI_LIEU_NHAN.formatted(saved.id(), saved.title())));
                    } else {
                        var read=files.recognize(voice,data.get());
                        if(voice && !guard.chatLocked(ctx.account().getId()) && answerSpoken(msg,read.text())) return;
                        if(!guard.chatLocked(ctx.account().getId())) {
                            String direction = caption.startsWith("/ocr ") ? caption.substring(5) : "";
                            reply.send(recognized(ctx.user(),ctx.account().getId(),voice,read.text(),direction));
                        }
                    }
                } catch(ApiException e) {reply.send(ReplyBuilder.text(e.getMessage()));}
                return;
            }
            if (guard.usage(ctx.user().getId()) >= guard.quota()) {
                reply.send(ReplyBuilder.text(ConversationMessages.DA_HET_DUNG_LUONG_ANH));
                return;
            }
            byte[] bytes = adapter.downloadPhoto(msg.photoRef()).orElse(null);
            if (bytes == null || bytes.length == 0) {
                reply.send(ReplyBuilder.text(ConversationMessages.KHONG_TAI_DUOC_ANH_VUI));
                return;
            }
            try {
                assistant.savePhoto(ctx.user(), msg.channel().name(), msg.photoRef(), bytes, msg.text(), out);
            } catch (ApiException e) {
                reply.send(ReplyBuilder.text(e.getMessage()));
            }
            return;
        }
        // Có máy gõ dấu tách rời khỏi chữ (NFD): ghép lại trước, nếu không các mẫu có dấu đều trượt
        String text = msg.text() == null ? "" : TextNormalizer.nfc(msg.text()).strip();
        if (text.isEmpty()) {
            shownItemMemoryService.clear(ctx.account().getId());
            reply.send(ReplyBuilder.text(ConversationMessages.BAN_GUI_TIN_NHAN_CHU));
            return;
        }
        if (text.length() > MAX_INPUT) {
            shownItemMemoryService.clear(ctx.account().getId());
            reply.send(ReplyBuilder.text(ConversationMessages.TIN_NHAN_DAI_QUA_KY));
            return;
        }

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
            understand(ctx, parts.size() == 1 ? msg : msg.withSourceId(msg.messageId() + "#" + i), reply, out, parts.size() == 1 ? text : parts.get(i));
        }
    }

    /** Dịch câu đời thường sang lệnh quen thuộc trước khi chuyển cho các bộ xử lý. */
    /** Tính năng trả lời xong, hoặc nhờ bộ có sẵn chạy một câu lệnh chuẩn. */
    private void answerFeature(UserContext ctx, IncomingMessage msg, ChatReply reply, AssistantService.Out out, FeatureResult result) {
        if (result.reply() != null) reply.send(result.reply());
        if (result.command() == null) return;
        var step = everyday.early(ctx, result.command(), false);
        if (step.reply() != null) reply.send(step.reply());
        else route(ctx, msg, reply, out, step.text() == null ? result.command() : step.text(), 0);
    }

    private void understand(UserContext ctx, IncomingMessage msg, ChatReply reply, AssistantService.Out out, String text) {
        var feature = choicePromptService.waiting(ctx.account().getId(), text) || msg.replyTo() != null ? Optional.<FeatureResult>empty() : features.route(ctx, text);
        if (feature.isPresent()) {
            answerFeature(ctx, msg, reply, out, feature.get());
            return;
        }
        var step = everyday.early(ctx, text, msg.replyTo() != null);
        if (step.reply() != null) reply.send(step.reply());
        else route(ctx, msg, reply, out, step.text() == null ? text : step.text(), 0);
    }

    /** Câu không bộ nào hiểu: thử lớp đời thường lần cuối trước khi trả lời "chưa hiểu". */
    private boolean understoodLate(UserContext ctx, IncomingMessage msg, ChatReply reply, AssistantService.Out out, String text, int depth) {
        if (depth > 0) return false;
        var step = everyday.late(ctx, text);
        if (step.reply() != null) reply.send(step.reply());
        else if (step.text() != null) route(ctx, msg, reply, out, step.text(), depth + 1);
        else return false;
        return true;
    }

    private void route(UserContext ctx, IncomingMessage msg, ChatReply reply, AssistantService.Out out, String text, int depth) {
        long chatAccount = ctx.account().getId();
        String intent = ChatLanguage.fold(text);
        if (ConversationPatterns.XAC_NHAN_GHI_CHU.matcher(intent).matches()) {
            var draft = plans.take(ctx.user().getId(),chatAccount);
            if (draft != null) {
                if (!intent.startsWith("xac nhan")) reply.send(ReplyBuilder.text(ConversationMessages.DA_HUY_BAN_NHAP_CHUA));
                else if ((draft.at() == null) != intent.equals("xac nhan ghi chu"))
                    reply.send(ReplyBuilder.text(ConversationMessages.KHONG_DUNG_LOAI_BAN_NHAP));
                else if (draft.at() == null) reply.send(assistant.saveText(ctx.user(), draft.content(), out));
                else if (!draft.zone().equals(ctx.user().getTimezone()) || !draft.at().isAfter(time.nowIn(ctx.user().zone()))
                        || draft.automatic() && !plans.stillFree(ctx.user(),draft.at()))
                    reply.send(ReplyBuilder.text(ConversationMessages.GIO_DA_QUA_HOAC_LICH));
                else reminderCommandService.saveReminder(ctx,new ParseResult(draft.at(),null,null,draft.content(),false,null),draft.content(),reply,null);
                return;
            }
            if (intent.startsWith("xac nhan")) {
                reply.send(ReplyBuilder.text(ConversationMessages.KHONG_CO_BAN_NHAP_CON));
                return;
            }
        } else plans.clear(chatAccount);
        String proposal = plans.auto(ctx.user(),chatAccount,text);
        if (proposal != null) {
            organizer.clear(chatAccount);
            spending.clear(chatAccount);
            shownItemMemoryService.clear(chatAccount);
            coach.clear(chatAccount);
            reply.send(ReplyBuilder.text(proposal));
            return;
        }
        var noteInput=ChatInputParser.notePrefix(text);
        boolean memoryRequest=ConversationPatterns.NHO_GIUP_TOI_HAY.matcher(intent).matches();
        var personal=noteInput.isPresent() && !memoryRequest ? null :
                organizer.handle(ctx.user().getId(),ctx.account().getId(),msg.messageId(),text);
        if(ConversationMessages.CHUA_CO_NGAY_SINH_NHAT.equals(personal)) {
            // Ngày sinh có thể đang nằm trong ghi chú, ví dụ "vợ mình sinh ngày 8/3"
            var who=ConversationPatterns.SINH_NHAT_CUA_LA.matcher(ConversationPatterns.ROUTE_PATTERN_2.matcher(intent).replaceFirst(""));
            if(who.find() && assistant.search(ctx.user(),who.group(1)+" sinh",out)) return;
        }
        if(personal!=null) {
            spending.clear(ctx.account().getId());
            coach.clear(ctx.account().getId());
            shownItemMemoryService.clear(ctx.account().getId());
            reply.send(ReplyBuilder.text(personal));
            return;
        }
        String folded=ChatLanguage.fold(text);
        var daily = dailyInfo.reply(ctx.user().getId(), ctx.user().zone(), text);
        if (daily.isPresent()) {
            conversationMemoryService.touchedDaily(chatAccount, text, daily.get());
            reply.send(ReplyBuilder.text(daily.get()));
            return;
        }
        if(ConversationPatterns.XOA_RUT_LAI_THU.matcher(folded).matches()) {
            reply.send(ReplyBuilder.text(shared.withdraw(ctx.user().getId())));
            return;
        }
        if(folded.equals("quen ngu canh")) {
            spending.forget(ctx.account().getId());
            shownItemMemoryService.clear(ctx.account().getId());
            coach.clear(ctx.account().getId());
            assistant.clearMemory(ctx.user().getId());
            sender.clearChoices(ctx.account().getId());
            conversationMemoryService.forget(chatAccount);
            reply.send(ReplyBuilder.text(ConversationMessages.DA_QUEN_NGU_CANH_TAM));
            return;
        }
        if(ConversationPatterns.XEM_GUI_LAI_ANH.matcher(folded).matches()) {
            String ordinal=folded.substring(folded.lastIndexOf(' ')+1);
            int index=switch(ordinal) {case "nhat"->1; case "hai"->2; case "ba"->3; default->Integer.parseInt(ordinal);};
            shownItemMemoryService.photo(ctx.account().getId(),index).flatMap(id->notes.find(ctx.user().getId(),id))
                    .filter(NoteView::isPhoto).ifPresentOrElse(n->{
                        out.focusNotes(List.of(n.id()));
                        out.sendPhoto(n,ConversationMessages.ANH.formatted(n.id()));
                    },()->reply.send(ReplyBuilder.text(ConversationMessages.KHONG_CO_ANH_VI_TRI)));
            return;
        }
        if(!channels.get(msg.channel()).orElseThrow().supportsButtons() && !ConversationPatterns.ROUTE_PATTERN.matcher(text).matches()) sender.clearChoices(ctx.account().getId());
        var training = coach.control(ctx.user(), ctx.account().getId(), text);
        if (training.isPresent()) {
            spending.clear(ctx.account().getId());
            shownItemMemoryService.clear(ctx.account().getId());
            reply.send(training.get());
            return;
        }
        if (noteInput.isPresent()) {
            organizer.clear(chatAccount);
            spending.clear(chatAccount);
            shownItemMemoryService.clear(chatAccount);
            reply.send(assistant.saveText(ctx.user(),noteInput.get(),out));
            return;
        }
        var reference=shownItemMemoryService.noteReference(ctx.user(),chatAccount,text);
        if(reference.isPresent()) {
            spending.clear(chatAccount);
            if(reference.get().isBlank() || !assistant.search(ctx.user(),reference.get(),out))
                reply.send(ReplyBuilder.text(ConversationMessages.KHONG_TIM_THAY_MUC_NAY));
            return;
        }
        if (NoteLanguage.recall(text) || NoteLanguage.fieldQuestion(text)) {
            var kind=ChatIntent.detect(text);
            if (kind!=ChatIntent.NOTES && kind!=ChatIntent.REMIND) {
                spending.clear(chatAccount);
                shownItemMemoryService.clear(chatAccount);
                if (!assistant.answer(ctx.user(),text,out)) reply.send(ReplyBuilder.text(ConversationMessages.MINH_KHONG_THAY_BAN_LUU));
                return;
            }
        }
        text=NaturalVietnamese.expand(text);
        if (!text.startsWith("/")) {
            Optional<OutgoingMessage> response = edits.handle(ctx.user(), ctx.account().getId(), text);
            if (response.isPresent()) {
                spending.clear(ctx.account().getId());
                reply.send(response.get());
                return;
            }
        }
        shownItemMemoryService.clear(ctx.account().getId());
        if (text.startsWith("/") || interpreter.requested(text)) {
            var expense = spending.handle(ctx.user(), ctx.account().getId(), text, msg,interpreter.prepare(text));
            if (expense.isPresent()) {
                conversationMemoryService.touchedMoney(chatAccount,expense.get().text(),text,reminderCommandService.today(ctx.user()));
                if(reply.send(expense.get())) spending.delivered(ctx.account().getId(),msg.messageId());
                return;
            }
            chatCommandService.handleCommand(ctx, text, reply, msg, out);
            return;
        }
        if (ctx.isNew()) {
            reply.send(ReplyBuilder.welcome(msg.displayName()));
        }
        text = coach.expand(ctx.user().getId(), text).orElse(text);
        if (text.length() > MAX_INPUT) {
            reply.send(ReplyBuilder.text(ConversationMessages.CAU_SAU_KHI_AP_DUNG));
            return;
        }
        var linkedDebt=financeFocusService.debtForReminder(ctx.user().getId(),ctx.account().getId(),text);
        // A time-first request can contain a complete financial phrase including a name and amount.
        if (ChatInputParser.notePrefix(text).isEmpty() && ChatIntent.detect(text)==ChatIntent.REMIND) {
            spending.clear(ctx.account().getId());
            reminderCommandService.createReminder(ctx,text,reply,linkedDebt.orElse(null));
            return;
        }
        var expense = spending.handle(ctx.user(), ctx.account().getId(), text, msg,null);
        if (expense.isPresent()) {
            conversationMemoryService.touchedMoney(chatAccount,expense.get().text(),text,reminderCommandService.today(ctx.user()));
                if(reply.send(choicePromptService.choices(ctx.user().getId(),chatAccount,text,expense.get()))) spending.delivered(ctx.account().getId(),msg.messageId());
            return;
        }
        Optional<String> note = ChatInputParser.notePrefix(text);
        if (note.isPresent()) {
            reply.send(assistant.saveText(ctx.user(), note.get(), out));
        } else if (ConversationPatterns.GUI_LAI_XEM_ANH.matcher(ChatLanguage.fold(text)).matches()) {
            notes.latestPhoto(ctx.user().getId()).ifPresentOrElse(
                    n -> {
                        out.focusNotes(List.of(n.id()));
                        out.sendPhoto(n, ConversationMessages.ANH_DA_LUU_GAN_NHAT.formatted(n.id()));
                    },
                    () -> reply.send(ReplyBuilder.text(ConversationMessages.MINH_CHUA_LUU_ANH_NAO)));
        } else {
            AppUser user = ctx.user();
            switch (ChatIntent.detect(text)) {
                case SAVE -> reply.send(assistant.saveText(user, text, out));
                case NOTES -> assistant.list(user, out, 0);
                case SCHEDULE -> reminderCommandService.listReminders(user, out, 0);
                case IGNORE -> reply.send(ReplyBuilder.text(ConversationMessages.MINH_KHONG_TAO_HAY_THAY));
                case ASK -> {
                    if (!reminderCommandService.answerSchedule(ctx, text, reply) && !assistant.answer(user, text, out)
                            && !understoodLate(ctx, msg, reply, out, text, depth)) {
                        feedback.record(user.getId(),reminderCommandService.today(user),FeedbackReason.UNCLEAR);
                        reply.send(coach.offer(user.getId(), ctx.account().getId(), text, choicePromptService.unsure(ctx.account().getId(), text, true,
                                ReplyBuilder.text(ConversationMessages.MINH_KHONG_THAY_BAN_LUU_2))));
                    }
                }
                case REMIND -> reminderCommandService.createReminder(ctx, text, reply,linkedDebt.orElse(null));
                case TRY_TIME -> {
                    var parsed = parser.parse(ChatLanguage.reminder(text), time.nowIn(user.zone()));
                    if (understoodLate(ctx, msg, reply, out, text, depth)) return;
                    if (parsed.ok() || parsed.error() == ParseResult.Error.PAST) {
                        reply.send(choicePromptService.propose(ctx, text, parsed));
                    } else if (!assistant.answer(user, text, out)) {
                        feedback.record(user.getId(),reminderCommandService.today(user),FeedbackReason.UNCLEAR);
                        reply.send(coach.offer(user.getId(), ctx.account().getId(), text, choicePromptService.unsure(ctx.account().getId(), text, false, ReplyBuilder.noTime())));
                    }
                }
            }
        }
    }

    private void pressFeature(UserContext ctx, IncomingMessage msg, ChannelAdapter adapter, String data) {
        var result = features.press(ctx, data);
        if (result.isEmpty()) {
            adapter.acknowledge(msg, ConversationMessages.LUA_CHON_NAY_DA_HET, null);
            return;
        }
        if (result.get().reply() != null) adapter.refresh(msg, result.get().reply());
        else adapter.acknowledgeTap(msg);
        if (result.get().command() == null) return;
        Long account = ctx.account().getId();
        var typed = IncomingMessage.text(msg.channel(), msg.externalUserId(), msg.externalChatId(), true, msg.displayName(), result.get().command())
                .withSourceId(msg.callbackId() == null ? data : msg.callbackId());
        understand(ctx, typed, new ChatReply(sender, adapter, msg.externalChatId(), account), out(adapter, msg.externalChatId(), account), result.get().command());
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
        if (data.startsWith("opt:")) {
            String chosen = msg.privateChat() ? choicePromptService.option(account, data) : null;
            if (chosen == null) {
                adapter.acknowledge(msg, ConversationMessages.LUA_CHON_NAY_DA_HET, null);
                return;
            }
            adapter.acknowledgeTap(msg);
            var typed = IncomingMessage.text(msg.channel(), msg.externalUserId(), msg.externalChatId(), true, msg.displayName(), chosen)
                    .withSourceId(msg.callbackId() == null ? data : msg.callbackId());
            understand(ctx, typed, new ChatReply(sender, adapter, msg.externalChatId(), account), out(adapter, msg.externalChatId(), account), chosen);
            return;
        }
        if (data.startsWith(FeatureRouterService.BUTTON_PREFIX) && msg.privateChat()) {
            pressFeature(ctx, msg, adapter, data);
            return;
        }
        spending.clear(account);
        if (data.startsWith("teach:")) {
            String result = msg.privateChat() ? coach.start(ctx.user().getId(), account, data)
                    : ConversationMessages.CHI_DAY_BOT_TRONG_CHAT;
            adapter.acknowledge(msg, result, result);
            return;
        }
        if (data.startsWith("share:")) {
            String result = !msg.privateChat() ? ConversationMessages.CHI_GUI_CAU_TRONG_CHAT
                    : coach.unclear(ctx.user().getId(), account, data).map(p -> shared.send(ctx.user().getId(), p)).orElse(ConversationMessages.NUT_DA_HET_HAN_NHAN);
            adapter.acknowledge(msg, result, result);
            return;
        }
        if (data.startsWith("learn:")) {
            String result = msg.privateChat() ? coach.press(ctx.user().getId(), account, data)
                    : ConversationMessages.CHI_DAY_BOT_TRONG_CHAT;
            adapter.acknowledge(msg, result, result);
            return;
        }
        coach.clear(account);
        if (msg.privateChat() && data.startsWith("menu:") && ReplyBuilder.MENU_COMMANDS.containsKey(data.substring(5))) {
            adapter.acknowledgeTap(msg);
            // Chạy như người dùng tự gõ câu lệnh.
            handle(IncomingMessage.text(msg.channel(), msg.externalUserId(), msg.externalChatId(), true,
                    msg.displayName(), ReplyBuilder.MENU_COMMANDS.get(data.substring(5))));
            return;
        }
        var item = ItemActionsPatterns.ACTION.matcher(data);
        var more = ItemActionsPatterns.MORE.matcher(data);
        if (msg.privateChat() && (item.matches() || more.matches())) {
            adapter.acknowledgeTap(msg);
            var out = out(adapter, msg.externalChatId(), account);
            if (item.matches()) {
                out.send(edits.selectItem(ctx.user(), account, item.group(1).equals("reminder"),
                        Long.parseLong(item.group(3)), item.group(2).equals("delete")));
            } else {
                shownItemMemoryService.clear(account);
                int offset = Integer.parseInt(more.group(2));
                if (more.group(1).equals("note")) assistant.list(ctx.user(), out, offset);
                else reminderCommandService.listReminders(ctx.user(), out, offset);
            }
            return;
        }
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
        else route(ctx,typed,reply,out(adapter,msg.externalChatId(),ctx.account().getId()),step.text() == null ? text + "?" : step.text(),0);
        return true;
    }

    @Override
    public OutgoingMessage recognized(AppUser user,long account,boolean voice,String raw,String direction) {
        String text = raw.strip();
        if (text.isBlank() || text.length() >= 2500 || voice && ChatLanguage.sensitive(text))
            return ReplyBuilder.text(ConversationMessages.KHONG_THE_TAO_BAN_NHAP);
        String heard = voice ? moneyPhraseTranslator.heardAs(text,reminderCommandService.today(user)) : text;
        if (voice && EverydayText.notMine(heard)) return ReplyBuilder.text(ConversationMessages.CAU_NAY_CO_VE_KHONG.formatted(text));
        var money = spending.mediaPreview(user,account,heard,voice,direction);
        if (money.isPresent()) {
            var draft = money.get();
            return new OutgoingMessage((voice ? ConversationMessages.RECOGNIZED_TEXT.formatted(text) : ConversationMessages.RECOGNIZED_TEXT_2) + draft.text(),draft.buttons());
        }
        if (voice) {
            // Lịch lặp, nhắc trước hoặc chưa nói giờ: đọc lại và chờ người dùng đồng ý
            var parsed = parser.parse(ChatLanguage.reminder(heard),time.nowIn(user.zone()));
            boolean asked = ConversationPatterns.NHAC_DAT_LICH_HEN.matcher(ChatLanguage.fold(heard)).matches();
            if (parsed.ok() && !ConversationPatterns.HUY_XOA_DUNG_NHAC.matcher(ChatLanguage.fold(heard)).matches() && !heard.contains("?") && !heard.contains("\n")
                    && ChatInputParser.notePrefix(heard).isEmpty() && (!asked || parsed.recurrence() != null || parsed.remindBefore() != null || parsed.timeDefaulted())) {
                var offer = choicePromptService.propose(user,account,heard,parsed).text();
                if (offer.contains(ConversationMessages.NHAN)) return ReplyBuilder.text(ConversationMessages.RECOGNIZED_TEXT_3.formatted(text, offer));
            }
            return ReplyBuilder.text(ConversationMessages.RECOGNIZED_TEXT_3.formatted(text, plans.voice(user,account,heard)));
        }
        return ReplyBuilder.text(ConversationMessages.CHUA_GHI_CAN_MOT_TONG.formatted((ChatLanguage.sensitive(text) ? "" : "\n" + text)));
    }



    /** Kênh trả lời cho trợ lý: gửi chữ (qua MessageSendingService) và gửi ảnh đã lưu. */
    private AssistantService.Out out(ChannelAdapter adapter, String chatId, Long accountId) {
        return new AssistantService.Out() {
            @Override
            public String scope() { return "chat-"+accountId; }
            @Override
            public void focusNotes(List<Long> ids) {
                conversationMemoryService.touchedNotes(accountId, ids);
                shownItemMemoryService.notes(accountId, ids);
            }

            @Override
            public void send(OutgoingMessage m) {
                try {
                    if (guard.chatLocked(accountId)) return;
                    sender.send(adapter, chatId, accountId, m);
                } catch (RuntimeException e) {
                    log.warn("Gửi trả lời thất bại tới {} chat {}: {}", adapter.channel(), chatId, e.getMessage());
                }
            }

            @Override
            public void sendPhoto(NoteView n, String caption) {
                if (guard.chatLocked(accountId)) return;
                try {
                    String ref = adapter.channel().name().equals(n.mediaChannel()) ? n.mediaRef() : null;
                    adapter.sendPhoto(chatId, ref, n.hasBackup() ? notes.readBackup(n).orElse(null) : null,
                            ItemActions.note(caption, n.id()));
                } catch (RuntimeException e) {
                    log.warn("Gửi ảnh #{} thất bại: {}", n.id(), e.getMessage());
                    send(OutgoingMessage.of(ConversationMessages.KHONG_GUI_LAI_DUOC_ANH.formatted(n.id())));
                }
            }
        };
    }

}
