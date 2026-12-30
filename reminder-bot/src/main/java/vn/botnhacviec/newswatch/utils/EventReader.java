package vn.botnhacviec.newswatch.utils;

import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.newswatch.constants.NewsEvent;
import vn.botnhacviec.newswatch.constants.NewsWordPatterns;
import vn.botnhacviec.newswatch.dto.EventKey;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Đọc một tiêu đề thành “chuyện gì, ở đâu, với ai” nhờ bảng tên trong news/entities.tsv. */
public final class EventReader {

    private static final String FILE = "/news/entities.tsv";
    private static final String SKIPPED = "-";
    private static final String DOUBTFUL = "?";
    /** Tên dài nhất trong bảng có bấy nhiêu tiếng. */
    private static final int LONGEST = 6;

    private final Map<String, String> codes = new HashMap<>();
    private final Set<String> doubtful = new HashSet<>();

    private static final EventReader INSTANCE = new EventReader();

    /** Một từ của tiêu đề; joined là đứng liền sau từ trước, không có dấu câu ở giữa. */
    private record Word(String text, boolean joined) {
        boolean capital() {
            return Character.isUpperCase(text.charAt(0));
        }

        /** Viết hoa chữ đầu, không phải chữ viết tắt như NATO. */
        boolean titled() {
            return capital() && text.chars().anyMatch(Character::isLowerCase);
        }

        /** Một tiếng trong tên người, tên đất Việt Nam, như “Đà”, “Giang”; không phải “Donald”. */
        boolean vietnameseName() {
            return titled() && (NewsWordPatterns.vietnamese(text) || NewsWordPatterns.SYLLABLE.matcher(text).matches());
        }
    }

    private EventReader() {
        try (var in = new BufferedReader(new InputStreamReader(Objects.requireNonNull(EventReader.class.getResourceAsStream(FILE)), StandardCharsets.UTF_8))) {
            for (String line = in.readLine(); line != null; line = in.readLine()) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] parts = line.split("\t");
                for (String name : parts[1].split("\\|")) {
                    boolean unsure = name.startsWith(DOUBTFUL);
                    String plain = TextNormalizer.nfc(unsure ? name.substring(1) : name);
                    codes.put(plain, parts[0]);
                    if (unsure) doubtful.add(plain);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static EventKey read(String title) {
        return INSTANCE.key(TextNormalizer.nfc(title));
    }

    private EventKey key(String title) {
        List<Word> words = words(title);
        boolean vietnamese = NewsWordPatterns.vietnamese(title);
        Set<String> places = new HashSet<>(), names = new HashSet<>(), pairs = new HashSet<>();
        for (int i = 0; i < words.size(); ) {
            int length = known(words, i);
            if (length == 0) {
                String word = words.get(i).text();
                boolean foreign = NewsWordPatterns.PLAIN_NAME.matcher(word).matches() && !NewsWordPatterns.SYLLABLE.matcher(word).matches();
                if (foreign) names.add(TextNormalizer.lower(word));
                i++;
                continue;
            }
            String name = join(words, i, length), code = codes.get(name);
            if (!code.equals(SKIPPED) && !(doubtful.contains(name) && partOfName(words, i))) places.add(code);
            i += length;
        }
        if (vietnamese) for (int i = 1; i < words.size(); i++) {
            String pair = join(words, i - 1, 2);
            if (words.get(i).joined() && words.get(i - 1).vietnameseName() && words.get(i).vietnameseName() && !codes.containsKey(pair)) pairs.add(pair);
        }
        String lower = TextNormalizer.lower(title);
        Set<NewsEvent> events = EnumSet.noneOf(NewsEvent.class);
        for (NewsEvent event : NewsEvent.values()) if (event.in(lower)) events.add(event);
        return new EventKey(Set.copyOf(places), Set.copyOf(names), Set.copyOf(pairs), Set.copyOf(events), vietnamese);
    }

    private static List<Word> words(String title) {
        List<Word> out = new ArrayList<>();
        var match = NewsWordPatterns.TOKEN.matcher(title);
        int end = -1;
        while (match.find()) {
            boolean joined = end >= 0 && match.start() == end + 1 && title.charAt(end) == ' ';
            out.add(new Word(NewsWordPatterns.POSSESSIVE.matcher(match.group()).replaceFirst(""), joined));
            end = match.end();
        }
        return out;
    }

    /** Tên dài nhất trong bảng bắt đầu ở từ này có mấy tiếng, 0 nếu không có. */
    private int known(List<Word> words, int from) {
        int longest = 1;
        while (longest < LONGEST && from + longest < words.size() && words.get(from + longest).joined()) longest++;
        for (int length = longest; length > 0; length--) if (codes.containsKey(join(words, from, length))) return length;
        return 0;
    }

    private static String join(List<Word> words, int from, int length) {
        return String.join(" ", words.subList(from, from + length).stream().map(Word::text).toList());
    }

    /** “Đức” trong “Nguyễn Đức Kiên”, “Mỹ” trong “Mỹ Đình” là tên người, tên đất chứ không phải tên nước. */
    private boolean partOfName(List<Word> words, int at) {
        boolean before = at > 1 && words.get(at).joined() && words.get(at - 1).titled() && !codes.containsKey(words.get(at - 1).text());
        boolean after = at + 1 < words.size() && words.get(at + 1).joined() && words.get(at + 1).titled()
                && NewsWordPatterns.vietnamese(words.get(at + 1).text()) && known(words, at + 1) == 0;
        return before || after;
    }
}
