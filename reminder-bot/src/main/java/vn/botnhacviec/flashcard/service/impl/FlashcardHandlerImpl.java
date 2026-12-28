package vn.botnhacviec.flashcard.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ItemWordPatterns;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.feature.service.WhenReader;
import vn.botnhacviec.flashcard.constants.FlashcardCodes;
import vn.botnhacviec.flashcard.constants.FlashcardConstants;
import vn.botnhacviec.flashcard.constants.FlashcardMessages;
import vn.botnhacviec.flashcard.constants.FlashcardWords;
import vn.botnhacviec.flashcard.domain.Flashcard;
import vn.botnhacviec.flashcard.domain.FlashcardDeck;
import vn.botnhacviec.flashcard.dto.ReviewSession;
import vn.botnhacviec.flashcard.service.FlashcardReportReader;
import vn.botnhacviec.flashcard.service.FlashcardService;
import vn.botnhacviec.flashcard.service.FlashcardSessionService;
import vn.botnhacviec.flashcard.utils.FlashcardView;

import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

import static vn.botnhacviec.flashcard.constants.FlashcardPatterns.*;

/** “Thêm từ: apple = quả táo”, “ôn bài”, “học bộ IELTS mỗi ngày 10 từ”. */
@Service
public class FlashcardHandlerImpl implements FeatureHandler {

    private final FlashcardService flashcards;
    private final FlashcardSessionService sessions;
    private final FlashcardReportReader reports;
    private final FeatureContextService contexts;
    private final WhenReader when;

    public FlashcardHandlerImpl(FlashcardService flashcards, FlashcardSessionService sessions, FlashcardReportReader reports,
            FeatureContextService contexts, WhenReader when) {
        this.flashcards = flashcards;
        this.sessions = sessions;
        this.reports = reports;
        this.contexts = contexts;
        this.when = when;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.FLASHCARD;
    }

    @Override
    public Optional<FeatureResult> press(FeatureMessage message, String data) {
        return sessions.press(message, data);
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        String said = message.folded();
        if (ADD.matcher(said).matches()) return add(message, pasted(message));
        Matcher deck = NEW_DECK.matcher(said);
        if (deck.matches()) {
            String name = message.original(deck, 1);
            flashcards.useDeck(message.userId(), name);
            return Optional.of(open(message, "", FeatureResult.of(FlashcardCodes.DECK_ADD).with(ResultFields.NAME, name)
                    .say(FlashcardMessages.DECK_CREATED.formatted(name))));
        }
        Matcher perDay = DECK_PER_DAY.matcher(said);
        if (perDay.matches()) return Optional.of(perDay(message, flashcards.useDeck(message.userId(), message.original(perDay, 1)), perDay.group(2)));
        if (DONE.matcher(said).matches()) {
            // Có thể người dùng đang báo xong một lời nhắc ôn bài, để phần nhắc việc trả lời
            contexts.open(message.accountId(), kind(), FlashcardConstants.DONE_STEP, "");
            return Optional.empty();
        }
        return remind(message).or(() -> sessions.start(message, false));
    }

