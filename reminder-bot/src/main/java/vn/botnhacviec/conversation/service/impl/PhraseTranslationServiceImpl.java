package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.service.PhraseTranslationService;
import vn.botnhacviec.conversation.dto.EarlySentence;
import vn.botnhacviec.conversation.service.SmallTalkService;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.conversation.constants.EverydayPhrasePatterns;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.service.AgendaPhraseTranslator;
import vn.botnhacviec.conversation.service.ExpenseQuestionTranslator;
import vn.botnhacviec.conversation.service.MoneyPhraseTranslator;
import vn.botnhacviec.conversation.service.NotePhraseTranslator;
import vn.botnhacviec.conversation.service.ReminderPhraseTranslator;
import vn.botnhacviec.conversation.service.SettingPhraseTranslator;
import vn.botnhacviec.language.utils.TextNormalizer;

@Service
public class PhraseTranslationServiceImpl implements PhraseTranslationService {

    private final AgendaPhraseTranslator agendaPhraseTranslator;
    private final MoneyPhraseTranslator moneyPhraseTranslator;
    private final ExpenseQuestionTranslator expenseQuestionTranslator;
    private final NotePhraseTranslator notePhraseTranslator;
    private final ReminderPhraseTranslator reminderPhraseTranslator;
    private final SettingPhraseTranslator settingPhraseTranslator;
    private final SmallTalkService smallTalk;

    public PhraseTranslationServiceImpl(AgendaPhraseTranslator agendaPhraseTranslator,
            MoneyPhraseTranslator moneyPhraseTranslator, ExpenseQuestionTranslator expenseQuestionTranslator,
            NotePhraseTranslator notePhraseTranslator, ReminderPhraseTranslator reminderPhraseTranslator,
            SettingPhraseTranslator settingPhraseTranslator, SmallTalkService smallTalk) {
        this.agendaPhraseTranslator = agendaPhraseTranslator;
        this.moneyPhraseTranslator = moneyPhraseTranslator;
        this.expenseQuestionTranslator = expenseQuestionTranslator;
        this.notePhraseTranslator = notePhraseTranslator;
        this.reminderPhraseTranslator = reminderPhraseTranslator;
        this.settingPhraseTranslator = settingPhraseTranslator;
        this.smallTalk = smallTalk;
    }

    @Override
    public Decision<PhraseStep> translate(EarlySentence turn) {
        if (turn.step == null) turn.step = moneyPhraseTranslator.bought(turn.account, turn.s, turn.f);
        if (turn.step == null) turn.step = settingPhraseTranslator.settings(turn.f, turn.low);
        if (turn.step == null) turn.step = reminderPhraseTranslator.reminderEdits(turn.ctx, turn.account, turn.s, turn.f, turn.now, turn.question);
        if (turn.step == null) turn.step = moneyPhraseTranslator.moneyEdits(turn.user, turn.account, turn.s, turn.f, turn.now.toLocalDate(), turn.question);
        if (turn.step == null) turn.step = reminderPhraseTranslator.reminderCreation(turn.s, turn.f, turn.low, turn.now.toLocalDate());
        // "hôm nay âm lịch ngày mấy" có chữ "hôm nay… lịch" nên phải trả lời trước phần xem lịch
        if (turn.step == null && EverydayPhrasePatterns.AM.matcher(turn.f).matches()
                && smallTalk.clockQuestion(turn.f, turn.now, turn.user) != null) turn.step = PhraseStep.say(smallTalk.clockQuestion(turn.f,
                turn.now, turn.user));
        if (turn.step == null) turn.step = agendaPhraseTranslator.agenda(turn.user, turn.account, turn.s, turn.f, turn.low, turn.now);
        if (turn.step == null) turn.step = expenseQuestionTranslator.questions(turn.user, turn.account, turn.s, turn.f, turn.low, turn.now.toLocalDate());
        if (turn.step == null) turn.step = notePhraseTranslator.notebook(turn.uid, turn.s, turn.f, turn.low);
        if (turn.step == null) turn.step = moneyPhraseTranslator.money(turn.uid, turn.account, turn.s, turn.f, turn.low, turn.question, turn.now.toLocalDate());
        if (turn.step == null && !turn.text.equals(TextNormalizer.nfc(turn.raw).strip().replaceAll("\\s+", " "))) return Decision.of(PhraseStep.as(turn.text));
        return Decision.of(turn.step == null ? PhraseStep.NONE : turn.step);
    }
}
