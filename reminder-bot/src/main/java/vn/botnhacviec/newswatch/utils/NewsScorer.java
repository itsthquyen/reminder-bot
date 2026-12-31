package vn.botnhacviec.newswatch.utils;

import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.newswatch.constants.NewsEvent;
import vn.botnhacviec.newswatch.constants.NewsSource;
import vn.botnhacviec.newswatch.constants.NewsSource.Tier;
import vn.botnhacviec.newswatch.constants.NewsTag;
import vn.botnhacviec.newswatch.constants.NewsTopic;
import vn.botnhacviec.newswatch.constants.NewsWatchMessages;
import vn.botnhacviec.newswatch.constants.NewsWordPatterns;
import vn.botnhacviec.newswatch.dto.Score;
import vn.botnhacviec.newswatch.dto.StoryArticle;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;

import static vn.botnhacviec.newswatch.constants.NewsWatchConstants.*;

/** Chấm điểm một chuyện bằng quy tắc rõ ràng, để trả lời được vì sao tin được báo ngay. */
public final class NewsScorer {

    private static final Set<NewsEvent> MILD = EnumSet.of(NewsEvent.PROTEST, NewsEvent.SANCTION, NewsEvent.LAW, NewsEvent.BAN);

    private NewsScorer() {
    }

    /** ongoing trả lời: việc này đã được nói nhiều từ trước, bài mới chỉ là diễn biến tiếp, phải không. */
    public static Score score(NewsTopic topic, List<StoryArticle> articles, Predicate<NewsEvent> ongoing) {
        return topic == NewsTopic.AI ? ai(articles) : politics(articles, ongoing);
    }

    /** Chuyên mục chung có lẫn tin ngoài chủ đề. */
    public static boolean onTopic(NewsSource source, String title) {
        Pattern about = source.topic() == NewsTopic.AI ? NewsWordPatterns.ABOUT_AI
                : source.tier() == Tier.LOCAL ? NewsWordPatterns.ABOUT_POLITICS : NewsWordPatterns.ABOUT_POLITICS_ENGLISH;
        String said = lower(title);
        return !source.mixed() || about.matcher(said).find() && !(source.topic() == NewsTopic.POLITICS && NewsWordPatterns.NOT_POLITICS.matcher(said).find());
    }

    private static String lower(String title) {
        return TextNormalizer.lower(TextNormalizer.nfc(title));
    }

    /** Lúc nhiều nhất có mấy báo cùng đưa trong một khoảng ngắn. Không giảm khi thời gian trôi, để tin chờ qua đêm không mất điểm. */
    static int papers(NewsTopic topic, List<StoryArticle> articles) {
        return articles.stream().mapToInt(first -> (int) articles.stream()
                .filter(a -> a.seenAt() >= first.seenAt() && a.seenAt() <= first.seenAt() + topic.spread().toSeconds())
                .map(a -> a.source().shown()).distinct().count()).max().orElse(0);
    }

    private static int spread(int papers) {
        if (papers >= MANY_PAPERS) return MANY_PAPERS_POINTS;
        return papers >= SOME_PAPERS ? SOME_PAPERS_POINTS : papers >= TWO_PAPERS ? TWO_PAPERS_POINTS : 0;
    }

    // ------------------------------------------------------------------ AI

    private static Score ai(List<StoryArticle> articles) {
        Score best = articles.stream().map(NewsScorer::article).max(Comparator.comparingInt(Score::points)).orElseThrow();
        int papers = papers(NewsTopic.AI, articles), extra = Math.max(spread(papers), papers >= SOME_PAPERS ? SOME_PAPERS_AI_POINTS : 0);
        if (best.tag() == NewsTag.INCIDENT) return best;
        // Chỉ có báo Việt đưa lại, chưa thấy trang gốc hay báo chuyên ngành: chưa đủ để báo ngay
        boolean retold = papers < SOME_PAPERS && articles.stream().allMatch(a -> a.source().tier() == Tier.LOCAL);
        List<String> why = new ArrayList<>(best.reasons().isEmpty() ? List.of() : List.of(best.reasons()));
        if (extra > 0) why.add(NewsWatchMessages.WHY_SPREAD.formatted(papers));
        int points = best.points() + extra;
        return new Score(retold ? Math.min(points, BIG - 1) : points, best.tag(), String.join(", ", why), false);
    }

