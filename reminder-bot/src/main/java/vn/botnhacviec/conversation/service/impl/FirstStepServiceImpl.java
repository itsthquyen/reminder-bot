package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.conversation.constants.ConversationMessages;
import vn.botnhacviec.conversation.constants.ConversationPatterns;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.dto.ReadingTurn;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.FirstStepService;
import vn.botnhacviec.conversation.service.MessageSendingService;
import vn.botnhacviec.conversation.service.PhotoRecallService;
import vn.botnhacviec.conversation.service.PhraseTeachingService;
import vn.botnhacviec.conversation.service.ReminderCommandService;
import vn.botnhacviec.conversation.service.ReminderDraftService;
import vn.botnhacviec.conversation.service.SharedPhraseService;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.conversation.service.TalkResetService;
import vn.botnhacviec.conversation.utils.ChatInputParser;
import vn.botnhacviec.daily.service.DailyInfoService;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.personalitem.service.PersonalItemConversationService;

import java.util.Optional;

@Service
public class FirstStepServiceImpl implements FirstStepService {

    private final ChannelRegistry channels;
    private final AssistantService assistant;
    private final ShownItemMemoryService shownItemMemoryService;
    private final ReminderDraftService plans;
    private final PhraseTeachingService coach;
    private final PersonalItemConversationService organizer;
    private final ExpenseConversationService spending;
    private final DailyInfoService dailyInfo;
    private final TalkResetService talkReset;
    private final PhotoRecallService photoRecall;
    private final SharedPhraseService shared;
    private final ConversationMemoryService conversationMemoryService;
    private final MessageSendingService sender;
    private final TimeProvider time;
    private final ReminderCommandService reminderCommandService;

    public FirstStepServiceImpl(ChannelRegistry channels, AssistantService assistant, ShownItemMemoryService shownItemMemoryService, ReminderDraftService plans,
            PhraseTeachingService coach, PersonalItemConversationService organizer, ExpenseConversationService spending, DailyInfoService dailyInfo,
            TalkResetService talkReset, PhotoRecallService photoRecall, SharedPhraseService shared, ConversationMemoryService conversationMemoryService,
            MessageSendingService sender, TimeProvider time, ReminderCommandService reminderCommandService) {
        this.channels = channels;
        this.assistant = assistant;
        this.shownItemMemoryService = shownItemMemoryService;
        this.plans = plans;
        this.coach = coach;
        this.organizer = organizer;
        this.spending = spending;
        this.dailyInfo = dailyInfo;
        this.talkReset = talkReset;
        this.photoRecall = photoRecall;
        this.shared = shared;
        this.conversationMemoryService = conversationMemoryService;
        this.sender = sender;
        this.time = time;
        this.reminderCommandService = reminderCommandService;
    }

    @Override
    public boolean handled(ReadingTurn t, String text) {
        String intent = ChatLanguage.fold(text);
        var note = ChatInputParser.notePrefix(text);
        return confirmsDraft(t, intent) || proposesReminder(t, text) || personalItem(t, text, intent, note.isPresent())
                || dailyInfo(t, text) || control(t, text, intent) || saveNote(t, note);
    }

    /** “Xác nhận”, “hủy” cho lời nhắc hoặc ghi chú vừa xem trước. */
    private boolean confirmsDraft(ReadingTurn t, String intent) {
        if (!ConversationPatterns.XAC_NHAN_GHI_CHU.matcher(intent).matches()) {
            plans.clear(t.account());
            return false;
        }
        var draft = plans.take(t.uid(), t.account());
        boolean confirmed = intent.startsWith(ConversationWords.XAC_NHAN);
        if (draft == null) {
            if (confirmed) t.say(ConversationMessages.KHONG_CO_BAN_NHAP_CON);
            return confirmed;
        }
        if (!confirmed) t.say(ConversationMessages.DA_HUY_BAN_NHAP_CHUA);
        else if ((draft.at() == null) != intent.equals(ConversationWords.XAC_NHAN_GHI_CHU)) t.say(ConversationMessages.KHONG_DUNG_LOAI_BAN_NHAP);
        else if (draft.at() == null) t.reply().send(assistant.saveText(t.user(), draft.content(), t.out()));
        else if (!draft.zone().equals(t.user().getTimezone()) || !draft.at().isAfter(time.nowIn(t.user().zone()))
                || draft.automatic() && !plans.stillFree(t.user(), draft.at())) t.say(ConversationMessages.GIO_DA_QUA_HOAC_LICH);
        else reminderCommandService.saveReminder(t.ctx(), new ParseResult(draft.at(), null, null, draft.content(), false, null), draft.content(), t.reply(), null);
        return true;
    }

