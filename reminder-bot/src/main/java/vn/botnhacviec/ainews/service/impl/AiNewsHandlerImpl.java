package vn.botnhacviec.ainews.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.ainews.constants.AiNewsCodes;
import vn.botnhacviec.ainews.constants.AiNewsConstants;
import vn.botnhacviec.ainews.constants.AiNewsMessages;
import vn.botnhacviec.ainews.constants.NewsSource;
import vn.botnhacviec.ainews.constants.NewsTag;
import vn.botnhacviec.ainews.dto.Reader;
import vn.botnhacviec.ainews.dto.Story;
import vn.botnhacviec.ainews.repository.AiNewsRepository;
import vn.botnhacviec.ainews.repository.NewsReaderRepository;
import vn.botnhacviec.ainews.service.NewsDelivery;
import vn.botnhacviec.ainews.service.SourceWatchService;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.note.service.NoteService;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import static vn.botnhacviec.ainews.constants.AiNewsPatterns.*;

/** Bật tắt, chỉnh và xem tin AI bằng câu nói; nút Bớt loại này và Lưu lại. */
@Service
public class AiNewsHandlerImpl implements FeatureHandler {

    private final AiNewsRepository news;
    private final NewsReaderRepository readers;
    private final NewsDelivery delivery;
    private final SourceWatchService watch;
    private final NoteService notes;
    private final TimeProvider time;

    public AiNewsHandlerImpl(AiNewsRepository news, NewsReaderRepository readers, NewsDelivery delivery, SourceWatchService watch, NoteService notes,
            TimeProvider time) {
        this.news = news;
        this.readers = readers;
        this.delivery = delivery;
        this.watch = watch;
        this.notes = notes;
        this.time = time;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.AI_NEWS;
    }

    private Reader reader(FeatureMessage message) {
        return readers.find(message.userId()).orElseGet(() -> Reader.fresh(message.userId(), time.now().getEpochSecond()));
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        String said = message.folded();
        if (ON.matcher(said).matches()) return Optional.of(turnOn(message));
        if (OFF.matcher(said).matches()) {
            readers.save(reader(message).withEnabled(false, time.now().getEpochSecond()));
            return Optional.of(FeatureResult.of(AiNewsCodes.OFF).say(AiNewsMessages.OFF));
        }
        if (SHOW.matcher(said).matches()) {
            String today = delivery.today();
            return Optional.of(FeatureResult.of(AiNewsCodes.SHOW).say(today == null ? AiNewsMessages.NOTHING : today));
        }
        if (WHY.matcher(said).matches()) return readers.find(message.userId()).map(r -> why(message));
        return settings(message).or(() -> words(message));
    }

    /** Chỉ nhận tin có từ lúc bật, không gửi dồn tin cũ. */
    private FeatureResult turnOn(FeatureMessage message) {
        Reader reader = reader(message);
        if (!reader.enabled()) readers.save(reader.withEnabled(true, time.now().getEpochSecond()));
        return FeatureResult.of(AiNewsCodes.ON).say(AiNewsMessages.ON);
    }

    private Optional<FeatureResult> settings(FeatureMessage message) {
        String said = message.folded();
        Reader r = reader(message);
        if (STATUS.matcher(said).matches()) return Optional.of(FeatureResult.of(AiNewsCodes.STATUS).say(status(r)));
        if (BIG.matcher(said).matches()) return Optional.of(set(r.withEverything(false), AiNewsMessages.BIG_ONLY));
        if (EVERYTHING.matcher(said).matches()) return Optional.of(set(r.withEverything(true), AiNewsMessages.EVERYTHING));
        if (NIGHT_ON.matcher(said).matches()) return Optional.of(set(r.withAtNight(true), AiNewsMessages.NIGHT_ON));
        if (NIGHT_OFF.matcher(said).matches()) return Optional.of(set(r.withAtNight(false), AiNewsMessages.NIGHT_OFF));
        if (INCIDENTS_OFF.matcher(said).matches()) return Optional.of(set(r.withIncidents(false), AiNewsMessages.INCIDENTS_OFF));
        if (INCIDENTS_ON.matcher(said).matches()) return Optional.of(set(r.withIncidents(true), AiNewsMessages.INCIDENTS_ON));
        if (!UNMUTE.matcher(said).matches()) return Optional.empty();
        readers.clearLess(message.userId());
        return Optional.of(FeatureResult.of(AiNewsCodes.SET).say(AiNewsMessages.UNMUTED));
    }

    private FeatureResult set(Reader changed, String said) {
        readers.save(changed);
        return FeatureResult.of(AiNewsCodes.SET).say(changed.enabled() ? said : said + "\n" + AiNewsMessages.NOT_ON);
    }