    private static Score article(StoryArticle article) {
        Tier tier = article.source().tier();
        if (tier == Tier.STATUS) return new Score(INCIDENT_POINTS, NewsTag.INCIDENT, NewsWatchMessages.WHY_INCIDENT, false);
        if (tier == Tier.MODELS) {
            String path = article.link().substring(article.link().indexOf("/", "https://".length()) + 1);
            boolean big = BIG_VENDORS.contains(path.split("/")[0]);
            return new Score(big ? BIG_MODEL_POINTS : SMALL_MODEL_POINTS, NewsTag.MODEL, big ? NewsWatchMessages.WHY_BIG_MODEL : NewsWatchMessages.WHY_MODEL,
                    false);
        }
        String title = lower(article.title());
        boolean official = tier == Tier.OFFICIAL;
        int points = official ? OFFICIAL_POINTS : tier == Tier.BLOG ? BLOG_POINTS : 0;
        List<String> why = new ArrayList<>(official ? List.of(NewsWatchMessages.WHY_OFFICIAL) : List.of());
        NewsTag tag = NewsTag.OTHER;
        if (official || NewsWordPatterns.NAMES.matcher(title).find()) {
            points += NAME_POINTS;
            why.add(NewsWatchMessages.WHY_NAME);
        }
        var event = Arrays.stream(NewsEvent.values()).filter(e -> e.serious(NewsTopic.AI) && e.in(title)).findFirst();
        if (event.isPresent()) {
            points += SERIOUS_POINTS;
            tag = event.get().tag();
            why.add(tag.shown());
        }
        if (NewsEvent.RELEASE.in(title) || official && NewsWordPatterns.STARTS_WITH_MODEL.matcher(title).find()) {
            points += RELEASE_POINTS;
            tag = NewsTag.RELEASE;
            why.add(tag.shown());
        }
        if (NewsWordPatterns.GUIDE.matcher(title).find()) {
            points += GUIDE_POINTS;
            tag = NewsTag.GUIDE;
            why.add(tag.shown());
        }
        return new Score(points, tag, String.join(", ", why), false);
    }

    // ------------------------------------------------------------------ chính trị

    private static Score politics(List<StoryArticle> articles, Predicate<NewsEvent> ongoing) {
        List<String> titles = articles.stream().map(a -> lower(a.title())).toList();
        int papers = papers(NewsTopic.POLITICS, articles), extra = spread(papers);
        List<String> why = new ArrayList<>(extra > 0 ? List.of(NewsWatchMessages.WHY_SPREAD.formatted(papers)) : List.of());
        int points = POLITICS_POINTS + extra;
        if (2 * count(titles, NewsWordPatterns.CEREMONY) >= titles.size())
            return new Score(points + CEREMONY_POINTS, NewsTag.CEREMONY, String.join(", ", why), false);
        if (titles.stream().allMatch(NewsWordPatterns::soft))
            return new Score(points + SOFT_POINTS, NewsTag.SOFT, String.join(", ", why), false);
        NewsEvent event = mainEvent(titles);
        if (event == null) return new Score(points, NewsTag.OTHER, String.join(", ", why), false);
        why.add(event.tag().shown());
        boolean breaking = titles.stream().anyMatch(t -> reports(event, t)) && !ongoing.test(event);
        if (breaking) {
            points += MILD.contains(event) ? MILD_EVENT_POINTS : NEW_EVENT_POINTS;
            why.add(NewsWatchMessages.WHY_NEW);
        }
        return new Score(points, event.tag(), String.join(", ", why), breaking);
    }

    /** Tiêu đề tường thuật chính việc này, không phải lời bình luận hay bối cảnh. Biểu tình thì lúc nào cũng là phản đối điều gì đó. */
    private static boolean reports(NewsEvent event, String title) {
        boolean talk = event != NewsEvent.PROTEST && NewsWordPatterns.REACTION.matcher(title).find();
        return !talk && event.in(NewsWordPatterns.BACKGROUND.matcher(title).replaceFirst(""));
    }

    private static long count(List<String> titles, Pattern pattern) {
        return titles.stream().filter(t -> pattern.matcher(t).find()).count();
    }

    /** Sự việc được nhiều tiêu đề tường thuật nhất, rồi mới tới nhắc tới nhiều nhất, ít nhất ở một nửa. Null khi không có. */
    private static NewsEvent mainEvent(List<String> titles) {
        return Arrays.stream(NewsEvent.values()).filter(e -> e.serious(NewsTopic.POLITICS) && 2 * titles.stream().filter(e::in).count() >= titles.size())
                .max(Comparator.comparingLong((NewsEvent e) -> titles.stream().filter(t -> reports(e, t)).count())
                        .thenComparingLong(e -> titles.stream().filter(e::in).count()).thenComparing(Comparator.reverseOrder())).orElse(null);
    }
}
