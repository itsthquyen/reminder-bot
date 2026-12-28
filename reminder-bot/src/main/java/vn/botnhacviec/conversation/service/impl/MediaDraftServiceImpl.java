package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.ConversationMessages;
import vn.botnhacviec.conversation.constants.ConversationPatterns;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.MediaDraftService;
import vn.botnhacviec.conversation.service.MoneyPhraseTranslator;
import vn.botnhacviec.conversation.service.ReminderCommandService;
import vn.botnhacviec.conversation.service.ReminderDraftService;
import vn.botnhacviec.conversation.utils.ChatInputParser;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.messaging.utils.ReplyBuilder;
import vn.botnhacviec.user.domain.AppUser;

@Service
public class MediaDraftServiceImpl implements MediaDraftService {

    private final MoneyPhraseTranslator moneyPhraseTranslator;
    private final ReminderCommandService reminderCommandService;
    private final ExpenseConversationService spending;
    private final VietnameseTimeParser parser;
    private final TimeProvider time;
    private final ChoicePromptService choicePromptService;
    private final ReminderDraftService plans;

    public MediaDraftServiceImpl(MoneyPhraseTranslator moneyPhraseTranslator, ReminderCommandService reminderCommandService,
            ExpenseConversationService spending,
                                 VietnameseTimeParser parser, TimeProvider time, ChoicePromptService choicePromptService, ReminderDraftService plans) {
        this.moneyPhraseTranslator = moneyPhraseTranslator;
        this.reminderCommandService = reminderCommandService;
        this.spending = spending;
        this.parser = parser;
        this.time = time;
        this.choicePromptService = choicePromptService;
        this.plans = plans;
    }

    @Override
    public OutgoingMessage recognized(AppUser user,long account,boolean voice,String raw,String direction) {
        String text = raw.strip();
        if (text.isBlank() || text.length() >= ConversationLimits.MAX_MEDIA_TEXT || voice && ChatLanguage.sensitive(text))
            return ReplyBuilder.text(ConversationMessages.KHONG_THE_TAO_BAN_NHAP);
        String heard = voice ? moneyPhraseTranslator.heardAs(text,reminderCommandService.today(user)) : text;
        if (voice && EverydayText.notMine(heard)) return ReplyBuilder.text(ConversationMessages.CAU_NAY_CO_VE_KHONG.formatted(text));
        var money = spending.mediaPreview(user,account,heard,voice,direction);
        if (money.isPresent()) {
            var draft = money.get();
            return new OutgoingMessage((voice ? ConversationMessages.RECOGNIZED_TEXT.formatted(text)
                    : ConversationMessages.RECOGNIZED_TEXT_2) + draft.text(),draft.buttons());
        }
        if (voice) {
            // Lịch lặp, nhắc trước hoặc chưa nói giờ: đọc lại và chờ người dùng đồng ý
            var parsed = parser.parse(ChatLanguage.reminder(heard),time.nowIn(user.zone()));
            boolean asked = ConversationPatterns.NHAC_DAT_LICH_HEN.matcher(ChatLanguage.fold(heard)).matches();
            if (parsed.ok() && !ConversationPatterns.HUY_XOA_DUNG_NHAC.matcher(ChatLanguage.fold(heard)).matches() && !heard.contains("?")
                    && !heard.contains("\n")
                    && ChatInputParser.notePrefix(heard).isEmpty()
                            && (!asked || parsed.recurrence() != null || parsed.remindBefore() != null || parsed.timeDefaulted())) {
                var offer = choicePromptService.propose(user,account,heard,parsed).text();
                if (offer.contains(ConversationMessages.NHAN)) return ReplyBuilder.text(ConversationMessages.RECOGNIZED_TEXT_3.formatted(text, offer));
            }
            return ReplyBuilder.text(ConversationMessages.RECOGNIZED_TEXT_3.formatted(text, plans.voice(user,account,heard)));
        }
        return ReplyBuilder.text(ConversationMessages.CHUA_GHI_CAN_MOT_TONG.formatted((ChatLanguage.sensitive(text) ? "" : "\n" + text)));
    }
}
