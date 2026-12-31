package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.conversation.constants.ContextTalkConstants;
import vn.botnhacviec.conversation.constants.RecentKind;
import vn.botnhacviec.conversation.constants.TopicKind;
import vn.botnhacviec.conversation.dto.ChoiceOption;
import vn.botnhacviec.conversation.dto.WaitingReminder;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.ContextTalkService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.expense.dto.DebtInTalk;
import vn.botnhacviec.feature.constants.FeatureKind;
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

import java.util.regex.Matcher;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static vn.botnhacviec.conversation.constants.ContextTalkConstants.*;
import static vn.botnhacviec.conversation.constants.ContextTalkPatterns.*;

@Service
public class ContextTalkServiceImpl implements ContextTalkService {

    private final ContextGuesserService guesser;
    private final ConversationMemoryService memory;
    private final FeatureContextService features;
    private final ConversationFocusService focus;
    private final ChoicePromptService choices;

    public ContextTalkServiceImpl(ContextGuesserService guesser, ConversationMemoryService memory, FeatureContextService features,
            ConversationFocusService focus, ChoicePromptService choices) {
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
        if (SPACE.split(text.strip()).length < FEWEST_WORDS
                || WAITING_FOR_YES.stream().anyMatch(slot -> focus.get(account, slot, Object.class) != null)) return Optional.empty();
        var talking = features.current(account);
        // Tính năng chưa có trong bộ câu ngữ cảnh thì để chính nó lo
        if (talking.isPresent() && !ContextTalkConstants.LEARNED_FEATURES.contains(talking.get().kind())) return Optional.empty();
        var topic = memory.topic(account);
        return guesser.guess(text, state(account), topic != null && topic.kind().equals(TopicKind.BUDGET) ? topic.detail() : "");
    }

    private static boolean dreaming(String text) {
        return PhraseGuessPatterns.MAKE_BELIEVE.matcher(ChatLanguage.fold(text)).matches();
    }

    /** “Khoản khách sạn là 850k” khi đang nói chuyện tiền: phần lõi đã hiểu và chờ “đồng ý”. */
    private boolean understoodAlready(long account, String text) {
        var named = NAMED_FIX.matcher(ChatLanguage.fold(text));
        return named.matches() && named.group(1) == null && RecentKind.EXPENSE.equals(memory.recent(account).last());
    }

    private Optional<ContextGuess> reliable(long account, String text) {
        if (understoodAlready(account, text)) return Optional.empty();
        return guess(account, text).filter(g -> g.command() != null && g.sure() >= (g.gentle() ? FAIRLY : CERTAIN) && !dreaming(text))
                .filter(g -> !g.act().equals(ContextAct.PLACE_MOVE.key()) || !TalkWordsPatterns.ANOTHER_THING.matcher(text.strip()).matches());
    }

    @Override
    public String plain(long account, String text) {
        return reliable(account, text).filter(g -> !ASK_FIRST.contains(g.act())).map(ContextGuess::command).orElse(text);
    }

    @Override
    public boolean knows(long account, String text) {
        return !ChatLanguage.fold(plain(account, text)).equals(ChatLanguage.fold(text));
    }

