package vn.botnhacviec.conversation.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import vn.botnhacviec.account.service.AccountGuardService;
import vn.botnhacviec.account.service.WebAuthService;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.ItemActions;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.ConversationFeedbackService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.conversation.service.EverydayPhraseService;
import vn.botnhacviec.conversation.service.GroupConversationService;
import vn.botnhacviec.conversation.service.ItemEditService;
import vn.botnhacviec.conversation.service.MessageSendingService;
import vn.botnhacviec.conversation.service.MoneyPhraseTranslator;
import vn.botnhacviec.conversation.service.PhraseTeachingService;
import vn.botnhacviec.conversation.service.ReminderButtonService;
import vn.botnhacviec.conversation.service.ReminderDraftService;
import vn.botnhacviec.conversation.service.SharedPhraseService;
import vn.botnhacviec.conversation.utils.ChatInputParser;
import vn.botnhacviec.conversation.utils.ChatIntent;
import vn.botnhacviec.conversation.utils.ClauseSplitter;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.conversation.utils.ItemEditText;
import vn.botnhacviec.conversation.utils.ReplyBuilder;
import vn.botnhacviec.daily.service.DailyInfoService;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.TransactionInterpreterService;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.NaturalVietnamese;
import vn.botnhacviec.language.utils.NoteLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.TimeWords;
import vn.botnhacviec.language.utils.VietnameseTimeParser;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.note.service.NoteService;
import vn.botnhacviec.personalfile.service.PersonalFileService;
import vn.botnhacviec.personalitem.service.PersonalItemConversationService;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.reminder.service.ReminderService.CreateOutcome;
import vn.botnhacviec.team.service.TeamService;
import vn.botnhacviec.team.service.TeamService.ChangeOutcome;
import vn.botnhacviec.team.utils.TeamReplyBuilder;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.service.UserService;
import vn.botnhacviec.user.service.UserService.LinkOutcome;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ConversationServiceImpl implements ConversationService {

    private static final Logger log = LoggerFactory.getLogger(ConversationServiceImpl.class);
    private static final Pattern RANGE = Pattern.compile("^(.+?)\\s*(?:-|–|đến|toi|tới)\\s*(.+)$");
    private static final int MAX_INPUT = 4000;

    private final ChannelRegistry channels;
    private final AssistantService assistant;
    private final NoteService notes;
    private final ItemEditService edits;
    private final ReminderDraftService plans;
    private final PhraseTeachingService coach;
    private final ConversationFeedbackService feedback;
    private final PersonalItemConversationService organizer;
    private final PersonalFileService files;
    private final TransactionInterpreterService interpreter;
    private final AccountGuardService guard;
    private final ExpenseConversationService spending;
    private final WebAuthService webAuth;
    private final DailyInfoService dailyInfo;
    private final EverydayPhraseService everyday;
    private final MoneyPhraseTranslator moneyPhraseTranslator;
    private final ConversationMemoryService conversationMemoryService;
    private final ChoicePromptService choicePromptService;
    private final SharedPhraseService shared;
    private final UserService users;
    private final ReminderService reminders;
    private final TeamService team;
    private final GroupConversationService group;
    private final ReminderButtonService callbacks;
    private final MessageSendingService sender;
    private final VietnameseTimeParser parser;
    private final TimeProvider time;

    public ConversationServiceImpl(ChannelRegistry channels, UserService users, ReminderService reminders,
                               TeamService team, GroupConversationService group, ReminderButtonService callbacks,
                               MessageSendingService sender, VietnameseTimeParser parser, TimeProvider time,
                               AssistantService assistant, NoteService notes, ItemEditService edits, PhraseTeachingService coach, ConversationFeedbackService feedback, PersonalItemConversationService organizer, PersonalFileService files, TransactionInterpreterService interpreter,
                               ExpenseConversationService spending, ReminderDraftService plans,
                               AccountGuardService guard,
                               DailyInfoService dailyInfo,
                               EverydayPhraseService everyday, MoneyPhraseTranslator moneyPhraseTranslator, ConversationMemoryService conversationMemoryService, ChoicePromptService choicePromptService,
                               SharedPhraseService shared,
                               @org.springframework.context.annotation.Lazy WebAuthService webAuth) {
        this.webAuth = webAuth;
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
        this.plans = plans;
        this.coach = coach;
        this.files=files;
        this.organizer=organizer;
        this.feedback=feedback;
        this.interpreter=interpreter;
        this.guard = guard;
        this.spending = spending;
        this.users = users;
        this.reminders = reminders;
        this.team = team;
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
                .orElseThrow(() -> new IllegalStateException("Chưa cấu hình kênh " + msg.channel()));

        int gate = guard.inbound(msg);
        String command = msg.text() == null || msg.hasPhoto() || msg.isCallback() ? "" : msg.text().strip().toLowerCase(Locale.ROOT);
        if (gate != 0 && !(gate == 4 && List.of("/dangnhap","/login","/pin","/khoa","/privacy","/help","/start","/id").contains(command))) {
            String reason = switch(gate) {
                case 3 -> "Tài khoản đang bị khóa.";
                case 4 -> "🔒 Chat đã khóa. Vào Cài đặt trên web và chọn Mở chat " + msg.channel().name() + ".";
                default -> "Bạn gửi quá nhanh. Vui lòng thử lại sau một phút.";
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
        Reply reply = new Reply(sender, adapter, msg.externalChatId(), ctx.account().getId());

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
            edits.clear(ctx.account().getId());
            boolean voice=msg.photoRef().startsWith("voice:");
            boolean document=msg.photoRef().startsWith("file:");
            String caption = msg.text() == null ? "" : ChatLanguage.fold(msg.text());
            boolean receipt=caption.matches("/ocr(?: thu| chi)?|doc hoa don|quet hoa don");
            if(voice || document || receipt) {
                String[] parts=msg.photoRef().split(":",3);
                var data=adapter.downloadPhoto(document?parts[2]:voice?parts[1]:msg.photoRef());
                if(data.isEmpty()) {reply.send(ReplyBuilder.text("Không tải được tệp."));return;}
                try {
                    if(document) {
                        String name=new String(java.util.Base64.getUrlDecoder().decode(parts[1]),java.nio.charset.StandardCharsets.UTF_8);
                        var saved=files.store(ctx.user().getId(),name,data.get());
                        reply.send(ReplyBuilder.text("Đã lưu tài liệu #"+saved.id()+" · "+saved.title()+"\nNhắn “tìm tài liệu” kèm từ khóa."));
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
                reply.send(ReplyBuilder.text("Đã hết dung lượng ảnh. Xóa bớt ảnh trong /ghichu để tiếp tục."));
                return;
            }
            byte[] bytes = adapter.downloadPhoto(msg.photoRef()).orElse(null);
            if (bytes == null || bytes.length == 0) {
                reply.send(ReplyBuilder.text("Không tải được ảnh. Vui lòng gửi lại ảnh tối đa 10 MiB."));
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
            edits.clear(ctx.account().getId());
            reply.send(ReplyBuilder.text("Bạn gửi tin nhắn chữ hoặc ảnh PNG, JPG, WebP, GIF nhé. Có thể gửi ảnh dưới dạng tệp."));
            return;
        }
        if (text.length() > MAX_INPUT) {
            edits.clear(ctx.account().getId());
            reply.send(ReplyBuilder.text("Tin nhắn dài quá 4000 ký tự. Bạn rút ngắn rồi gửi lại nhé."));
            return;
        }

        // Nền tảng không có nút (Zalo): trả lời "1", "2"… = bấm nút tương ứng
        Optional<String> choice = adapter.supportsButtons() ? Optional.empty()
                : sender.resolveChoice(ctx.account().getId(), text);
        if(!adapter.supportsButtons() && text.matches("[1-9]") && choice.isEmpty()) {
            reply.send(ReplyBuilder.text("Không có lựa chọn hợp lệ. Hãy mở lại danh sách hoặc gửi số tiền kèm đơn vị."));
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
    private void understand(UserContext ctx, IncomingMessage msg, Reply reply, AssistantService.Out out, String text) {
        var step = everyday.early(ctx, text, msg.replyTo() != null);
        if (step.reply() != null) reply.send(step.reply());
        else route(ctx, msg, reply, out, step.text() == null ? text : step.text(), 0);
    }

    /** Câu không bộ nào hiểu: thử lớp đời thường lần cuối trước khi trả lời "chưa hiểu". */
    private boolean understoodLate(UserContext ctx, IncomingMessage msg, Reply reply, AssistantService.Out out, String text, int depth) {
        if (depth > 0) return false;
        var step = everyday.late(ctx, text);
        if (step.reply() != null) reply.send(step.reply());
        else if (step.text() != null) route(ctx, msg, reply, out, step.text(), depth + 1);
        else return false;
        return true;
    }

    private void route(UserContext ctx, IncomingMessage msg, Reply reply, AssistantService.Out out, String text, int depth) {
        long chatAccount = ctx.account().getId();
        String intent = ChatLanguage.fold(text);
        if (intent.matches("xac nhan (?:ghi chu|lich)|huy|thoi|bo qua")) {
            var draft = plans.take(ctx.user().getId(),chatAccount);
            if (draft != null) {
                if (!intent.startsWith("xac nhan")) reply.send(ReplyBuilder.text("Đã hủy bản nháp, chưa lưu."));
                else if ((draft.at() == null) != intent.equals("xac nhan ghi chu"))
                    reply.send(ReplyBuilder.text("Không đúng loại bản nháp. Chưa lưu."));
                else if (draft.at() == null) reply.send(assistant.saveText(ctx.user(), draft.content(), out));
                else if (!draft.zone().equals(ctx.user().getTimezone()) || !draft.at().isAfter(time.nowIn(ctx.user().zone()))
                        || draft.automatic() && !plans.stillFree(ctx.user(),draft.at()))
                    reply.send(ReplyBuilder.text("Giờ đã qua hoặc lịch đã thay đổi. Hãy chọn giờ lại. Chưa lưu."));
                else saveReminder(ctx,new ParseResult(draft.at(),null,null,draft.content(),false,null),draft.content(),reply,null);
                return;
            }
            if (intent.startsWith("xac nhan")) {
                reply.send(ReplyBuilder.text("Không có bản nháp còn hiệu lực. Chưa lưu."));
                return;
            }
        } else plans.clear(chatAccount);
        String proposal = plans.auto(ctx.user(),chatAccount,text);
        if (proposal != null) {
            organizer.clear(chatAccount);
            spending.clear(chatAccount);
            edits.clear(chatAccount);
            coach.clear(chatAccount);
            reply.send(ReplyBuilder.text(proposal));
            return;
        }
        var noteInput=ChatInputParser.notePrefix(text);
        boolean memoryRequest=intent.matches("^(?:nho giup toi|hay nho|ghi nho rang) .+ la .+");
        var personal=noteInput.isPresent() && !memoryRequest ? null :
                organizer.handle(ctx.user().getId(),ctx.account().getId(),msg.messageId(),text);
        if("Chưa có ngày sinh nhật này.".equals(personal)) {
            // Ngày sinh có thể đang nằm trong ghi chú, ví dụ "vợ mình sinh ngày 8/3"
            var who=Pattern.compile("^(?:.*\\b)?sinh nhat (?:cua )?(.+?)(?: la| khi| ngay| hom| con|$)").matcher(intent.replaceFirst("[?!.]+$",""));
            if(who.find() && assistant.search(ctx.user(),who.group(1)+" sinh",out)) return;
        }
        if(personal!=null) {
            spending.clear(ctx.account().getId());
            coach.clear(ctx.account().getId());
            edits.clear(ctx.account().getId());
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
        if(folded.matches("(?:xoa|rut lai|thu hoi)(?: het| tat ca| cac| nhung| may)* cau (?:(?:minh|toi) )?da gui(?: di)?")) {
            reply.send(ReplyBuilder.text(shared.withdraw(ctx.user().getId())));
            return;
        }
        if(folded.equals("quen ngu canh")) {
            spending.forget(ctx.account().getId());
            edits.clear(ctx.account().getId());
            coach.clear(ctx.account().getId());
            assistant.clearMemory(ctx.user().getId());
            sender.clearChoices(ctx.account().getId());
            conversationMemoryService.forget(chatAccount);
            reply.send(ReplyBuilder.text("Đã quên ngữ cảnh tạm. Sổ, ghi chú và lịch vẫn được giữ."));
            return;
        }
        if(folded.matches("(?:xem |gui lai )?anh thu (?:nhat|hai|ba|[1-9])")) {
            String ordinal=folded.substring(folded.lastIndexOf(' ')+1);
            int index=switch(ordinal) {case "nhat"->1; case "hai"->2; case "ba"->3; default->Integer.parseInt(ordinal);};
            edits.photo(ctx.account().getId(),index).flatMap(id->notes.find(ctx.user().getId(),id))
                    .filter(NoteService.NoteView::isPhoto).ifPresentOrElse(n->{
                        out.focusNotes(List.of(n.id()));
                        out.sendPhoto(n,"Ảnh #"+n.id());
                    },()->reply.send(ReplyBuilder.text("Không có ảnh ở vị trí đó. Hãy tìm lại ảnh.")));
            return;
        }
        if(!channels.get(msg.channel()).orElseThrow().supportsButtons() && !text.matches("[1-9]")) sender.clearChoices(ctx.account().getId());
        var training = coach.control(ctx.user(), ctx.account().getId(), text);
        if (training.isPresent()) {
            spending.clear(ctx.account().getId());
            edits.clear(ctx.account().getId());
            reply.send(training.get());
            return;
        }
        if (noteInput.isPresent()) {
            organizer.clear(chatAccount);
            spending.clear(chatAccount);
            edits.clear(chatAccount);
            reply.send(assistant.saveText(ctx.user(),noteInput.get(),out));
            return;
        }
        var reference=edits.noteReference(ctx.user(),chatAccount,text);
        if(reference.isPresent()) {
            spending.clear(chatAccount);
            if(reference.get().isBlank() || !assistant.search(ctx.user(),reference.get(),out))
                reply.send(ReplyBuilder.text("Không tìm thấy mục này trong các ghi chú của bạn."));
            return;
        }
        if (NoteLanguage.recall(text) || NoteLanguage.fieldQuestion(text)) {
            var kind=ChatIntent.detect(text);
            if (kind!=ChatIntent.NOTES && kind!=ChatIntent.REMIND) {
                spending.clear(chatAccount);
                edits.clear(chatAccount);
                if (!assistant.answer(ctx.user(),text,out)) reply.send(ReplyBuilder.text("Mình không thấy bạn lưu thông tin này. Thử tìm bằng /tim kèm từ khóa nhé."));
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
        edits.clear(ctx.account().getId());
        if (text.startsWith("/") || interpreter.requested(text)) {
            var expense = spending.handle(ctx.user(), ctx.account().getId(), text, msg,interpreter.prepare(text));
            if (expense.isPresent()) {
                conversationMemoryService.touchedMoney(chatAccount,expense.get().text(),text,today(ctx.user()));
                if(reply.send(expense.get())) spending.delivered(ctx.account().getId(),msg.messageId());
                return;
            }
            handleCommand(ctx, text, reply, msg, out);
            return;
        }
        if (ctx.isNew()) {
            reply.send(ReplyBuilder.welcome(msg.displayName()));
        }
        text = coach.expand(ctx.user().getId(), text).orElse(text);
        if (text.length() > MAX_INPUT) {
            reply.send(ReplyBuilder.text("Câu sau khi áp dụng mẫu quá dài. Bạn rút ngắn rồi thử lại nhé."));
            return;
        }
        var linkedDebt=spending.debtForReminder(ctx.user().getId(),ctx.account().getId(),text);
        // A time-first request can contain a complete financial phrase including a name and amount.
        if (ChatInputParser.notePrefix(text).isEmpty() && ChatIntent.detect(text)==ChatIntent.REMIND) {
            spending.clear(ctx.account().getId());
            createReminder(ctx,text,reply,linkedDebt.orElse(null));
            return;
        }
        var expense = spending.handle(ctx.user(), ctx.account().getId(), text, msg,null);
        if (expense.isPresent()) {
            conversationMemoryService.touchedMoney(chatAccount,expense.get().text(),text,today(ctx.user()));
                if(reply.send(choicePromptService.choices(ctx.user().getId(),chatAccount,text,expense.get()))) spending.delivered(ctx.account().getId(),msg.messageId());
            return;
        }
        Optional<String> note = ChatInputParser.notePrefix(text);
        if (note.isPresent()) {
            reply.send(assistant.saveText(ctx.user(), note.get(), out));
        } else if (ChatLanguage.fold(text)
                .matches("(?:(?:gui lai|xem lai|xem) )?anh (?:do|vua gui|gan nhat|moi nhat)[.!?]*")) {
            notes.latestPhoto(ctx.user().getId()).ifPresentOrElse(
                    n -> {
                        out.focusNotes(List.of(n.id()));
                        out.sendPhoto(n, "📸 Ảnh đã lưu gần nhất #" + n.id());
                    },
                    () -> reply.send(ReplyBuilder.text("Mình chưa lưu ảnh nào của bạn. Bạn gửi lại ảnh nhé.")));
        } else {
            AppUser user = ctx.user();
            switch (ChatIntent.detect(text)) {
                case SAVE -> reply.send(assistant.saveText(user, text, out));
                case NOTES -> assistant.list(user, out, 0);
                case SCHEDULE -> listReminders(user, out, 0);
                case IGNORE -> reply.send(ReplyBuilder.text("Mình không tạo hay thay đổi gì. Bạn có thể xem lại bằng /list hoặc /ghichu."));
                case ASK -> {
                    if (!answerSchedule(ctx, text, reply) && !assistant.answer(user, text, out)
                            && !understoodLate(ctx, msg, reply, out, text, depth)) {
                        feedback.record(user.getId(),today(user),ConversationFeedbackService.Reason.UNCLEAR);
                        reply.send(coach.offer(user.getId(), ctx.account().getId(), text, choicePromptService.unsure(ctx.account().getId(), text, true,
                                ReplyBuilder.text("🤔 Mình không thấy bạn lưu thông tin này. Bạn có thể nhắn “lưu lại …” kèm nội dung."))));
                    }
                }
                case REMIND -> createReminder(ctx, text, reply,linkedDebt.orElse(null));
                case TRY_TIME -> {
                    var parsed = parser.parse(ChatLanguage.reminder(text), time.nowIn(user.zone()));
                    if (understoodLate(ctx, msg, reply, out, text, depth)) return;
                    if (parsed.ok() || parsed.error() == ParseResult.Error.PAST) {
                        reply.send(choicePromptService.propose(ctx, text, parsed));
                    } else if (!assistant.answer(user, text, out)) {
                        feedback.record(user.getId(),today(user),ConversationFeedbackService.Reason.UNCLEAR);
                        reply.send(coach.offer(user.getId(), ctx.account().getId(), text, choicePromptService.unsure(ctx.account().getId(), text, false, ReplyBuilder.noTime())));
                    }
                }
            }
        }
    }

    private void listReminders(AppUser user, AssistantService.Out out, int offset) {
        ReplyBuilder.list(reminders.upcoming(user.getId()), user.zone(), today(user), offset).forEach(out::send);
    }

    private void handleButton(UserContext ctx, IncomingMessage msg, ChannelAdapter adapter) {
        Long account = ctx.account().getId();
        String data = msg.callbackData() == null ? "" : msg.callbackData();
        if (data.startsWith("spend:") || data.startsWith("batch:")) {
            String result = msg.privateChat() ? spending.confirm(ctx.user().getId(), account, data)
                    : "Chỉ xác nhận trong chat riêng.";
            if (msg.privateChat()) conversationMemoryService.touchedBatch(ctx.user().getId(), account, result);
            adapter.acknowledge(msg, result, result);
            return;
        }
        if (data.startsWith("opt:")) {
            String chosen = msg.privateChat() ? choicePromptService.option(account, data) : null;
            if (chosen == null) {
                adapter.acknowledge(msg, "Lựa chọn này đã hết hạn. Bạn nhắn lại nhé.", null);
                return;
            }
            adapter.acknowledgeTap(msg);
            var typed = IncomingMessage.text(msg.channel(), msg.externalUserId(), msg.externalChatId(), true, msg.displayName(), chosen)
                    .withSourceId(msg.callbackId() == null ? data : msg.callbackId());
            understand(ctx, typed, new Reply(sender, adapter, msg.externalChatId(), account), out(adapter, msg.externalChatId(), account), chosen);
            return;
        }
        spending.clear(account);
        if (data.startsWith("teach:")) {
            String result = msg.privateChat() ? coach.start(ctx.user().getId(), account, data)
                    : "Chỉ dạy bot trong chat riêng.";
            adapter.acknowledge(msg, result, result);
            return;
        }
        if (data.startsWith("share:")) {
            String result = !msg.privateChat() ? "Chỉ gửi câu trong chat riêng."
                    : coach.unclear(ctx.user().getId(), account, data).map(p -> shared.send(ctx.user().getId(), p)).orElse("Nút đã hết hạn. Nhắn lại câu đó rồi bấm gửi nhé.");
            adapter.acknowledge(msg, result, result);
            return;
        }
        if (data.startsWith("learn:")) {
            String result = msg.privateChat() ? coach.press(ctx.user().getId(), account, data)
                    : "Chỉ dạy bot trong chat riêng.";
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
        var item = ItemActions.ACTION.matcher(data);
        var more = ItemActions.MORE.matcher(data);
        if (msg.privateChat() && (item.matches() || more.matches())) {
            adapter.acknowledgeTap(msg);
            var out = out(adapter, msg.externalChatId(), account);
            if (item.matches()) {
                out.send(edits.selectItem(ctx.user(), account, item.group(1).equals("reminder"),
                        Long.parseLong(item.group(3)), item.group(2).equals("delete")));
            } else {
                edits.clear(account);
                int offset = Integer.parseInt(more.group(2));
                if (more.group(1).equals("note")) assistant.list(ctx.user(), out, offset);
                else listReminders(ctx.user(), out, offset);
            }
            return;
        }
        if (msg.callbackData() != null && msg.callbackData().startsWith(ItemEditText.DELETE_BUTTON)) {
            String result = msg.privateChat() ? edits.pressDelete(ctx.user(), account, msg.callbackData())
                    : "Chỉ xác nhận xóa trong chat riêng.";
            adapter.acknowledge(msg, result, result);
            return;
        }
        edits.clear(account);
        callbacks.handle(msg, adapter, ctx.user());
    }


    private boolean answerSchedule(UserContext ctx, String text, Reply reply) {
        AppUser user = ctx.user();
        String f = ChatLanguage.fold(ChatLanguage.reminder(text)).replaceAll("[?!.]+$", "");
        Matcher day = Pattern.compile("^(?:xem )?(?:lich )?(hom nay|ngay mai|mai|ngay kia|mot)(?: (.+))?$").matcher(f);
        if (!day.matches()) return false;
        LocalDate date = today(user).plusDays(switch (day.group(1)) {
            case "hom nay" -> 0;
            case "mai", "ngay mai" -> 1;
            default -> 2;
        });
        String topic = day.group(2) == null ? "" : day.group(2)
                .replaceAll("\\b(?:minh|toi|tui|co|lich|viec|gi|j|nao|khong|ko|k|may gio|may h|luc|nhi|phai|lam)\\b", "")
                .replaceAll("\\s+", " ").strip();
        StringBuilder result = new StringBuilder("📅 Lịch nhắc ngày " + date.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        int count = 0;
        for (Reminder item : reminders.upcoming(user.getId())) {
            LocalDateTime when = LocalDateTime.ofInstant(item.getEventAt(), user.zone());
            if (when.toLocalDate().isBefore(date) && item.recurrenceRule() != null) {
                when = item.recurrenceRule().nextAfter(date.atStartOfDay().minusMinutes(1));
            }
            if (date.equals(when.toLocalDate()) && ChatLanguage.fold(item.getContent()).contains(topic)) {
                reply.send(ItemActions.reminder((count == 0 ? result + "\n" : "")
                        + VnFormat.time(when.toLocalTime()) + " — " + item.getContent()
                        + (item.isRecurring() ? " · " + item.recurrenceRule().describe() : ""), item.getId()));
                if (++count == 20) break;
            }
        }
        if (count == 0 && !topic.isEmpty() && !f.matches(".*\\b(?:lich|may gio|may h|co .+ (?:khong|ko|k))\\b.*")) return false;
        if (count == 0) reply.send(ReplyBuilder.text(result + "\nChưa có lời nhắc nào."));
        conversationMemoryService.topic(ctx.account().getId(), "A", date.toString());
        return true;
    }

    // ------------------------------------------------------------------ lệnh

    private void handleCommand(UserContext ctx, String text, Reply reply, IncomingMessage msg, AssistantService.Out out) {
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
            case "list", "ds", "danhsach" -> listReminders(user, out, 0);
            case "xoa", "del", "delete" -> delete(ctx, arg, reply);
            case "sua", "edit" -> edit(user, arg, reply);
            case "caidat", "settings" -> reply.send(ReplyBuilder.settings(user, ctx.personal(), time.now()));
            case "tomtat" -> digest(user, arg, reply);
            case "bantin" -> {
                briefing(user, arg, reply);
                ChatInputParser.clock(arg.strip().split("\\s+")[0]).ifPresent(t -> conversationMemoryService.topic(ctx.account().getId(), "G", t.toString()));
            }
            case "yenlang" -> quiet(user, arg, reply);
            case "cuatoi", "viec" -> reply.send(TeamReplyBuilder.myTasks(team.openTasksOf(user.getId()), user.zone(),
                    today(user), time.now()));
            case "xong", "done" -> completeTask(ctx, arg, reply, msg);
            case "lienket", "link" -> link(ctx, arg, reply);
            case "dangnhap", "login", "web", "app", "dashboard" -> reply.send(OutgoingMessage.login(webAuth.createLoginLink(user.getId())));
            case "ghi", "luu", "note" -> reply.send(assistant.saveText(user, arg, out));
            case "ghichu", "notes" -> assistant.list(user, out, 0);
            case "xoaghichu" -> reply.send(edits.askNote(user, ctx.account().getId(), arg));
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

    @Override
    public boolean answerSpoken(IncomingMessage msg,String raw) {
        if (!EverydayText.readOnly(raw)) return false;
        String text = raw.strip().replaceFirst("[.!?]+$","");
        ChannelAdapter adapter = channels.get(msg.channel()).orElseThrow();
        UserContext ctx = users.resolve(msg);
        Reply reply = new Reply(sender,adapter,msg.externalChatId(),ctx.account().getId());
        reply.send(ReplyBuilder.text("🎙️ " + text));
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
            return ReplyBuilder.text("Không thể tạo bản nháp từ nội dung trống, quá dài hoặc nhạy cảm. Chưa lưu.");
        String heard = voice ? moneyPhraseTranslator.heardAs(text,today(user)) : text;
        if (voice && EverydayText.notMine(heard)) return ReplyBuilder.text("🎙️ " + text + "\nCâu này có vẻ không phải khoản bạn vừa thu hay chi nên chưa ghi.");
        var money = spending.mediaPreview(user,account,heard,voice,direction);
        if (money.isPresent()) {
            var draft = money.get();
            return new OutgoingMessage((voice ? "🎙️ " + text + "\n" : "🧾 ") + draft.text(),draft.buttons());
        }
        if (voice) {
            // Lịch lặp, nhắc trước hoặc chưa nói giờ: đọc lại và chờ người dùng đồng ý
            var parsed = parser.parse(ChatLanguage.reminder(heard),time.nowIn(user.zone()));
            boolean asked = ChatLanguage.fold(heard).matches("^(?:nhac|dat lich|hen gio) .*");
            if (parsed.ok() && !ChatLanguage.fold(heard).matches(".*\\b(?:huy|xoa|dung nhac|khong nhac|chua nhac)\\b.*") && !heard.contains("?") && !heard.contains("\n")
                    && ChatInputParser.notePrefix(heard).isEmpty() && (!asked || parsed.recurrence() != null || parsed.remindBefore() != null || parsed.timeDefaulted())) {
                var offer = choicePromptService.propose(user,account,heard,parsed).text();
                if (offer.contains("Nhắn “ừ”")) return ReplyBuilder.text("🎙️ " + text + "\n" + offer);
            }
            return ReplyBuilder.text("🎙️ " + text + "\n" + plans.voice(user,account,heard));
        }
        return ReplyBuilder.text("Chưa ghi. Cần một tổng tiền rõ ràng. Với ảnh chuyển khoản, gửi lại kèm /ocr thu hoặc /ocr chi."
                + (ChatLanguage.sensitive(text) ? "" : "\n" + text));
    }

    private void createReminder(UserContext ctx, String text, Reply reply) {
        createReminder(ctx,text,reply,null);
    }

    private void createReminder(UserContext ctx,String text,Reply reply,Long debtId) {
        AppUser user = ctx.user();
        ZoneId zone = user.zone();
        ParseResult parsed = parser.parse(ChatLanguage.reminder(text), time.nowIn(zone));
        if (parsed.error() == ParseResult.Error.INVALID) {
            reply.send(ReplyBuilder.invalidTime());
            return;
        }
        if (parsed.error() == ParseResult.Error.PAST) {
            reply.send(ReplyBuilder.past());
            return;
        }
        if (!parsed.ok()) {
            String task = parsed.content() == null ? "" : parsed.content().strip();
            if (ChatLanguage.fold(text).matches("^(?:nho )?nhac .*") && task.length() >= 3 && !text.endsWith("?")) {
                reply.send(choicePromptService.askTime(ctx, task));
            } else reply.send(ReplyBuilder.noTime());
            return;
        }
        // Còn sót cụm chỉ thời gian trong nội dung nghĩa là mình hiểu thiếu: hỏi lại, không đặt lịch sai.
        var missed = TimeWords.leftover(parsed.content() == null ? "" : parsed.content());
        if (missed.isPresent()) {
            reply.send(ReplyBuilder.text("Mình chưa chắc phần “" + missed.get() + "” nên chưa đặt lịch. Bạn viết rõ ngày giờ giúp mình, ví dụ “nhắc mình 20/12 7h30 đi khám”."));
            return;
        }
        saveReminder(ctx,parsed,text,reply,debtId);
    }

    private void saveReminder(UserContext ctx,ParseResult parsed,String text,Reply reply,Long debtId) {
        AppUser user = ctx.user();
        ZoneId zone = user.zone();
        String conflict = plans.conflict(user,parsed.eventAt());
        CreateOutcome outcome = reminders.create(ctx, parsed, text,debtId);
        switch (outcome) {
            case CreateOutcome.LimitReached l -> reply.send(ReplyBuilder.limit(l.reason()));
            case CreateOutcome.Created c -> {
                edits.reminder(ctx.account().getId(), c.reminder().getId());
                conversationMemoryService.touchedReminder(ctx.account().getId(), c.reminder().getId());
                String lunar = TimeWords.lunarNote(text, today(user)).map(n -> "\n" + n).orElse("");
                int index = indexOf(user.getId(), c.reminder().getId());
                var message = ReplyBuilder.created(c.reminder(), index, parsed.timeDefaulted(), c.fireAdjusted(), zone, today(user));
                reply.send(new OutgoingMessage(message.text()+lunar+conflict,message.buttons()));
            }
        }
    }

    private void delete(UserContext ctx, String arg, Reply reply) {
        List<Integer> nums = numbers(arg);
        if (nums.isEmpty() || !arg.matches("\\d{1,4}(?:[\\s,]+\\d{1,4})*")) {
            reply.send(ReplyBuilder.text("Gõ /xoa kèm số thứ tự trong /list, ví dụ: /xoa 2 (xóa nhiều: /xoa 1 3)"));
            return;
        }
        reply.send(edits.askReminders(ctx.user(), ctx.account().getId(), nums));
    }

    private void edit(AppUser user, String arg, Reply reply) {
        String[] p = arg.split("\\s+", 2);
        if (p.length < 2 || !p[0].matches("\\d{1,4}")) {
            reply.send(ReplyBuilder.text("Gõ /sua <số thứ tự> <thời gian mới>, ví dụ: /sua 2 9h hoặc /sua 2 thứ 6 14h nộp báo cáo"));
            return;
        }
        int index = Integer.parseInt(p[0]);
        ZoneId zone = user.zone();
        ParseResult parsed = parser.parse(p[1], time.nowIn(zone));
        if (!parsed.ok()) {
            reply.send(parsed.error() == ParseResult.Error.PAST ? ReplyBuilder.past() : ReplyBuilder.noTime());
            return;
        }
        Optional<Reminder> r = reminders.edit(user, index, parsed);
        if (r.isEmpty()) {
            reply.send(ReplyBuilder.text("Không có việc số " + index + ". Xem số thứ tự bằng /list"));
            return;
        }
        Reminder x = r.get();
        reply.send(ItemActions.reminder("✏️ Đã sửa: " + x.getContent() + "\n⏰ "
                + VnFormat.when(LocalDateTime.ofInstant(x.getEventAt(), zone), today(user))
                + plans.conflict(user,LocalDateTime.ofInstant(x.getEventAt(),zone),x.getId()), x.getId()));
    }

    private void briefing(AppUser user, String arg, Reply reply) {
        if (isOff(arg)) {
            users.updateBriefing(user.getId(), null, null);
            reply.send(ReplyBuilder.text("Đã tắt bản tin cá nhân. Áp dụng lại cài đặt /tomtat."));
            return;
        }
        String[] times = arg.strip().split("\\s+");
        if (times.length == 2) {
            LocalTime morning = ChatInputParser.clock(times[0]).orElse(null);
            LocalTime evening = times[1].equals("giu") ? Optional.ofNullable(user.getBriefingEvening()).orElse(LocalTime.of(21, 0))
                    : ChatInputParser.clock(times[1]).orElse(null);
            if (morning != null && morning.isBefore(LocalTime.NOON)
                    && evening != null && !evening.isBefore(LocalTime.NOON)) {
                users.updateBriefing(user.getId(), morning, evening);
                reply.send(ReplyBuilder.text("Đã bật bản tin cá nhân lúc " + morning + " và " + evening
                        + " thay cho /tomtat. Tắt bằng /bantin tat."));
                return;
            }
        }
        String state = user.getBriefingMorning() == null ? "đang tắt"
                : user.getBriefingMorning() + " và " + user.getBriefingEvening();
        reply.send(ReplyBuilder.text("Bản tin cá nhân " + state
                + ". Dùng /bantin 07:00 21:00 (sáng trước 12h, tối từ 12h) hoặc /bantin tat."));
    }

    private void digest(AppUser user, String arg, Reply reply) {
        if (user.getBriefingMorning() != null) {
            reply.send(ReplyBuilder.text("Bạn đang dùng bản tin cá nhân. Gõ /bantin để xem giờ hoặc /bantin tat để dùng lại /tomtat."));
            return;
        }
        if (isOff(arg)) {
            users.updateDigest(user.getId(), null);
            reply.send(ReplyBuilder.text("🔕 Đã tắt tóm tắt buổi sáng."));
            return;
        }
        Optional<LocalTime> t = ChatInputParser.clock(arg);
        if (t.isEmpty()) {
            reply.send(ReplyBuilder.text("Gõ /tomtat kèm giờ, ví dụ: /tomtat 06:30 — hoặc /tomtat tat để tắt."));
            return;
        }
        users.updateDigest(user.getId(), t.get());
        reply.send(ReplyBuilder.text("☀️ Mỗi sáng lúc " + VnFormat.time(t.get()) + " mình sẽ gửi danh sách việc trong ngày."));
    }

    private void quiet(AppUser user, String arg, Reply reply) {
        if (isOff(arg)) {
            users.updateQuiet(user.getId(), null, null);
            reply.send(ReplyBuilder.text("🔔 Đã tắt giờ yên lặng."));
            return;
        }
        Matcher m = RANGE.matcher(arg.toLowerCase(Locale.ROOT));
        Optional<LocalTime> from = m.matches() ? ChatInputParser.clock(m.group(1)) : Optional.empty();
        Optional<LocalTime> to = m.matches() ? ChatInputParser.clock(m.group(2)) : Optional.empty();
        if (from.isEmpty() || to.isEmpty() || from.get().equals(to.get())) {
            reply.send(ReplyBuilder.text("Gõ /yenlang <từ>-<đến>, ví dụ: /yenlang 23:00-06:00 — hoặc /yenlang tat để tắt."));
            return;
        }
        users.updateQuiet(user.getId(), from.get(), to.get());
        reply.send(ReplyBuilder.text("🌙 Từ " + VnFormat.time(from.get()) + " đến " + VnFormat.time(to.get())
                + " mình sẽ không nhắc; nhắc rơi vào giờ này sẽ được dời tới " + VnFormat.time(to.get()) + "."));
    }

    private void completeTask(UserContext ctx, String arg, Reply reply, IncomingMessage msg) {
        String num = arg.replace("#", "").strip();
        if (!num.matches("\\d{1,9}")) {
            reply.send(ReplyBuilder.text("Gõ /xong <số việc>, vd /xong 12. Xem số việc bằng /cuatoi"));
            return;
        }
        ChangeOutcome out = callbacks.completeTask(Long.parseLong(num), ctx.user(), msg);
        reply.send(ReplyBuilder.text(switch (out) {
            case ChangeOutcome.Ok ok -> "✅ Đã xong #" + num + ": " + ok.task().getTitle() + ". Mình đã báo cho nhóm!";
            case ChangeOutcome.NotFound n -> "Không có việc #" + num + ". Xem bằng /cuatoi";
            case ChangeOutcome.Forbidden f -> "Việc #" + num + " không phải của bạn.";
            case ChangeOutcome.AlreadyClosed c -> "Việc #" + num + " đã đóng rồi.";
        }));
    }

    private void link(UserContext ctx, String arg, Reply reply) {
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

    // ------------------------------------------------------------------ tiện ích

    private int indexOf(Long userId, Long reminderId) {
        List<Reminder> list = reminders.upcoming(userId);
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getId().equals(reminderId)) {
                return i + 1;
            }
        }
        return list.size();
    }

    private LocalDate today(AppUser user) {
        return time.nowIn(user.zone()).toLocalDate();
    }

    private static boolean isOff(String arg) {
        String a = arg.strip().toLowerCase(Locale.ROOT);
        return a.equals("tat") || a.equals("tắt") || a.equals("off");
    }



    private static List<Integer> numbers(String s) {
        List<Integer> out = new ArrayList<>();
        for (String p : s.split("[\\s,]+")) {
            if (p.matches("\\d{1,4}") && !out.contains(Integer.parseInt(p))) {
                out.add(Integer.parseInt(p));
            }
        }
        return out;
    }

    /** Kênh trả lời cho trợ lý: gửi chữ (qua MessageSendingService) và gửi ảnh đã lưu. */
    private AssistantService.Out out(ChannelAdapter adapter, String chatId, Long accountId) {
        return new AssistantService.Out() {
            @Override
            public String scope() { return "chat-"+accountId; }
            @Override
            public void focusNotes(List<Long> ids) {
                conversationMemoryService.touchedNotes(accountId, ids);
                edits.notes(accountId, ids);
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
            public void sendPhoto(NoteService.NoteView n, String caption) {
                if (guard.chatLocked(accountId)) return;
                try {
                    String ref = adapter.channel().name().equals(n.mediaChannel()) ? n.mediaRef() : null;
                    adapter.sendPhoto(chatId, ref, n.hasBackup() ? notes.readBackup(n).orElse(null) : null,
                            ItemActions.note(caption, n.id()));
                } catch (RuntimeException e) {
                    log.warn("Gửi ảnh #{} thất bại: {}", n.id(), e.getMessage());
                    send(OutgoingMessage.of("Không gửi lại được ảnh #" + n.id() + " lúc này."));
                }
            }
        };
    }

    /** Gửi trả lời; lỗi gửi chỉ ghi log (không làm hỏng xử lý). */
    private record Reply(MessageSendingService sender, ChannelAdapter adapter, String chatId, Long accountId) {
        boolean send(OutgoingMessage m) {
            try {
                sender.send(adapter, chatId, accountId, m);
                return true;
            } catch (RuntimeException e) {
                log.warn("Gửi trả lời thất bại tới {} chat {}: {}", adapter.channel(), chatId, e.getMessage());
                return false;
            }
        }
    }
}
