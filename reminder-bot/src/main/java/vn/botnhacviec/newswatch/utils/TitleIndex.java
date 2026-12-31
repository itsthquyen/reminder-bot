package vn.botnhacviec.newswatch.utils;

import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.newswatch.constants.NewsEvent;
import vn.botnhacviec.newswatch.constants.NewsTopic;
import vn.botnhacviec.newswatch.constants.NewsWatchConstants;
import vn.botnhacviec.newswatch.constants.NewsWordPatterns;
import vn.botnhacviec.newswatch.dto.EventKey;
import vn.botnhacviec.newswatch.dto.SeenTitle;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Các tiêu đề gần đây của một chủ đề, để biết bài mới kể tiếp chuyện nào.
 * Từ hiếm nặng hơn từ thường: hai bài cùng có “Mekong - Lan Thương” giống nhau hơn hai bài cùng có “hội nghị”.
 * Thà để hai tin riêng còn hơn gộp nhầm rồi mất tin.
 */
public final class TitleIndex {

    private record Entry(SeenTitle seen, Set<String> words, EventKey key) {
    }

    private final NewsTopic topic;
    private final List<Entry> entries = new ArrayList<>();
    private final Map<String, Integer> frequency = new HashMap<>();
    /** Chuyện nào bắt đầu lúc nào. */
    private final Map<Long, Long> started = new HashMap<>();

    public TitleIndex(NewsTopic topic, List<SeenTitle> titles) {
        this.topic = topic;
        titles.forEach(this::add);
    }

    public void add(SeenTitle seen) {
        var entry = new Entry(seen, words(seen.title()), EventReader.read(seen.title()));
        entries.add(entry);
        entry.words().forEach(w -> frequency.merge(w, 1, Integer::sum));
        if (seen.storyId() != 0) started.merge(seen.storyId(), seen.at(), Math::min);
    }

    public void forgetBefore(long before) {
        var old = entries.stream().filter(e -> e.seen().at() < before).toList();
        old.forEach(e -> e.words().forEach(w -> frequency.merge(w, -1, (a, b) -> a + b == 0 ? null : a + b)));
        entries.removeAll(old);
        started.keySet().retainAll(entries.stream().map(e -> e.seen().storyId()).collect(Collectors.toSet()));
    }

    /** Chuyện mà bài này kể tiếp, giống nhất thì lấy. Rỗng nếu là chuyện mới. */
    public OptionalLong storyOf(String title, long at) {
        var words = words(title);
        var key = EventReader.read(title);
        long best = 0;
        double closest = 0;
        for (Entry entry : entries) {
            long story = entry.seen().storyId();
            if (story == 0 || at - started.get(story) > topic.story().toSeconds()) continue;
            double close = closeness(title, words, key, entry, at - started.get(story) <= topic.event().toSeconds());
            if (close > closest) {
                closest = close;
                best = story;
            }
        }
        return best == 0 ? OptionalLong.empty() : OptionalLong.of(best);
    }

    /** Từ 0 là khác hẳn tới 1 là giống hệt. fresh là chuyện mới bắt đầu, lúc các báo còn mỗi nơi gọi một kiểu. */
    private double closeness(String title, Set<String> words, EventKey key, Entry other, boolean fresh) {
        if (topic == NewsTopic.AI) {
            Boolean sameModel = ModelNames.same(title, other.seen().title());
            if (sameModel != null) return sameModel ? 1 : 0;
        }
        double close = similarity(words, other.words());
        if (elsewhere(key, other.key())) close *= NewsWatchConstants.ELSEWHERE;
        if (close >= NewsWatchConstants.SAME_WORDS) return close;
        return fresh && (sameEvent(key, other.key()) || sameCompanies(key, other)) ? NewsWatchConstants.SAME_WORDS + close / 2 : 0;
    }

    /** Cùng cách nói nhưng khác nơi: “Đà Nẵng bổ nhiệm cán bộ” và “An Giang bổ nhiệm cán bộ”. */
    private static boolean elsewhere(EventKey one, EventKey two) {
        return !one.pairs().isEmpty() && !two.pairs().isEmpty() && one.pairs().stream().noneMatch(two.pairs()::contains);
    }

    private boolean sameEvent(EventKey one, EventKey two) {
        return one.events().stream().filter(two.events()::contains).anyMatch(event -> sameEvent(event, one, two));
    }

