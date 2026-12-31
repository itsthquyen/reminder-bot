package vn.botnhacviec.newswatch.service.impl;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.briefing.service.MorningMessageService;
import vn.botnhacviec.briefing.service.MorningPart.Held;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.NoticeTopic;
import vn.botnhacviec.feature.dto.NoticeSent;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.newswatch.constants.DigestTime;
import vn.botnhacviec.newswatch.constants.NewsTopic;
import vn.botnhacviec.newswatch.constants.NewsWatchConstants;
import vn.botnhacviec.newswatch.constants.NewsWatchMessages;
import vn.botnhacviec.newswatch.dto.Reader;
import vn.botnhacviec.newswatch.dto.Story;
import vn.botnhacviec.newswatch.repository.NewsReaderRepository;
import vn.botnhacviec.newswatch.repository.NewsRepository;
import vn.botnhacviec.newswatch.service.NewsDigestService;
import vn.botnhacviec.newswatch.utils.NewsPicker;
import vn.botnhacviec.newswatch.utils.NewsView;
import vn.botnhacviec.newswatch.utils.NightRest;
import vn.botnhacviec.user.domain.AppUser;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
public class NewsDigestServiceImpl implements NewsDigestService {

    private final NewsRepository news;
    private final NewsReaderRepository readers;
    private final UserNotificationService notifications;
    private final MorningMessageService mornings;
    private final TimeProvider time;
    private final TransactionTemplate tx;
    private final ApplicationEventPublisher events;

    public NewsDigestServiceImpl(NewsRepository news, NewsReaderRepository readers, UserNotificationService notifications, MorningMessageService mornings,
            TimeProvider time, TransactionTemplate tx, ApplicationEventPublisher events) {
        this.news = news;
        this.readers = readers;
        this.notifications = notifications;
        this.mornings = mornings;
        this.time = time;
        this.tx = tx;
        this.events = events;
    }

    /**
     * Một bản gom sắp gửi.
     *
     * @param readers các chủ đề chưa nhận bản này
     * @param slot    ngày và giờ của bản gom, để mỗi bản chỉ gửi một lần
     * @param lines   mỗi chủ đề nhiều nhất mấy dòng
     */
    private record Edition(List<Reader> readers, String slot, String title, List<Story> stories, int lines) {

        long userId() {
            return readers.getFirst().userId();
        }

        LocalDate day() {
            return LocalDate.parse(slot.substring(0, slot.indexOf('/')));
        }

        /** Bản trước đó, để trả lại khi gửi hỏng. */
        String before() {
            return readers.stream().anyMatch(Reader::justOn) ? null : readers.getFirst().digestSlot();
        }
    }

    /** more là sau lần này vẫn còn tin chưa gửi. */
    private record Choice(Map<NewsTopic, List<Story>> chosen, boolean more) {

        List<Story> stories() {
            return chosen.values().stream().flatMap(List::stream).toList();
        }
    }

    // ------------------------------------------------------------------ tới giờ thì gửi

    /**
     * Một tin nhắn cho mọi chủ đề đang bật, gửi sau giờ yên lặng nếu còn trong khung giờ của bản gom.
     * Chủ đề vừa bật thì gửi ngay tin 24 giờ qua, để thấy là đang chạy chứ không phải ngồi đợi tới bản gom sau.
     */
    @Override
    public Outcome send(AppUser user, List<Reader> mine, List<Story> recent, Instant now) {
        LocalDateTime local = LocalDateTime.ofInstant(now, user.zone());
        boolean first = mine.stream().anyMatch(Reader::justOn);
        if (!first && NightRest.resting(user, local.toLocalTime())) return Outcome.NOTHING;
        var due = DigestTime.due(local);
        // Lát nữa có tin buổi sáng thì bản này đi chung với nó
        if (!first && due.filter(d -> d == DigestTime.MORNING).isPresent() && mornings.coming(user, local)) return Outcome.NOTHING;
        String slot = slot(local, due.map(DigestTime::hour).orElse(NewsWatchConstants.JUST_ON));
        var waiting = mine.stream().filter(r -> r.justOn() || due.isPresent() && !slot.equals(r.digestSlot())).toList();
        if (waiting.isEmpty()) return Outcome.NOTHING;
        String title = first ? NewsWatchMessages.TODAY : due.orElseThrow().title().formatted(VnFormat.dayMonth(local.toLocalDate()));
        var stories = since(recent, now.minus(first ? NewsWatchConstants.TODAY : NewsWatchConstants.DIGEST_LOOK_BACK));
        var held = hold(new Edition(waiting, slot, title, stories, NewsWatchConstants.DIGEST_LINES), now);
        if (held.isEmpty()) return Outcome.NOTHING;
        boolean ok = notifications.send(user.getId(), held.get().message());
        (ok ? held.get().onSent() : held.get().onFailed()).run();
        return ok ? Outcome.SENT : Outcome.FAILED;
    }