    private boolean proposesReminder(ReadingTurn t, String text) {
        String proposal = plans.auto(t.user(), t.account(), text);
        if (proposal == null) return false;
        organizer.clear(t.account());
        spending.clear(t.account());
        shownItemMemoryService.clear(t.account());
        coach.clear(t.account());
        t.say(proposal);
        return true;
    }

    /** Dự án, thói quen, hóa đơn, danh bạ, bộ nhớ cá nhân. */
    private boolean personalItem(ReadingTurn t, String text, String intent, boolean note) {
        if (note && !ConversationPatterns.NHO_GIUP_TOI_HAY.matcher(intent).matches()) return false;
        var personal = organizer.handle(t.uid(), t.account(), t.msg().messageId(), text);
        if (personal == null) return false;
        if (ConversationMessages.CHUA_CO_NGAY_SINH_NHAT.equals(personal)) {
            // Ngày sinh có thể đang nằm trong ghi chú, ví dụ "vợ mình sinh ngày 8/3"
            var who = ConversationPatterns.SINH_NHAT_CUA_LA.matcher(ConversationPatterns.ROUTE_PATTERN_2.matcher(intent).replaceFirst(""));
            if (who.find() && assistant.search(t.user(), who.group(1) + " sinh", t.out())) return true;
        }
        spending.clear(t.account());
        coach.clear(t.account());
        shownItemMemoryService.clear(t.account());
        t.say(personal);
        return true;
    }

    private boolean dailyInfo(ReadingTurn t, String text) {
        var daily = dailyInfo.reply(t.uid(), t.user().zone(), text);
        if (daily.isEmpty()) return false;
        conversationMemoryService.touchedDaily(t.account(), text, daily.get());
        t.say(daily.get());
        return true;
    }

    /** Rút lại câu đã góp, quên ngữ cảnh, gọi lại ảnh, dạy cách nói. */
    private boolean control(ReadingTurn t, String text, String intent) {
        if (ConversationPatterns.XOA_RUT_LAI_THU.matcher(intent).matches()) {
            t.say(shared.withdraw(t.uid()));
            return true;
        }
        if (intent.equals(ConversationWords.QUEN_NGU_CANH)) {
            talkReset.forget(t.ctx());
            t.say(ConversationMessages.DA_QUEN_NGU_CANH_TAM);
            return true;
        }
        if (photoRecall.byOrder(t.ctx(), intent, t.out(), t.reply())) return true;
        if (!channels.get(t.msg().channel()).orElseThrow().supportsButtons() && !ConversationPatterns.ROUTE_PATTERN.matcher(text).matches()) sender.clearChoices(t.account());
        var training = coach.control(t.user(), t.account(), text);
        if (training.isEmpty()) return false;
        spending.clear(t.account());
        shownItemMemoryService.clear(t.account());
        t.reply().send(training.get());
        return true;
    }

    private boolean saveNote(ReadingTurn t, Optional<String> note) {
        if (note.isEmpty()) return false;
        organizer.clear(t.account());
        spending.clear(t.account());
        shownItemMemoryService.clear(t.account());
        t.reply().send(assistant.saveText(t.user(), note.get(), t.out()));
        return true;
    }
}
