package vn.botnhacviec.newswatch.utils;

import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.newswatch.constants.NewsWordPatterns;
import vn.botnhacviec.newswatch.dto.Story;

import java.util.List;
import java.util.regex.Pattern;

/** Từ khóa một người tự theo dõi. Khớp cả từ, không phân biệt chữ hoa; gõ có dấu thì phải đúng dấu: “Bỉ” không phải “bị”. */
public final class NewsWords {

    private final List<Pattern> marked;
    private final List<Pattern> plain;

    public NewsWords(List<String> words) {
        marked = words.stream().filter(NewsWords::hasMarks).map(w -> NewsWordPatterns.whole(lower(w))).toList();
        plain = words.stream().filter(w -> !hasMarks(w)).map(w -> NewsWordPatterns.whole(ChatLanguage.fold(w))).toList();
    }

    private static boolean hasMarks(String word) {
        return !lower(word).equals(ChatLanguage.fold(word));
    }

    private static String lower(String text) {
        return TextNormalizer.lower(TextNormalizer.nfc(text));
    }

    public boolean follow(Story story) {
        return story.articles().stream().anyMatch(a -> !marked.isEmpty() && found(marked, lower(a.title()))
                || !plain.isEmpty() && found(plain, ChatLanguage.fold(a.title())));
    }

    private static boolean found(List<Pattern> words, String title) {
        return words.stream().anyMatch(w -> w.matcher(title).find());
    }
}