    @Override
    public Optional<Held> holdMorning(AppUser user, Instant now) {
        String slot = slot(LocalDateTime.ofInstant(now, user.zone()), DigestTime.MORNING.hour());
        var waiting = readers.find(user.getId()).stream().filter(r -> r.enabled() && !r.justOn() && !slot.equals(r.digestSlot())).toList();
        if (waiting.isEmpty()) return Optional.empty();
        Instant from = now.minus(NewsWatchConstants.DIGEST_LOOK_BACK);
        var recent = since(news.findStories(now.minus(NewsWatchConstants.TODAY).getEpochSecond()), from);
        return hold(new Edition(waiting, slot, NewsWatchMessages.MORNING_PART, recent, NewsWatchConstants.MORNING_LINES), now);
    }

    private static String slot(LocalDateTime local, int hour) {
        return local.toLocalDate() + "/" + hour;
    }

    private static List<Story> since(List<Story> stories, Instant from) {
        return stories.stream().filter(s -> NewsPicker.newest(s) >= from.getEpochSecond()).toList();
    }

    /** Giành quyền trước khi gửi, để khởi động lại giữa chừng không gửi hai lần. Gửi hỏng thì trả lại để lần sau gửi. */
    private Optional<Held> hold(Edition edition, Instant now) {
        long userId = edition.userId();
        var choice = choose(userId, edition.readers(), edition.stories(), edition.lines());
        boolean mine = Boolean.TRUE.equals(tx.execute(s -> {
            if (!readers.claimDigest(userId, edition.slot())) return false;
            claim(userId, choice.stories(), now);
            return true;
        }));
        if (!mine || choice.stories().isEmpty()) return Optional.empty();
        return Optional.of(new Held(NewsView.digest(edition.title(), choice.chosen(), choice.more()),
                () -> events.publishEvent(new NoticeSent(userId, NoticeTopic.NEWS, edition.day())),
                () -> tx.executeWithoutResult(s -> {
                    choice.stories().forEach(story -> readers.release(userId, story.id()));
                    readers.releaseDigest(userId, edition.before());
                })));
    }

    private void claim(long userId, List<Story> stories, Instant now) {
        stories.forEach(story -> readers.claim(userId, story.id(), NewsWatchConstants.DIGEST, now.getEpochSecond()));
    }

    private Choice choose(long userId, List<Reader> mine, List<Story> stories, int lines) {
        Set<Long> had = readers.findSent(userId);
        Map<NewsTopic, List<Story>> chosen = new EnumMap<>(NewsTopic.class);
        long waiting = 0;
        for (Reader reader : mine) {
            var unsent = stories.stream().filter(s -> s.topic() == reader.topic() && !had.contains(s.id()) && NewsPicker.listed(s)).toList();
            var picked = NewsPicker.pick(unsent).stream().limit(lines).toList();
            waiting += unsent.size() - picked.size();
            if (!picked.isEmpty()) chosen.put(reader.topic(), picked);
        }
        return new Choice(chosen, waiting > 0);
    }

    // ------------------------------------------------------------------ khi được hỏi

    @Override
    public Optional<OutgoingMessage> today(long userId, Set<NewsTopic> topics) {
        Instant now = time.now();
        var stories = news.findStories(now.minus(NewsWatchConstants.TODAY).getEpochSecond());
        Map<NewsTopic, List<Story>> chosen = new EnumMap<>(NewsTopic.class);
        for (NewsTopic topic : topics) {
            var picked = NewsPicker.pick(stories.stream().filter(s -> s.topic() == topic).toList());
            if (!picked.isEmpty()) chosen.put(topic, picked);
        }
        if (chosen.isEmpty()) return Optional.empty();
        // Tin vừa xem ở đây thì bản gom sau và nút Xem thêm không nhắc lại
        tx.executeWithoutResult(s -> claim(userId, chosen.values().stream().flatMap(List::stream).toList(), now));
        boolean more = !choose(userId, enabled(userId, topics), stories, NewsWatchConstants.DIGEST_LINES).stories().isEmpty();
        return Optional.of(NewsView.digest(NewsWatchMessages.TODAY, chosen, more));
    }

    @Override
    public Optional<OutgoingMessage> more(long userId, Set<NewsTopic> topics) {
        Instant now = time.now();
        var choice = choose(userId, enabled(userId, topics), news.findStories(now.minus(NewsWatchConstants.TODAY).getEpochSecond()),
                NewsWatchConstants.DIGEST_LINES);
        if (choice.stories().isEmpty()) return Optional.empty();
        tx.executeWithoutResult(s -> claim(userId, choice.stories(), now));
        return Optional.of(NewsView.digest(NewsWatchMessages.MORE, choice.chosen(), choice.more()));
    }

    private List<Reader> enabled(long userId, Set<NewsTopic> topics) {
        return readers.find(userId).stream().filter(r -> r.enabled() && topics.contains(r.topic())).toList();
    }
}