    /** Vài câu nói tiếp mà phần lõi hay đọc nhầm thành việc khác. Câu gọn nào cũng được hỏi lại hoặc hoàn tác được. */
    private Optional<String> direct(long account, String text) {
        return Decision.firstOf(new DirectTalk(account, text), null,
                this::namedThing, this::reminderOrDebt, this::recentEntry);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class DirectTalk {
        private final long account;
        private final String text;
        private String said;
        private String last;
        private Matcher recalled;

        private DirectTalk(long account, String text) {
            this.account = account;
            this.text = text;
        }
    }

    /** Gọi đúng tên khoản, mã QR, chỗ để đồ. */
    private Decision<Optional<String>> namedThing(DirectTalk turn) {
        turn.said = ChatLanguage.fold(turn.text);
        turn.last = memory.recent(turn.account).last();
        var named = NAMED_FIX.matcher(turn.said);
        if (named.matches() && turn.said.length() == turn.text.length() && memory.recent(turn.account).entry() != null) {
            int name = named.group(1) == null ? 3 : 1;
            return Decision.of(Optional.of(NAMED_IS.formatted(turn.text.substring(named.start(name), named.end(name)), named.group(name + 1))));
        }
        var back = BACK_TO.matcher(turn.said);
        if (back.matches() && turn.said.length() == turn.text.length()
                && memory.recent(turn.account)
                .entry() != null) return Decision.of(Optional.of(NAMED_IS.formatted(turn.text.substring(back.start(1), back.end(1)),
                back.group(2))));
        var qr = QR_AMOUNT.matcher(turn.said);
        if (qr.matches() && features.current(turn.account).filter(f -> f.kind() == FeatureKind.TRANSFER_QR)
                .isPresent()) return Decision.of(Optional.of(QR_IS.formatted(qr.group(1))));
        if (features.current(turn.account).filter(f -> f.kind() == FeatureKind.KEEPING_PLACE).isPresent()) {
            var place = NOT_THERE.matcher(turn.text.strip());
            return Decision.of(place.matches() ? Optional.of(PLACED.formatted(place.group(1))) : Optional.empty());
        }
        var dropped = NAMED_DROP.matcher(turn.said);
        if (dropped.matches() && turn.said.length() == turn.text.length()
                && memory.recent(turn.account)
                .entry() != null) return Decision.of(Optional.of(NAMED_OFF.formatted(turn.text.substring(dropped.start(1),
                dropped.end(1)))));
        return Decision.next();
    }

    /** Đang nói về lịch hoặc khoản nợ. */
    private Decision<Optional<String>> reminderOrDebt(DirectTalk turn) {
        if (RecentKind.REMINDER.equals(turn.last)) return Decision.of(aboutReminder(turn.said, turn.text.strip()));
        turn.recalled = RECALLED.matcher(turn.said);
        if (RecentKind.DEBT.equals(turn.last)) return Decision.of(turn.recalled.matches()
                ? Optional.of(DEBT_IS.formatted(turn.recalled.group(1))) : SETTLED.matcher(turn.said).matches() ? Optional.of(DEBT_DONE)
                : Optional.empty());
        return Decision.next();
    }

    /** Đang nói về khoản vừa ghi. */
    private Decision<Optional<String>> recentEntry(DirectTalk turn) {
        if (!RecentKind.EXPENSE.equals(turn.last)) return Decision.of(Optional.empty());
        if (LIKE_YESTERDAY.matcher(turn.said).matches()) return Decision.of(Optional.of(REPEAT_YESTERDAY));
        if (AS_ALWAYS.matcher(turn.said).matches()) return Decision.of(Optional.of(REPEAT_USUAL));
        if (turn.recalled.matches()) return Decision.of(Optional.of(AMOUNT_IS.formatted(turn.recalled.group(1))));
        var added = ADDED_ON.matcher(turn.said);
        if (added.matches()) return Decision.of(Optional.of(ADD_IS.formatted(added.group(1) == null ? added.group(2) : added.group(1))));
        if (WAS_YESTERDAY.matcher(turn.said).matches() || YESTERDAY.matcher(turn.said).matches()) return Decision.of(Optional.of(DAY_BEFORE));
        if (NOT_PAID.matcher(turn.said).matches()) return Decision.of(Optional.of(DROP_ENTRY));
        var total = ALL_IN.matcher(turn.said);
        if (total.matches()) return Decision.of(Optional.of(AMOUNT_IS.formatted(total.group(1))));
        var received = RECEIVED.matcher(turn.said);
        if (received.matches() && RECEIVED_LESS.matcher(turn.said).matches()) return Decision.of(Optional.of(AMOUNT_IS.formatted(received.group(1))));
        var renamed = SAME_PRICE.matcher(turn.text.strip());
        return Decision.of(renamed.matches() ? Optional.of(NAME_IS.formatted(renamed.group(1))) : Optional.empty());
    }

    private static Optional<String> aboutReminder(String said, String text) {
        if (STOP_REMINDING.matcher(said).matches() || DROP_IT.matcher(said).matches() || DROP_RECENT.matcher(said).matches()
                || DROP_TO_REDO.matcher(said).matches()) return Optional.of(CANCEL_IT);
        var early = EARLY.matcher(said);
        if (early.matches()) return Optional.of(REMIND_EARLY.formatted(early.group(1) == null ? early.group(2) : early.group(1)));
        if (EVERY_WEEK.matcher(said).matches()) return Optional.of(WEEKLY);
        if (EVERY_DAY.matcher(said).matches()) return Optional.of(DAILY);
        var both = NEW_DAY_AND_TIME.matcher(said);
        if (both.matches() && said.length() == text.length()) return Optional.of(MOVE_TO_BOTH.formatted(text.substring(both.start(2),
                both.end(2)), text.substring(both.start(1), both.end(1))));
        var time = NEW_TIME.matcher(said);
        if (time.matches() && said.length() == text.length()) {
            int which = time.group(1) == null ? 2 : 1;
            return Optional.of(MOVE_TO.formatted(text.substring(time.start(which), time.end(which))));
        }
        if (KEEP_REMINDING.matcher(text).matches()) return Optional.of(KEEP_ON);
        var renamed = NEW_TASK_NAME.matcher(text);
        if (!renamed.matches()) renamed = SAME_TIME.matcher(text);
        return renamed.matches() ? Optional.of(NAME_IS.formatted(renamed.group(1))) : Optional.empty();
    }

    @Override
    public String correction(long account, String text) {
        if (understoodAlready(account, text) || TO_THE_MAKER.matcher(ChatLanguage.fold(text)).matches()) return text;
        var direct = direct(account, text);
        if (direct.isPresent()) return direct.get();
        // Riêng khoản nợ thì câu ngắn cũng nhận ra trước: phần lõi luôn hỏi lại trước khi sửa sổ nợ
        boolean wordy = SPACE.split(text.strip()).length >= WORDY;
        String said = ChatLanguage.fold(text);
        return reliable(account, text).filter(g -> !(DEBTS.contains(g.act()) ? HALF_PAID : NEW_ENTRY).matcher(said).matches())
                .filter(g -> (wordy || DEBTS.contains(g.act()) && !PLAIN_CORRECTION.matcher(ChatLanguage.fold(text)).lookingAt())
                && g.gentle() && g.sure() >= CERTAIN && CORRECTIONS.contains(g.act())).map(ContextGuess::command).orElse(text);
    }

    @Override
    public boolean moves(long account, String text, String content) {
        return !TASK_TO_MOVE.matcher(text).matches() && TalkWordsPatterns.MOVING.matcher(TextNormalizer.lower(content)).matches()
                && guess(account, text).filter(g -> g.act().equals(ContextAct.REMIND_MOVE.key()) && g.sure() >= FAIRLY).isPresent();
    }

    @Override
    public Optional<FeatureResult> correctionToConfirm(long account, String text) {
        var money = AMOUNT.matcher(text);
        if (money.find() && TalkWords.namesNoPurchase(money.replaceFirst(" "))) return suggest(account, text)
                .or(() -> Optional.of(FeatureResult.ask(WHICH_PURCHASE)));
        if (money.reset().find() && SOMEONE_ELSE.matcher(ChatLanguage.fold(text)).matches()) return Optional.of(FeatureResult.ask(WHICH_PURCHASE));
        var adjusted = guess(account, text).filter(g -> ADJUSTMENTS.contains(g.act()) && g.sure() >= FAIRLY);
        if (adjusted.isPresent()) return ask(account, text, adjusted);
        return FIXING.matcher(ChatLanguage.fold(text)).matches()
                ? ask(account, text, guess(account, text).filter(g -> g.act().equals(ContextAct.EXPENSE_EDIT.key()) && g.sure() >= FAIRLY))
                : Optional.empty();
    }

    @Override
    public Optional<FeatureResult> suggest(long account, String text) {
        return ask(account, text, guess(account, text).filter(g -> g.sure() >= LIKELY));
    }

    private Optional<FeatureResult> ask(long account, String text, Optional<ContextGuess> guess) {
        return guess.filter(g -> g.command() != null && !ChatLanguage.fold(g.command()).equals(ChatLanguage.fold(text)) && !dreaming(text))
                .map(g -> FeatureResult.of(SUGGESTED).say(choices.ask(account, PhraseGuessMessages.ASK_ONE.formatted(g.command()), null,
                        new ChoiceOption(PhraseGuessMessages.YES, g.command()),
                                new ChoiceOption(PhraseGuessMessages.NONE_OF_THESE, PhraseGuessMessages.STOP))));
    }

    @Override
    public boolean idle(long account, String text) {
        return guess(account, text).filter(g -> g.act().equals(ContextAct.NOTHING) && g.sure() >= CERTAIN).isPresent();
    }
}
