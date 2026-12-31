package vn.botnhacviec.newswatch.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.newswatch.constants.NewsSource;
import vn.botnhacviec.newswatch.constants.NewsTag;
import vn.botnhacviec.newswatch.constants.NewsTopic;
import vn.botnhacviec.newswatch.constants.NewsWatchCodes;
import vn.botnhacviec.newswatch.constants.NewsWatchConstants;
import vn.botnhacviec.newswatch.constants.NewsWatchMessages;
import vn.botnhacviec.newswatch.dto.Reader;
import vn.botnhacviec.newswatch.dto.Story;
import vn.botnhacviec.newswatch.repository.NewsReaderRepository;
import vn.botnhacviec.newswatch.repository.NewsRepository;
import vn.botnhacviec.newswatch.service.NewsDelivery;
import vn.botnhacviec.newswatch.service.NewsDigestService;
import vn.botnhacviec.newswatch.service.SourceWatchService;
import vn.botnhacviec.newswatch.utils.LeadArticle;
import vn.botnhacviec.newswatch.utils.NewsView;
import vn.botnhacviec.note.service.NoteService;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

import static vn.botnhacviec.newswatch.constants.NewsWatchPatterns.*;

/** Bật tắt, chỉnh và xem tin nóng bằng câu nói; nút Bớt loại này và Lưu lại. */
@Service
public class NewsWatchHandlerImpl implements FeatureHandler {

    private final NewsRepository news;
    private final NewsReaderRepository readers;
    private final NewsDelivery delivery;
    private final NewsDigestService digests;
    private final SourceWatchService watch;
    private final NoteService notes;
    private final TimeProvider time;

    public NewsWatchHandlerImpl(NewsRepository news, NewsReaderRepository readers, NewsDelivery delivery, NewsDigestService digests,
            SourceWatchService watch, NoteService notes, TimeProvider time) {
        this.news = news;
        this.readers = readers;
        this.delivery = delivery;
        this.digests = digests;
        this.watch = watch;
        this.notes = notes;
        this.time = time;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.NEWS_WATCH;
    }

    // ------------------------------------------------------------------ đang nói về chủ đề nào

    /** Lựa chọn của người này cho mọi chủ đề, chủ đề chưa đụng tới thì là mặc định. */
    private Map<NewsTopic, Reader> settings(long userId) {
        Map<NewsTopic, Reader> out = new EnumMap<>(NewsTopic.class);
        for (NewsTopic topic : NewsTopic.values()) out.put(topic, Reader.fresh(userId, topic, time.now().getEpochSecond()));
        readers.find(userId).forEach(r -> out.put(r.topic(), r));
        return out;
    }

    private static Set<NewsTopic> enabled(Map<NewsTopic, Reader> mine) {
        return mine.values().stream().filter(Reader::enabled).map(Reader::topic).collect(Collectors.toCollection(() -> EnumSet.noneOf(NewsTopic.class)));
    }

    /** Chủ đề được gọi tên trong câu, rỗng khi chỉ nói “tin hot”. */
    private static Set<NewsTopic> named(String said) {
        Set<NewsTopic> out = EnumSet.noneOf(NewsTopic.class);
        if (POLITICS.matcher(said).find()) out.add(NewsTopic.POLITICS);
        if (AI.matcher(said).find()) out.add(NewsTopic.AI);
        return out;
    }

    private static String names(Set<NewsTopic> topics) {
        return topics.stream().map(NewsTopic::shown).collect(Collectors.joining(NewsWatchMessages.AND));
    }

    /** Cách gọi trong câu lệnh gợi ý: “tin chính trị”, hoặc “tin hot” khi nói về mọi chủ đề. */
    private static String called(Set<NewsTopic> topics) {
        return topics.size() > 1 ? NewsWatchMessages.CALLED_ALL : NewsWatchMessages.CALLED.formatted(names(topics));
    }