    /** Dán nhiều dòng thì phải đọc câu gốc, vì câu đã chuẩn hóa không còn xuống dòng. */
    private static String pasted(FeatureMessage message) {
        Matcher lines = PASTED.matcher(message.raw());
        return message.raw().contains("\n") && lines.matches() ? lines.group(1) : null;
    }

    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        if (context.at(FlashcardConstants.DELETE_STEP)) {
            var answer = confirmDelete(message, context);
            if (answer.isPresent()) return answer;
        }
        return handle(message).or(() -> sessions.during(message, context)).or(() -> sessions.start(message, true)).or(() -> reports.answer(message))
                .or(() -> editCard(message, context)).or(() -> deck(message)).or(() -> settings(message)).or(() -> more(message));
    }

    private FeatureResult open(FeatureMessage message, String card, FeatureResult result) {
        contexts.open(message.accountId(), kind(), FlashcardConstants.ADDED_STEP, card);
        return result;
    }

    // ------------------------------------------------------------------ thêm thẻ

    private Optional<FeatureResult> add(FeatureMessage message, String many) {
        if (many != null) return add(message, FlashcardView.pairs(many));
        Matcher add = ADD.matcher(message.folded());
        if (!add.matches()) return Optional.empty();
        return add(message, FlashcardView.pairs(message.original(add, add.group(1) != null ? 1 : 2)));
    }

    private Optional<FeatureResult> more(FeatureMessage message) {
        if (message.raw().contains("\n")) {
            var pairs = FlashcardView.pairs(message.raw());
            if (pairs.size() > 1) return add(message, pairs);
        }
        Matcher more = MORE.matcher(message.folded());
        return more.matches() ? add(message, FlashcardView.pairs(message.original(more, 1))) : Optional.empty();
    }

    private Optional<FeatureResult> add(FeatureMessage message, List<Map.Entry<String, String>> pairs) {
        if (pairs.isEmpty()) return Optional.of(FeatureResult.ask(FlashcardMessages.HOW_TO_ADD));
        var deck = flashcards.currentDeck(message.userId());
        var result = flashcards.add(deck, pairs, message.today());
        String text = pairs.stream().map(p -> p.getKey() + " = " + p.getValue()).collect(Collectors.joining(","));
        if (result.full() && result.added()
                .isEmpty()) return Optional.of(FeatureResult.ask(FlashcardMessages.FULL.formatted(deck.getName(),
                FlashcardConstants.MAX_CARDS)));
        if (result.added().isEmpty()) {
            var known = result.known().getFirst();
            return Optional.of(open(message, known.getId().toString(), FeatureResult.of(FlashcardCodes.CARD_DUPLICATE)
                    .with(ResultFields.TEXT, text).say(FlashcardMessages.DUPLICATE.formatted(known.getFront(), deck.getName(),
                    known.getBack()))));
        }
        var last = result.added().getLast();
        String said = result.added().size() == 1 && result.known().isEmpty()
                ? FlashcardMessages.ADDED_ONE.formatted(deck.getName(), last.getFront(), last.getBack())
                : FlashcardMessages.ADDED_MANY.formatted(result.added().size(), deck.getName(), result.known().isEmpty() ? ""
                        : FlashcardMessages.SKIPPED_KNOWN.formatted(result.known().size()));
        return Optional.of(open(message, last.getId().toString(), FeatureResult.of(FlashcardCodes.CARD_ADD).with(ResultFields.TEXT, text).say(said)));
    }

    // ------------------------------------------------------------------ chỉnh thẻ

    /** Thẻ đang nói tới: thẻ vừa hỏi, hoặc thẻ vừa thêm, hoặc thẻ thêm sau cùng. */
    private Optional<Flashcard> talked(FeatureMessage message, FeatureContext context) {
        long id = context.at(FlashcardConstants.ASKED_STEP) ? ReviewSession.unpack(context.value()).cardId()
                : context.at(FlashcardConstants.ADDED_STEP) && !context.value().isEmpty() ? Long.parseLong(context.value()) : 0;
        return flashcards.card(message.userId(), id).or(() -> flashcards.cards(message.userId()).reversed().stream().findFirst());
    }

    private Optional<FeatureResult> editCard(FeatureMessage message, FeatureContext context) {
        String said = message.folded();
        var card = talked(message, context);
        if (card.isEmpty()) return Optional.empty();
        var c = card.get();
        Matcher edit = EDIT.matcher(said);
        if (edit.matches()) {
            var pairs = FlashcardView.pairs(message.original(edit, 1));
            if (pairs.isEmpty()) return Optional.empty();
            flashcards.change(c, x -> {
                x.setFront(pairs.getFirst().getKey());
                x.setBack(pairs.getFirst().getValue());
            });
            return Optional.of(FeatureResult.of(FlashcardCodes.CARD_EDIT).with(ResultFields.TEXT, FlashcardView.line(c))
                    .say(FlashcardMessages.CARD_EDITED.formatted(c.getFront(), c.getBack())));
        }
        Matcher meaning = EDIT_MEANING.matcher(said);
        if (meaning.matches()) {
            flashcards.change(c, x -> x.setBack(message.original(meaning, 1)));
            return Optional.of(FeatureResult.of(FlashcardCodes.CARD_EDIT).with(ResultFields.TEXT, FlashcardView.line(c))
                    .say(FlashcardMessages.CARD_EDITED.formatted(c.getFront(), c.getBack())));
        }
        if (DELETE.matcher(said).matches()) {
            flashcards.delete(c);
            return Optional.of(open(message, "", FeatureResult.of(FlashcardCodes.CARD_DELETE).say(FlashcardMessages.CARD_DELETED.formatted(c.getFront()))));
        }
        Matcher move = MOVE.matcher(said);
        if (move.matches()) {
            var deck = flashcards.useDeck(message.userId(), message.original(move, 1));
            flashcards.change(c, x -> x.setDeckId(deck.getId()));
            return Optional.of(FeatureResult.of(FlashcardCodes.CARD_MOVE).with(ResultFields.DECK, deck.getName())
                    .say(FlashcardMessages.CARD_MOVED.formatted(c.getFront(), deck.getName())));
        }
        Matcher example = EXAMPLE.matcher(said);
        if (example.matches()) {
            flashcards.change(c, x -> x.setExample(message.original(example, 1)));
            return Optional.of(FeatureResult.of(FlashcardCodes.CARD_SET).with(ResultFields.EXAMPLE, c.getExample())
                    .say(FlashcardMessages.EXAMPLE_SET.formatted(c.getFront(), c.getExample())));
        }
        return MEANING.matcher(said).matches() ? Optional.of(FeatureResult.of(FlashcardCodes.CARD_QUERY)
                .say(FlashcardMessages.CARD_MEANING.formatted(c.getFront(), c.getBack(), FlashcardView.example(c)))) : Optional.empty();
    }

    // ------------------------------------------------------------------ bộ thẻ

    private Optional<FeatureResult> deck(FeatureMessage message) {
        String said = message.folded();
        Matcher delete = DELETE_DECK.matcher(said);
        if (delete.matches()) return Optional.of(askDelete(message, message.original(delete, 1)));
        var deck = flashcards.currentDeck(message.userId());
        if (COUNT.matcher(said).matches()) {
            var cards = flashcards.cards(deck);
            long fresh = cards.stream().filter(Flashcard::isNew).count();
            return Optional.of(FeatureResult.of(FlashcardCodes.DECK_QUERY).with(ResultFields.FIELD, "count")
                    .say(FlashcardMessages.DECK_COUNT.formatted(deck.getName(), cards.size(), cards.size() - fresh, fresh)));
        }
        Matcher rename = RENAME.matcher(said);
        if (rename.matches()) {
            flashcards.changeDeck(deck, d -> d.setName(message.original(rename, 1)));
            return Optional.of(FeatureResult.of(FlashcardCodes.DECK_RENAME).with(ResultFields.NAME, deck.getName())
                    .say(FlashcardMessages.DECK_RENAMED.formatted(deck.getName())));
        }
        if (REVERSE.matcher(said).matches()) {
            flashcards.changeDeck(deck, d -> d.setReversed(true));
            return Optional.of(FeatureResult.of(FlashcardCodes.CARD_SET).with(ResultFields.REVERSE, true)
                    .say(FlashcardMessages.REVERSED.formatted(deck.getName())));
        }
        Matcher share = SHARE.matcher(said);
        if (share.matches()) {
            String person = message.original(share, 1);
            return Optional.of(FeatureResult.of(FlashcardCodes.DECK_SHARE).with(ResultFields.PERSON, person)
                    .say(FlashcardMessages.SHARE.formatted(deck.getName(), person, FlashcardView.lines(flashcards.cards(deck)))));
        }
        if (IMPORT.matcher(said).matches()) return Optional.of(FeatureResult.of(FlashcardCodes.CARD_IMPORT)
                .say(FlashcardMessages.IMPORT.formatted(FlashcardConstants.MAX_PASTED_LINES)));
        return EXPORT.matcher(said).matches() ? Optional.of(FeatureResult.of(FlashcardCodes.EXPORT).with(ResultFields.KIND, "flashcard")
                .say(FlashcardMessages.EXPORT.formatted(deck.getName(), FlashcardView.lines(flashcards.cards(deck))))) : Optional.empty();
    }

    private FeatureResult askDelete(FeatureMessage message, String name) {
        var deck = flashcards.deck(message.userId(), name);
        if (deck.isEmpty()) return FeatureResult.ask(FlashcardMessages.DECK_NONE.formatted(name));
        contexts.open(message.accountId(), kind(), FlashcardConstants.DELETE_STEP, deck.get().getName());
        return FeatureResult.ask(FlashcardMessages.ASK_DELETE.formatted(deck.get().getName(), flashcards.cards(deck.get()).size()));
    }

    private Optional<FeatureResult> confirmDelete(FeatureMessage message, FeatureContext context) {
        boolean yes = ItemWordPatterns.YES.matcher(message.folded()).matches();
        if (!yes && !ItemWordPatterns.NO.matcher(message.folded()).matches()) return Optional.empty();
        contexts.open(message.accountId(), kind(), FlashcardConstants.DONE_STEP, "");
        var deck = flashcards.deck(message.userId(), context.value());
        if (!yes || deck.isEmpty()) return Optional.of(FeatureResult.of(FlashcardCodes.NONE).say(FlashcardMessages.KEPT));
        flashcards.deleteDeck(deck.get());
        return Optional.of(FeatureResult.of(FlashcardCodes.DECK_DELETE).say(FlashcardMessages.DECK_DELETED.formatted(deck.get().getName())));
    }

    // ------------------------------------------------------------------ nhịp học

    private FeatureResult perDay(FeatureMessage message, FlashcardDeck deck, String cards) {
        int wanted = Math.clamp(Integer.parseInt(cards), 1, FlashcardConstants.MAX_NEW_PER_DAY);
        flashcards.changeDeck(deck, d -> d.setNewPerDay(wanted));
        contexts.open(message.accountId(), kind(), FlashcardConstants.DONE_STEP, "");
        return FeatureResult.of(FlashcardCodes.DECK_SET).with(ResultFields.NEW_PER_DAY, wanted)
                .say(FlashcardMessages.PER_DAY.formatted(deck.getName(), wanted));
    }

    private Optional<FeatureResult> settings(FeatureMessage message) {
        String said = message.folded();
        Matcher perDay = PER_DAY.matcher(said);
        if (perDay.matches()) return Optional.of(perDay(message, flashcards.currentDeck(message.userId()), perDay.group(1) != null
                ? perDay.group(1) : perDay.group(2)));
        boolean pause = PAUSE.matcher(said).matches();
        if (pause || RESUME.matcher(said).matches()) {
            var deck = flashcards.currentDeck(message.userId());
            flashcards.changeDeck(deck, d -> d.setPaused(pause));
            return Optional.of(FeatureResult.of(FlashcardCodes.DECK_SET).with(ResultFields.PAUSED, pause)
                    .say(pause ? FlashcardMessages.PAUSED.formatted(deck.getName())
                    : FlashcardMessages.RESUMED.formatted(deck.getName(), "")));
        }
        Matcher move = MOVE_REMIND.matcher(said);
        return move.matches() ? when.time(message.original(move, 1), message.now()).flatMap(t -> remindAt(message, t)) : Optional.empty();
    }

    private Optional<FeatureResult> remind(FeatureMessage message) {
        Matcher remind = REMIND.matcher(message.folded());
        // “Nhắc ôn bài” có thể là bài trên lớp; chỉ tính là thẻ khi đã có thẻ
        if (!remind.matches() || remind.group(2).equals(FlashcardWords.BAI) && flashcards.cards(message.userId()).isEmpty()) return Optional.empty();
        return when.time(message.original(remind, 1), message.now()).flatMap(t -> remindAt(message, t));
    }

    private Optional<FeatureResult> remindAt(FeatureMessage message, LocalTime at) {
        if (!flashcards.remindAt(message.context(), at)) return Optional.empty();
        contexts.open(message.accountId(), kind(), FlashcardConstants.DONE_STEP, "");
        return Optional.of(FeatureResult.of(FlashcardCodes.DECK_SET).with(ResultFields.REMIND, at)
                .say(FlashcardMessages.REMIND_ON.formatted(VnFormat.time(at))));
    }
}
