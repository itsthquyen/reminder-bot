package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.constants.ContextTalkConstants;
import vn.botnhacviec.conversation.constants.RecentKind;
import vn.botnhacviec.conversation.constants.TopicKind;
import vn.botnhacviec.conversation.dto.ChoiceOption;
import vn.botnhacviec.conversation.dto.WaitingReminder;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.ContextTalkService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.expense.dto.DebtInTalk;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.focus.constants.FocusSlot;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.language.constants.TalkWordsPatterns;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TalkWords;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.phraseguess.constants.ContextAct;
import vn.botnhacviec.phraseguess.constants.PhraseGuessMessages;
import vn.botnhacviec.phraseguess.constants.PhraseGuessPatterns;
import vn.botnhacviec.phraseguess.dto.ContextGuess;
import vn.botnhacviec.phraseguess.service.ContextGuesserService;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static vn.botnhacviec.conversation.constants.ContextTalkConstants.*;

@Service
public class ContextTalkServiceImpl implements ContextTalkService {

    private final ContextGuesserService guesser;
    private final ConversationMemoryService memory;
    private final FeatureContextService features;
    private final ConversationFocusService focus;
    private final ChoicePromptService choices;

    public ContextTalkServiceImpl(ContextGuesserService guesser, ConversationMemoryService memory, FeatureContextService features, ConversationFocusService focus, ChoicePromptService choices) {
        this.guesser = guesser;
        this.memory = memory;
        this.features = features;
        this.focus = focus;
        this.choices = choices;
    }

    @Override
    public List<String> state(long account) {
        var state = new ArrayList<String>();
        String last = memory.recent(account).last();
        if (last != null && !last.isEmpty()) state.add(LAST + last);
        // Chuyện nói trước đó vẫn còn nhớ, dù vừa rẽ sang chuyện khác
        var recent = memory.recent(account);
        if (recent.reminder() != null && !RecentKind.REMINDER.equals(last) && !RecentKind.FIRED_REMINDER.equals(last)) state.add(HAD + RecentKind.REMINDER);
        if (recent.entry() != null && !RecentKind.EXPENSE.equals(last)) state.add(HAD + RecentKind.EXPENSE);
        var debt = focus.get(account, FocusSlot.DEBT_TALK, DebtInTalk.class);
        // “Trả rồi” là ai trả ai thì phải biết chiều nợ
        if (debt != null) state.add(debt.receivable() ? OWED_TO_ME : I_OWE);
        if (debt != null && !RecentKind.DEBT.equals(last)) state.add(HAD + RecentKind.DEBT);
        var topic = memory.topic(account);
        if (topic != null) state.add(TOPIC + topic.kind());
        features.current(account).ifPresent(f -> state.add(TALK + f.kind().key()));
        if (focus.get(account, FocusSlot.WAITING_FOR_TIME, WaitingReminder.class) != null) state.add(WAITING);
        return state;
    }

    private Optional<ContextGuess> guess(long account, String text) {
        // Đang chờ “đồng ý” hay “hủy” thì câu trả lời thuộc về lời xác nhận đó. Câu một, hai chữ thì phần lõi đã hiểu
        if (SPACE.split(text.strip()).length < FEWEST_WORDS || WAITING_FOR_YES.stream().anyMatch(slot -> focus.get(account, slot, Object.class) != null)) return Optional.empty();
        var talking = features.current(account);
        // Tính năng chưa có trong bộ câu ngữ cảnh thì để chính nó lo
        if (talking.isPresent() && !ContextTalkConstants.LEARNED_FEATURES.contains(talking.get().kind())) return Optional.empty();
        var topic = memory.topic(account);
        return guesser.guess(text, state(account), topic != null && topic.kind().equals(TopicKind.BUDGET) ? topic.detail() : "");
    }

    private static boolean dreaming(String text) {
        return PhraseGuessPatterns.MAKE_BELIEVE.matcher(ChatLanguage.fold(text)).matches();
    }

    private Optional<ContextGuess> reliable(long account, String text) {
        return guess(account, text).filter(g -> g.command() != null && g.sure() >= (g.gentle() ? FAIRLY : CERTAIN) && !dreaming(text));
    }

    @Override
    public String plain(long account, String text) {
        return reliable(account, text).filter(g -> !ASK_FIRST.contains(g.act())).map(ContextGuess::command).orElse(text);
    }

    @Override
    public boolean knows(long account, String text) {
        return !ChatLanguage.fold(plain(account, text)).equals(ChatLanguage.fold(text));
    }

    @Override
    public String correction(long account, String text) {
        // Riêng khoản nợ thì câu ngắn cũng nhận ra trước: phần lõi luôn hỏi lại trước khi sửa sổ nợ
        boolean wordy = SPACE.split(text.strip()).length >= WORDY;
        String said = ChatLanguage.fold(text);
        return reliable(account, text).filter(g -> !(DEBTS.contains(g.act()) ? HALF_PAID : NEW_ENTRY).matcher(said).matches()).filter(g -> (wordy || DEBTS.contains(g.act()) && !PLAIN_CORRECTION.matcher(ChatLanguage.fold(text)).lookingAt()) && g.gentle() && g.sure() >= CERTAIN && CORRECTIONS.contains(g.act())).map(ContextGuess::command).orElse(text);
    }

    @Override
    public boolean moves(long account, String text, String content) {
        return TalkWordsPatterns.MOVING.matcher(TextNormalizer.lower(content)).matches() && guess(account, text).filter(g -> g.act().equals(ContextAct.REMIND_MOVE.key()) && g.sure() >= FAIRLY).isPresent();
    }

    @Override
    public Optional<FeatureResult> correctionToConfirm(long account, String text) {
        var money = AMOUNT.matcher(text);
        if (money.find() && TalkWords.namesNoPurchase(money.replaceFirst(" "))) return suggest(account, text).or(() -> Optional.of(FeatureResult.ask(WHICH_PURCHASE)));
        if (money.reset().find() && SOMEONE_ELSE.matcher(ChatLanguage.fold(text)).matches()) return Optional.of(FeatureResult.ask(WHICH_PURCHASE));
        var adjusted = guess(account, text).filter(g -> ADJUSTMENTS.contains(g.act()) && g.sure() >= FAIRLY);
        if (adjusted.isPresent()) return ask(account, text, adjusted);
        return FIXING.matcher(ChatLanguage.fold(text)).matches() ? ask(account, text, guess(account, text).filter(g -> g.act().equals(ContextAct.EXPENSE_EDIT.key()) && g.sure() >= FAIRLY)) : Optional.empty();
    }

    @Override
    public Optional<FeatureResult> suggest(long account, String text) {
        return ask(account, text, guess(account, text).filter(g -> g.sure() >= LIKELY));
    }

    private Optional<FeatureResult> ask(long account, String text, Optional<ContextGuess> guess) {
        return guess.filter(g -> g.command() != null && !ChatLanguage.fold(g.command()).equals(ChatLanguage.fold(text)) && !dreaming(text))
                .map(g -> FeatureResult.of(SUGGESTED).say(choices.ask(account, PhraseGuessMessages.ASK_ONE.formatted(g.command()), null,
                        new ChoiceOption(PhraseGuessMessages.YES, g.command()), new ChoiceOption(PhraseGuessMessages.NONE_OF_THESE, PhraseGuessMessages.STOP))));
    }

    @Override
    public boolean idle(long account, String text) {
        return guess(account, text).filter(g -> g.act().equals(ContextAct.NOTHING) && g.sure() >= CERTAIN).isPresent();
    }
}
