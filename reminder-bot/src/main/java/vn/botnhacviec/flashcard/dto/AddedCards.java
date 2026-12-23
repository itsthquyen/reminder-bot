package vn.botnhacviec.flashcard.dto;

import vn.botnhacviec.flashcard.domain.Flashcard;

import java.util.List;

/** Kết quả thêm thẻ: thẻ mới và thẻ vốn đã có. */
public record AddedCards(List<Flashcard> added, List<Flashcard> known, boolean full) {
}