    private Optional<FeatureResult> words(FeatureMessage message) {
        String said = message.folded();
        Reader r = reader(message);
        var follow = FOLLOW.matcher(said);
        var brief = FOLLOW_SHORT.matcher(said);
        if (follow.matches()) return Optional.of(follow(r, message.original(follow, 1)));
        if (r.enabled() && brief.matches()) return Optional.of(follow(r, message.original(brief, 1)));
        var drop = UNFOLLOW.matcher(said);
        if (!drop.matches()) return Optional.empty();
        String word = message.original(drop, 1);
        var left = r.words().stream().filter(w -> !ChatLanguage.fold(w).equals(ChatLanguage.fold(word))).toList();
        // “bỏ theo dõi …” còn dùng cho tính năng khác: không nói rõ tin AI thì chỉ nhận khi đúng là từ khóa đang có
        if (left.size() == r.words().size()) return said.startsWith("tin")
                ? Optional.of(FeatureResult.ask(AiNewsMessages.NOT_FOLLOWED.formatted(word))) : Optional.empty();
        return Optional.of(set(r.withWords(left), AiNewsMessages.UNFOLLOWED.formatted(word)));
    }

    private FeatureResult follow(Reader r, String word) {
        if (word.length() < AiNewsConstants.MIN_WORD || word.length() > AiNewsConstants.MAX_WORD || r.words().size() >= AiNewsConstants.MAX_WORDS)
            return FeatureResult.ask(AiNewsMessages.BAD_WORD);
        var words = new ArrayList<>(r.words());
        if (words.stream().noneMatch(w -> ChatLanguage.fold(w).equals(ChatLanguage.fold(word)))) words.add(word);
        return set(r.withWords(words), AiNewsMessages.FOLLOWED.formatted(word, String.join(", ", words)));
    }

    private String status(Reader r) {
        var broken = watch.broken();
        String muted = readers.findMuted(r.userId(), AiNewsConstants.LESS_TO_MUTE).stream().map(NewsTag::shown).sorted().collect(Collectors.joining("; "));
        return AiNewsMessages.STATUS.formatted(onOff(r.enabled()), r.everything() ? AiNewsMessages.STATUS_ALL : AiNewsMessages.STATUS_BIG,
                r.atNight() ? AiNewsMessages.STATUS_NIGHT : AiNewsMessages.STATUS_HELD, onOff(r.incidents()),
                r.words().isEmpty() ? AiNewsMessages.NONE : String.join(", ", r.words()), muted.isEmpty() ? AiNewsMessages.NONE : muted,
                NewsSource.values().length, NewsSource.values().length - broken.size(),
                broken.isEmpty() ? "" : AiNewsMessages.BROKEN_LIST.formatted(String.join(", ", broken)));
    }

    private static String onOff(boolean on) {
        return on ? AiNewsMessages.IS_ON : AiNewsMessages.IS_OFF;
    }

    private FeatureResult why(FeatureMessage message) {
        var last = readers.findLastPushed(message.userId());
        var story = last.flatMap(l -> news.findStory(l.getKey()));
        if (story.isEmpty()) return FeatureResult.ask(AiNewsMessages.WHY_NONE);
        Story s = story.get();
        return FeatureResult.ask(last.get().getValue().equals(AiNewsConstants.WORD) ? AiNewsMessages.WHY_BY_WORD.formatted(s.lead().title())
                : AiNewsMessages.WHY.formatted(s.lead().title(), s.score(), s.reasons(), AiNewsConstants.BIG));
    }

    @Override
    public Optional<FeatureResult> press(FeatureMessage message, String data) {
        String[] parts = data.split(":");
        if (parts.length != 2 || !parts[1].matches("\\d{1,18}")) return Optional.empty();
        var found = news.findStory(Long.parseLong(parts[1]));
        if (found.isEmpty()) return Optional.of(FeatureResult.ask(AiNewsMessages.GONE));
        Story story = found.get();
        // Giữ nguyên nội dung tin, chỉ thêm một dòng và bỏ nút vừa bấm
        OutgoingMessage shown = delivery.one(story, message.context().user().zone());
        return switch (parts[0]) {
            case AiNewsConstants.LESS -> {
                int left = AiNewsConstants.LESS_TO_MUTE - readers.addLess(message.userId(), story.tag());
                yield Optional.of(noted(AiNewsCodes.SET, shown, left <= 0 ? AiNewsMessages.MUTED.formatted(story.tag().shown())
                        : AiNewsMessages.LESS_NOTED.formatted(left, story.tag().shown()), 0));
            }
            case AiNewsConstants.SAVE -> {
                var note = notes.saveText(message.userId(), story.lead().title() + "\n" + story.lead().link());
                yield Optional.of(noted(AiNewsCodes.SAVE, shown, AiNewsMessages.SAVED.formatted(note.id()), 1));
            }
            default -> Optional.empty();
        };
    }

    private static FeatureResult noted(String code, OutgoingMessage shown, String line, int pressed) {
        var left = new ArrayList<>(shown.buttons().getFirst());
        left.remove(pressed);
        return FeatureResult.of(code).say(new OutgoingMessage(shown.text() + "\n\n" + line, List.of(left)));
    }
}
