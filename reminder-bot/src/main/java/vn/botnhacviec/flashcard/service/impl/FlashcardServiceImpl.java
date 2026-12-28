package vn.botnhacviec.flashcard.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.flashcard.constants.FlashcardConstants;
import vn.botnhacviec.flashcard.constants.FlashcardMessages;
import vn.botnhacviec.flashcard.domain.Flashcard;
import vn.botnhacviec.flashcard.domain.FlashcardDeck;
import vn.botnhacviec.flashcard.domain.FlashcardSetting;
import vn.botnhacviec.flashcard.dto.AddedCards;
import vn.botnhacviec.flashcard.repository.FlashcardDeckRepository;
import vn.botnhacviec.flashcard.repository.FlashcardRepository;
import vn.botnhacviec.flashcard.repository.FlashcardSettingRepository;
import vn.botnhacviec.flashcard.service.FlashcardService;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.dto.UserContext;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

@Service
@Transactional
public class FlashcardServiceImpl implements FlashcardService {

    private final FlashcardDeckRepository decks;
    private final FlashcardRepository cards;
    private final FlashcardSettingRepository settings;
    private final ReminderService reminders;
    private final TimeProvider time;

    public FlashcardServiceImpl(FlashcardDeckRepository decks, FlashcardRepository cards, FlashcardSettingRepository settings,
            ReminderService reminders, TimeProvider time) {
        this.decks = decks;
        this.cards = cards;
        this.settings = settings;
        this.reminders = reminders;
        this.time = time;
    }

    /** Khác dấu là khác từ, nên chỉ bỏ qua hoa thường. */
    private static String key(String text) {
        return TextNormalizer.lower(TextNormalizer.nfc(text)).strip();
    }

    private static String cut(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FlashcardDeck> decks(long userId) {
        return decks.findByUserIdOrderByLastUsedAtDescIdDesc(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FlashcardDeck> deck(long userId, String name) {
        return decks(userId).stream().filter(d -> key(d.getName()).equals(key(name))).findFirst();
    }

    @Override
    public FlashcardDeck useDeck(long userId, String name) {
        long now = time.now().toEpochMilli();
        var deck = deck(userId, name).orElseGet(() -> new FlashcardDeck(userId, cut(name.strip(), FlashcardConstants.MAX_NAME), now));
        deck.setLastUsedAt(now);
        return decks.save(deck);
    }

    @Override
    public FlashcardDeck currentDeck(long userId) {
        var all = decks(userId);
        return all.isEmpty() ? useDeck(userId, FlashcardMessages.DEFAULT_DECK) : all.getFirst();
    }

    @Override
    public void changeDeck(FlashcardDeck deck, Consumer<FlashcardDeck> change) {
        change.accept(deck);
        decks.save(deck);
    }

    @Override
    public void deleteDeck(FlashcardDeck deck) {
        cards.deleteAll(cards(deck));
        decks.delete(deck);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Flashcard> cards(FlashcardDeck deck) {
        return cards.findByDeckIdOrderById(deck.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Flashcard> cards(long userId) {
        return cards.findByUserIdOrderById(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Flashcard> card(long userId, long id) {
        return cards.findById(id).filter(c -> c.getUserId() == userId);
    }

    @Override
    public AddedCards add(FlashcardDeck deck, List<Map.Entry<String, String>> pairs, LocalDate today) {
        var byFront = new HashMap<String, Flashcard>();
        cards(deck).forEach(c -> byFront.put(key(c.getFront()), c));
        var added = new ArrayList<Flashcard>();
        var known = new ArrayList<Flashcard>();
        for (var pair : pairs) {
            var same = byFront.get(key(pair.getKey()));
            if (same != null) {
                known.add(same);
                continue;
            }
            if (byFront.size() >= FlashcardConstants.MAX_CARDS) return new AddedCards(added, known, true);
            var card = cards.save(new Flashcard(deck.getUserId(), deck.getId(), cut(pair.getKey(), FlashcardConstants.MAX_FRONT),
                    cut(pair.getValue(), FlashcardConstants.MAX_BACK), today));
            byFront.put(key(card.getFront()), card);
            added.add(card);
        }
        return new AddedCards(added, known, false);
    }

    @Override
    public void change(Flashcard card, Consumer<Flashcard> change) {
        change.accept(card);
        cards.save(card);
    }

    @Override
    public void delete(Flashcard card) {
        cards.delete(card);
    }

    @Override
    public boolean remindAt(UserContext context, LocalTime at) {
        var setting = settings.findById(context.user().getId()).orElseGet(() -> new FlashcardSetting(context.user().getId()));
        if (setting.getReminderId() != null) reminders.act(context.user(), setting.getReminderId(), ReminderService.Action.CANCEL);
        var rule = Recurrence.dailyAt(List.of(at));
        var outcome = reminders.create(context, new ParseResult(rule.nextAfter(time.nowIn(context.user().zone())), rule, null,
                FlashcardMessages.REMIND_TEXT, false, null), FlashcardMessages.REMIND_TEXT);
        if (!(outcome instanceof ReminderService.CreateOutcome.Created created)) return false;
        setting.setReminderId(created.reminder().getId());
        settings.save(setting);
        return true;
    }
}
