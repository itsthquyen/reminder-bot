package vn.botnhacviec.flashcard.service;

import vn.botnhacviec.flashcard.domain.Flashcard;
import vn.botnhacviec.flashcard.domain.FlashcardDeck;
import vn.botnhacviec.flashcard.dto.AddedCards;
import vn.botnhacviec.user.dto.UserContext;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/** Bộ thẻ và thẻ. */
public interface FlashcardService {

    /** Bộ dùng gần nhất đứng đầu. */
    List<FlashcardDeck> decks(long userId);

    Optional<FlashcardDeck> deck(long userId, String name);

    /** Tìm theo tên, chưa có thì tạo; bộ này thành bộ đang dùng. */
    FlashcardDeck useDeck(long userId, String name);

    /** Bộ đang dùng, chưa có bộ nào thì tạo bộ mặc định. */
    FlashcardDeck currentDeck(long userId);

    void changeDeck(FlashcardDeck deck, Consumer<FlashcardDeck> change);

    void deleteDeck(FlashcardDeck deck);

    List<Flashcard> cards(FlashcardDeck deck);

    /** Mọi thẻ, cũ trước mới sau. */
    List<Flashcard> cards(long userId);

    Optional<Flashcard> card(long userId, long id);

    AddedCards add(FlashcardDeck deck, List<Map.Entry<String, String>> pairs, LocalDate today);

    void change(Flashcard card, Consumer<Flashcard> change);

    void delete(Flashcard card);

    /** Đặt giờ nhắc ôn hằng ngày, thay giờ cũ. */
    boolean remindAt(UserContext context, LocalTime at);
}
