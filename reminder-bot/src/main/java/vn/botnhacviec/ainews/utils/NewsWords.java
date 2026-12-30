package vn.botnhacviec.ainews.utils;

import vn.botnhacviec.ainews.constants.NewsWordPatterns;
import vn.botnhacviec.ainews.dto.Story;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.util.List;

/** Từ khóa người đọc tự theo dõi. */
public final class NewsWords {

    private NewsWords() {
    }

    /** Khớp cả từ, không phân biệt dấu và chữ hoa. */
    public static boolean follows(List<String> words, Story story) {
        if (words.isEmpty()) return false;
        var titles = story.articles().stream().map(a -> ChatLanguage.fold(a.title())).toList();
        return words.stream().map(w -> NewsWordPatterns.whole(ChatLanguage.fold(w)))
                .anyMatch(p -> titles.stream().anyMatch(t -> p.matcher(t).find()));
    }
}