    // ------------------------------------------------------------------ câu lệnh

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        String said = message.folded();
        if (!ABOUT_NEWS.matcher(said).find()) return Optional.empty();
        if (ON.matcher(said).matches()) return Optional.of(turnOn(message));
        var mine = settings(message.userId());
        if (MISSING.matcher(said).matches()) return Optional.of(missing(said, mine));
        if (WHY.matcher(said).matches()) return readers.find(message.userId()).isEmpty() ? Optional.empty() : Optional.of(why(message));
        var brief = FOLLOW_SHORT.matcher(said);
        if (brief.matches() && !enabled(mine).isEmpty()) return Optional.of(follow(mine, enabled(mine), message.original(brief, 1)));
        var follow = FOLLOW.matcher(said);
        if (follow.matches()) return Optional.of(follow(mine, orAll(named(follow.group(1))), message.original(follow, 2)));
        var drop = UNFOLLOW.matcher(said);
        if (OFF.matcher(said).matches()) return Optional.of(turnOff(said, mine));
        if (drop.matches()) return unfollow(mine, drop.group(1) != null, message.original(drop, 2));
        if (MORE.matcher(said).matches()) return more(said, mine);
        if (SHOW.matcher(said).matches()) return show(said, mine);
        return change(said, mine);
    }

    private static Set<NewsTopic> orAll(Set<NewsTopic> named) {
        return named.isEmpty() ? EnumSet.allOf(NewsTopic.class) : named;
    }

    /** Tin có trước lúc bật chỉ nằm trong bản đầu tiên, không báo dồn từng tin. */
    private FeatureResult turnOn(FeatureMessage message) {
        var topics = orAll(named(message.folded()));
        var mine = settings(message.userId());
        var off = topics.stream().filter(t -> !mine.get(t).enabled()).toList();
        off.forEach(t -> readers.save(mine.get(t).withEnabled(true, time.now().getEpochSecond())));
        return FeatureResult.of(NewsWatchCodes.ON).say(NewsWatchMessages.ON.formatted(names(topics), called(topics),
                topics.contains(NewsTopic.POLITICS) ? NewsWatchMessages.EXAMPLE_POLITICS : NewsWatchMessages.EXAMPLE_AI,
                off.isEmpty() ? "" : NewsWatchMessages.FIRST_SOON));
    }

    private FeatureResult turnOff(String said, Map<NewsTopic, Reader> mine) {
        var topics = orAll(named(said));
        for (NewsTopic topic : topics) if (mine.get(topic).enabled()) readers.save(mine.get(topic).withEnabled(false, time.now().getEpochSecond()));
        return FeatureResult.of(NewsWatchCodes.OFF).say(NewsWatchMessages.OFF.formatted(names(topics)));
    }

    /** Chưa bật thì “tin hot”, “tin chính trị” để phần tin tức hằng ngày trả lời như trước. */
    private Optional<FeatureResult> show(String said, Map<NewsTopic, Reader> mine) {
        var topics = named(said).isEmpty() ? enabled(mine) : named(said);
        boolean subscribed = topics.stream().anyMatch(t -> mine.get(t).enabled());
        if (!subscribed && !topics.contains(NewsTopic.AI)) return Optional.empty();
        boolean reading = topics.stream().map(mine::get).anyMatch(r -> r.enabled() && r.justOn());
        var none = !subscribed ? notOn(topics) : OutgoingMessage.of(reading ? NewsWatchMessages.READING : NewsWatchMessages.NOTHING.formatted(names(topics)));
        return Optional.of(FeatureResult.of(NewsWatchCodes.SHOW).say(digests.today(userId(mine), topics).orElse(none)));
    }

    private static OutgoingMessage notOn(Set<NewsTopic> topics) {
        return NewsView.offer(NewsWatchMessages.NOT_ON.formatted(called(topics)), topics);
    }

    /** “Sao không thấy tin AI”: phần lớn là vì chưa bật. */
    private static FeatureResult missing(String said, Map<NewsTopic, Reader> mine) {
        var topics = orAll(named(said));
        Set<NewsTopic> off = topics.stream().filter(t -> !mine.get(t).enabled()).collect(Collectors.toCollection(() -> EnumSet.noneOf(NewsTopic.class)));
        return FeatureResult.of(NewsWatchCodes.STATUS).say(off.isEmpty()
                ? OutgoingMessage.of(NewsWatchMessages.WATCHING.formatted(names(topics), called(topics))) : notOn(off));
    }

    private Optional<FeatureResult> more(String said, Map<NewsTopic, Reader> mine) {
        var topics = named(said).isEmpty() ? enabled(mine) : named(said);
        if (topics.stream().noneMatch(t -> mine.get(t).enabled())) return Optional.empty();
        var next = digests.more(userId(mine), topics).orElse(OutgoingMessage.of(NewsWatchMessages.NO_MORE));
        return Optional.of(FeatureResult.of(NewsWatchCodes.SHOW).say(next));
    }

    private static long userId(Map<NewsTopic, Reader> mine) {
        return mine.get(NewsTopic.AI).userId();
    }

    /** Các câu chỉnh. Không nêu chủ đề nào thì áp cho những chủ đề đang bật. */
    private Optional<FeatureResult> change(String said, Map<NewsTopic, Reader> mine) {
        var topics = named(said).isEmpty() ? enabled(mine) : named(said);
        if (topics.isEmpty()) return Optional.empty();
        String names = names(topics);
        if (STATUS.matcher(said).matches()) return Optional.of(FeatureResult.of(NewsWatchCodes.STATUS)
                .say(topics.stream().map(t -> status(mine.get(t))).collect(Collectors.joining("\n\n"))));
        if (BIG.matcher(said).matches()) return Optional.of(set(mine, topics, r -> r.withEverything(false), NewsWatchMessages.BIG_ONLY.formatted(names)));
        if (EVERYTHING.matcher(said).matches())
            return Optional.of(set(mine, topics, r -> r.withEverything(true), NewsWatchMessages.EVERYTHING.formatted(names, called(topics))));
        if (NIGHT_ON.matcher(said).matches()) return Optional.of(set(mine, topics, r -> r.withAtNight(true), NewsWatchMessages.NIGHT_ON.formatted(names)));
        if (NIGHT_OFF.matcher(said).matches()) return Optional.of(set(mine, topics, r -> r.withAtNight(false), NewsWatchMessages.NIGHT_OFF.formatted(names)));
        if (INCIDENTS_OFF.matcher(said).matches()) return Optional.of(set(mine, topics, r -> r.withIncidents(false), NewsWatchMessages.INCIDENTS_OFF));
        if (INCIDENTS_ON.matcher(said).matches()) return Optional.of(set(mine, topics, r -> r.withIncidents(true), NewsWatchMessages.INCIDENTS_ON));
        if (!UNMUTE.matcher(said).matches()) return Optional.empty();
        topics.forEach(t -> readers.clearLess(mine.get(t).userId(), t));
        return Optional.of(FeatureResult.of(NewsWatchCodes.SET).say(NewsWatchMessages.UNMUTED.formatted(names)));
    }

    private FeatureResult set(Map<NewsTopic, Reader> mine, Set<NewsTopic> topics, UnaryOperator<Reader> changed, String said) {
        topics.forEach(t -> readers.save(changed.apply(mine.get(t))));
        boolean on = topics.stream().anyMatch(t -> mine.get(t).enabled());
        return FeatureResult.of(NewsWatchCodes.SET).say(on ? said : said + "\n" + NewsWatchMessages.NOT_ON.formatted(called(topics)));
    }

    // ------------------------------------------------------------------ từ khóa

    private FeatureResult follow(Map<NewsTopic, Reader> mine, Set<NewsTopic> topics, String word) {
        boolean full = topics.stream().anyMatch(t -> mine.get(t).words().size() >= NewsWatchConstants.MAX_WORDS);
        if (full || word.length() < NewsWatchConstants.MIN_WORD || word.length() > NewsWatchConstants.MAX_WORD)
            return FeatureResult.ask(NewsWatchMessages.BAD_WORD);
        Set<String> all = new LinkedHashSet<>();
        topics.forEach(t -> all.addAll(added(mine.get(t).words(), word)));
        return set(mine, topics, r -> r.withWords(added(r.words(), word)), NewsWatchMessages.FOLLOWED.formatted(word, String.join(", ", all)));
    }

    private static List<String> added(List<String> words, String word) {
        var out = new ArrayList<>(words);
        if (words.stream().noneMatch(w -> same(w, word))) out.add(word);
        return out;
    }

    private static boolean same(String one, String two) {
        return ChatLanguage.fold(one).equals(ChatLanguage.fold(two));
    }

    /** “bỏ theo dõi …” còn dùng cho tính năng khác: không nói rõ là tin nóng thì chỉ nhận khi đúng là từ khóa đang có. */
    private Optional<FeatureResult> unfollow(Map<NewsTopic, Reader> mine, boolean aboutNews, String word) {
        var topics = mine.values().stream().filter(r -> r.words().stream().anyMatch(w -> same(w, word))).map(Reader::topic)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(NewsTopic.class)));
        if (topics.isEmpty()) return aboutNews ? Optional.of(FeatureResult.ask(NewsWatchMessages.NOT_FOLLOWED.formatted(word))) : Optional.empty();
        return Optional.of(set(mine, topics, r -> r.withWords(r.words().stream().filter(w -> !same(w, word)).toList()),
                NewsWatchMessages.UNFOLLOWED.formatted(word)));
    }

    // ------------------------------------------------------------------ trạng thái và lý do

    private String status(Reader r) {
        var sources = Arrays.stream(NewsSource.values()).filter(s -> s.topic() == r.topic()).toList();
        var broken = watch.broken().stream().filter(sources::contains).toList();
        String muted = readers.findMuted(r.userId(), r.topic(), NewsWatchConstants.LESS_TO_MUTE).stream().map(NewsTag::shown).sorted()
                .collect(Collectors.joining("; "));
        String down = broken.stream().map(NewsSource::shown).distinct().collect(Collectors.joining(", "));
        return NewsWatchMessages.STATUS.formatted(r.topic().icon(), r.topic().shown(), onOff(r.enabled()),
                r.everything() ? NewsWatchMessages.STATUS_ALL : NewsWatchMessages.STATUS_BIG,
                r.atNight() ? NewsWatchMessages.STATUS_NIGHT : NewsWatchMessages.STATUS_HELD,
                r.topic() == NewsTopic.AI ? NewsWatchMessages.STATUS_INCIDENTS.formatted(onOff(r.incidents())) : "",
                r.words().isEmpty() ? NewsWatchMessages.NONE : String.join(", ", r.words()), muted.isEmpty() ? NewsWatchMessages.NONE : muted,
                sources.size(), sources.size() - broken.size(),
                broken.isEmpty() ? "" : NewsWatchMessages.BROKEN_LIST.formatted(down));
    }

    private static String onOff(boolean on) {
        return on ? NewsWatchMessages.IS_ON : NewsWatchMessages.IS_OFF;
    }

    private FeatureResult why(FeatureMessage message) {
        var last = readers.findLastPushed(message.userId());
        var story = last.flatMap(l -> news.findStory(l.getKey()));
        if (story.isEmpty()) return FeatureResult.ask(NewsWatchMessages.WHY_NONE);
        Story s = story.get();
        String title = LeadArticle.of(s).title();
        return FeatureResult.ask(last.get().getValue().equals(NewsWatchConstants.WORD) ? NewsWatchMessages.WHY_BY_WORD.formatted(title)
                : NewsWatchMessages.WHY.formatted(title, s.score(), s.reasons(), NewsWatchConstants.BIG));
    }

    // ------------------------------------------------------------------ nút

    @Override
    public Optional<FeatureResult> press(FeatureMessage message, String data) {
        if (data.equals(NewsWatchConstants.MORE)) return Optional.of(FeatureResult.command(NewsWatchMessages.MORE_SAID));
        if (data.startsWith(NewsWatchConstants.TURN_ON)) {
            String one = data.substring(NewsWatchConstants.TURN_ON.length());
            var topics = one.isEmpty() ? EnumSet.allOf(NewsTopic.class) : EnumSet.of(NewsTopic.valueOf(one));
            return Optional.of(FeatureResult.command(NewsWatchMessages.ON_SAID.formatted(called(topics))));
        }
        var parts = PRESSED.matcher(data);
        if (!parts.matches()) return Optional.empty();
        var found = news.findStory(Long.parseLong(parts.group(2)));
        if (found.isEmpty()) return Optional.of(FeatureResult.ask(NewsWatchMessages.GONE));
        Story story = found.get();
        long article = Long.parseLong(parts.group(3));
        var lead = story.articles().stream().filter(a -> a.id() == article).findFirst().orElseGet(() -> LeadArticle.of(story));
        // Giữ nguyên nội dung tin, chỉ thêm một dòng và bỏ nút vừa bấm
        OutgoingMessage shown = delivery.one(story, lead, message.context().user().zone());
        return switch (parts.group(1)) {
            case NewsWatchConstants.LESS -> {
                int left = NewsWatchConstants.LESS_TO_MUTE - readers.addLess(message.userId(), story.topic(), story.tag());
                yield Optional.of(noted(NewsWatchCodes.SET, shown, left > 0 ? NewsWatchMessages.LESS_NOTED.formatted(left, story.tag().shown())
                        : NewsWatchMessages.MUTED.formatted(story.tag().shown(), called(EnumSet.of(story.topic()))), 0));
            }
            case NewsWatchConstants.SAVE -> {
                var note = notes.saveText(message.userId(), lead.title() + "\n" + lead.link());
                yield Optional.of(noted(NewsWatchCodes.SAVE, shown, NewsWatchMessages.SAVED.formatted(note.id()), 1));
            }
            default -> Optional.empty();
        };
    }

    private static FeatureResult noted(String code, OutgoingMessage shown, String line, int pressed) {
        var left = new ArrayList<>(shown.buttons().getFirst());
        left.remove(pressed);
        return FeatureResult.of(code).say(new OutgoingMessage(shown.text() + "\n\n" + line, List.of(left)).withLinks(shown.links()));
    }
}
