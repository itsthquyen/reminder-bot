package vn.botnhacviec.newswatch.utils;

import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.newswatch.constants.NewsWordPatterns;
import vn.botnhacviec.newswatch.dto.Story;
import vn.botnhacviec.newswatch.dto.StoryArticle;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Chọn bài đại diện cho một chuyện, là bài người dùng thấy và bấm vào. */
public final class LeadArticle {

    private LeadArticle() {
    }

    /**
     * Trang chính thức, rồi báo tiếng Việt, rồi báo nước ngoài. Trong cùng loại thì lấy tiêu đề nói đúng nhất điều các báo cùng nói,
     * tránh bài phân tích; ngang nhau thì lấy bài sớm nhất.
     */
    public static StoryArticle of(Story story) {
        var tier = story.articles().stream().map(a -> a.source().tier()).min(Comparator.naturalOrder()).orElseThrow();
        var mine = story.articles().stream().filter(a -> a.source().tier() == tier).toList();
        var news = mine.stream().filter(a -> !NewsWordPatterns.soft(lower(a))).toList();
        var all = story.articles().stream().map(LeadArticle::words).toList();
        return (news.isEmpty() ? mine : news).stream().max(Comparator.comparingDouble((StoryArticle a) -> typical(words(a), all))
                .thenComparing(Comparator.comparingLong(StoryArticle::seenAt).reversed())).orElseThrow();
    }

    private static String lower(StoryArticle article) {
        return TextNormalizer.lower(TextNormalizer.nfc(article.title()));
    }

    private static Set<String> words(StoryArticle article) {
        var out = new HashSet<>(List.of(NewsWordPatterns.NOT_WORD.split(lower(article))));
        out.removeAll(NewsWordPatterns.COMMON_WORDS);
        return out;
    }

    /** Tổng phần chữ chung với các tiêu đề khác. */
    private static double typical(Set<String> words, List<Set<String>> all) {
        return all.stream().mapToDouble(other -> 2.0 * words.stream().filter(other::contains).count() / Math.max(1, words.size() + other.size())).sum();
    }
}
