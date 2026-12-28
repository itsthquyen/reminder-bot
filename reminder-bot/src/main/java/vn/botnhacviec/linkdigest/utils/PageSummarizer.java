package vn.botnhacviec.linkdigest.utils;

import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.linkdigest.constants.LinkConstants;
import vn.botnhacviec.linkdigest.dto.PageContent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static vn.botnhacviec.linkdigest.constants.LinkPatterns.*;

/** Chọn các câu nói lên nội dung bài nhất. Chỉ trích câu có sẵn, không tự viết thêm nên không bịa. */
public final class PageSummarizer {

    private static final double TITLE_BONUS = 2.0;
    private static final double OPENING_BONUS = 0.5;

    private PageSummarizer() {
    }

    private record Scored(int at, String text, double score) {
    }

    public static List<String> points(PageContent page, int count) {
        var sentences = sentences(page);
        Map<String, Integer> frequency = new HashMap<>();
        sentences.forEach(s -> words(s).forEach(w -> frequency.merge(w, 1, Integer::sum)));
        var title = words(page.title());
        var scored = new ArrayList<Scored>();
        for (int i = 0; i < sentences.size(); i++) {
            var words = words(sentences.get(i));
            double sum = words.stream().mapToDouble(w -> Math.log1p(frequency.get(w)) + (title.contains(w) ? TITLE_BONUS : 0)).sum();
            scored.add(new Scored(i, sentences.get(i), sum / Math.max(6, words.size()) + (i < 3 ? OPENING_BONUS : 0)));
        }
        return scored.stream().sorted(Comparator.comparingDouble(Scored::score).reversed()).limit(count)
                .sorted(Comparator.comparingInt(Scored::at)).map(s -> cut(s.text())).toList();
    }

    /** Các câu có nhắc tới chủ đề. */
    public static List<String> about(PageContent page, String topic, int count) {
        String wanted = ChatLanguage.fold(topic);
        return sentences(page).stream().filter(s -> ChatLanguage.fold(s).contains(wanted)).limit(count).map(PageSummarizer::cut).toList();
    }

    private static List<String> sentences(PageContent page) {
        var out = new ArrayList<String>();
        for (String paragraph : page.paragraphs()) for (String s : SENTENCE_END.split(paragraph)) if (s.strip()
                .length() >= LinkConstants.MIN_SENTENCE && !out.contains(s.strip())) out.add(s.strip());
        return out;
    }

    private static Set<String> words(String text) {
        var out = new HashSet<String>();
        var word = WORD.matcher(ChatLanguage.fold(text));
        while (word.find()) if (!COMMON.matcher(word.group()).matches()) out.add(word.group());
        return out;
    }

    private static String cut(String text) {
        if (text.length() <= LinkConstants.MAX_SENTENCE) return text;
        int space = text.lastIndexOf(' ', LinkConstants.MAX_SENTENCE);
        return text.substring(0, space > 0 ? space : LinkConstants.MAX_SENTENCE) + "…";
    }
}