    private boolean sameEvent(NewsEvent event, EventKey one, EventKey two) {
        int need = needed(event), places = (int) one.places().stream().filter(two.places()::contains).count();
        return need > 0 && (places >= need || need == 1 && one.names().stream().anyMatch(name -> two.names().contains(name) && rare(name)));
    }

    /**
     * Hai hãng ít khi đi cùng nhau mà nay có mặt trong cả hai bài thì là một chuyện, dù mỗi báo viết một kiểu, một thứ tiếng.
     * Những cặp hay được đem ra so sánh như ChatGPT với Claude thì không nói lên điều gì.
     */
    private boolean sameCompanies(EventKey key, Entry other) {
        var both = companies(key);
        if (topic != NewsTopic.AI || both.size() != 2 || !both.equals(companies(other.key()))) return false;
        long story = other.seen().storyId(), start = started.get(story);
        return entries.stream().noneMatch(e -> e.seen().storyId() != story && e.seen().at() < start && e.key().places().containsAll(both));
    }

    /** Mã nước có hai chữ, dài hơn là tổ chức hoặc hãng. */
    private static Set<String> companies(EventKey key) {
        return key.places().stream().filter(code -> code.length() > NewsWatchConstants.COUNTRY_CODE).collect(Collectors.toSet());
    }

    /** Tên riêng ít gặp mới giúp nhận ra cùng một chuyện; tên lãnh đạo nước lớn thì ngày nào cũng có. */
    private boolean rare(String name) {
        return frequency.getOrDefault(name, 0) <= NewsWatchConstants.FEW_TITLES + entries.size() * NewsWatchConstants.COMMON_NAME;
    }

    /** Trong tin AI chỉ cần chung một hãng; trong tin chính trị thì “Mỹ tấn công” chưa đủ, phải biết tấn công ai. */
    private int needed(NewsEvent event) {
        return topic == NewsTopic.AI ? Math.min(1, event.parties()) : event.parties();
    }

    private double similarity(Set<String> one, Set<String> two) {
        double shared = 0, all = 0;
        for (String w : one) {
            double weight = weight(w);
            all += weight;
            if (two.contains(w)) shared += weight;
        }
        for (String w : two) all += weight(w);
        return all == 0 ? 0 : 2 * shared / all;
    }

    private double weight(String word) {
        return Math.log(1 + entries.size() / (frequency.getOrDefault(word, 0) + 0.5));
    }

    /** Việc này đã được nói tới nhiều trước khi chuyện bắt đầu, nên không còn là chuyện mới. */
    public boolean ongoing(long storyId, NewsEvent event) {
        long start = started.getOrDefault(storyId, Long.MIN_VALUE);
        var mine = entries.stream().filter(e -> e.seen().storyId() == storyId && e.key().events().contains(event)).map(Entry::key).toList();
        return entries.stream().filter(e -> e.seen().storyId() != storyId && e.seen().at() < start && e.key().events().contains(event))
                .filter(e -> mine.stream().anyMatch(key -> sameTrouble(event, key, e.key()))).count() >= NewsWatchConstants.ONGOING_ARTICLES;
    }

    /** Cùng loại việc ở cùng điểm nóng. Bỏ qua nước có mặt trong quá nhiều tin, trừ khi tiêu đề chỉ nói tới những nước đó. */
    private boolean sameTrouble(NewsEvent event, EventKey one, EventKey two) {
        var hot = one.places().stream().filter(p -> !NewsWatchConstants.EVERYWHERE.contains(p)).collect(Collectors.toSet());
        var places = hot.isEmpty() ? one.places() : hot;
        int need = Math.min(needed(event), places.size());
        return need > 0 && places.stream().filter(two.places()::contains).count() >= need;
    }

    /** Từng tiếng và từng cặp tiếng liền nhau. Tiếng Việt một từ thường hai tiếng, nên cặp mới nói rõ nghĩa. */
    private static Set<String> words(String title) {
        Set<String> out = new HashSet<>();
        String last = null;
        for (String raw : NewsWordPatterns.NOT_WORD.split(TextNormalizer.lower(TextNormalizer.nfc(title)))) {
            String word = NewsWordPatterns.ENGLISH_ENDING.matcher(NewsWordPatterns.EDGE_DOTS.matcher(raw).replaceAll("")).replaceFirst("$1");
            boolean useful = word.length() > 1 && !NewsWordPatterns.COMMON_WORDS.contains(word);
            if (useful) out.add(word);
            if (useful && last != null) out.add(last + " " + word);
            last = useful ? word : null;
        }
        return out;
    }
}
