package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.ConversationMessages;
import vn.botnhacviec.conversation.dto.ReadingTurn;
import vn.botnhacviec.conversation.service.ContextTalkService;
import vn.botnhacviec.conversation.service.FirstStepService;
import vn.botnhacviec.conversation.service.MoneyTurnService;
import vn.botnhacviec.conversation.service.PhraseTeachingService;
import vn.botnhacviec.conversation.service.PlainTalkService;
import vn.botnhacviec.conversation.service.SentenceAnswerService;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.conversation.service.ShownItemTurnService;
import vn.botnhacviec.expense.service.FinanceFocusService;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.language.utils.NaturalVietnamese;
import vn.botnhacviec.messaging.utils.ReplyBuilder;
import java.util.Optional;

@Service
public class SentenceAnswerServiceImpl implements SentenceAnswerService {

    private final FirstStepService firstSteps;
    private final ShownItemTurnService shownItems;
    private final ShownItemMemoryService shownItemMemoryService;
    private final MoneyTurnService moneyTurns;
    private final PlainTalkService plainTalk;
    private final PhraseTeachingService coach;
    private final FinanceFocusService financeFocusService;
    private final ContextTalkService contextTalk;

    public SentenceAnswerServiceImpl(FirstStepService firstSteps, ShownItemTurnService shownItems,
            ShownItemMemoryService shownItemMemoryService, MoneyTurnService moneyTurns, PlainTalkService plainTalk,
            PhraseTeachingService coach, FinanceFocusService financeFocusService, ContextTalkService contextTalk) {
        this.firstSteps = firstSteps;
        this.shownItems = shownItems;
        this.shownItemMemoryService = shownItemMemoryService;
        this.moneyTurns = moneyTurns;
        this.plainTalk = plainTalk;
        this.coach = coach;
        this.financeFocusService = financeFocusService;
        this.contextTalk = contextTalk;
    }

    /** Thứ tự ở đây là thứ tự ưu tiên: việc đang chờ xác nhận trước, câu chung chung sau cùng. */
    @Override
    public void answer(ReadingTurn t, String text) {
        if (firstSteps.handled(t, text) || shownItems.recallNote(t, text)) return;
        text = NaturalVietnamese.expand(text);
        if (shownItems.editsShownItem(t, text)) return;
        shownItemMemoryService.clear(t.account());
        if (moneyTurns.command(t, text)) return;
        if (t.ctx().isNew()) t.reply().send(ReplyBuilder.welcome(t.msg().displayName()));
        text = coach.expand(t.uid(), text).orElse(text);
        if (text.length() > ConversationLimits.MAX_INPUT) {
            t.say(ConversationMessages.CAU_SAU_KHI_AP_DUNG);
            return;
        }
        var linkedDebt = financeFocusService.debtForReminder(t.uid(), t.account(), text);
        if (plainTalk.reminds(t, text, linkedDebt)) return;
        var correction = t.depth() == 0 ? contextTalk.correctionToConfirm(t.account(), text) : Optional.<FeatureResult>empty();
        if (correction.isPresent()) {
            t.again().feature(t, correction.get());
            return;
        }
        if (!moneyTurns.money(t, text)) plainTalk.plainTalk(t, text, linkedDebt);
    }
}
