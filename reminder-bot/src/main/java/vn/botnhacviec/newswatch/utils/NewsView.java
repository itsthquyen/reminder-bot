package vn.botnhacviec.newswatch.utils;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.channel.OutgoingMessage.Link;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.FeatureRouterService;
import vn.botnhacviec.newswatch.constants.NewsSource.Tier;
import vn.botnhacviec.newswatch.constants.NewsTopic;
import vn.botnhacviec.newswatch.constants.NewsWatchConstants;
import vn.botnhacviec.newswatch.constants.NewsWatchMessages;
import vn.botnhacviec.newswatch.dto.Story;
import vn.botnhacviec.newswatch.dto.StoryArticle;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Viết tin thành tin nhắn. Tiêu đề là chữ bấm được, kênh nào không có thì địa chỉ nằm ngay dưới. */
public final class NewsView {

    private static final String BUTTON = FeatureRouterService.BUTTON_PREFIX + FeatureKind.NEWS_WATCH.key() + ":";

    private NewsView() {
    }

    /**
     * Tin báo ngay của một chuyện, kèm nút.
     *
     * @param lead    bài đại diện; nút mang theo mã bài này để bấm rồi tin vẫn y nguyên
     * @param excerpt đoạn giới thiệu của bài đại diện, lấy từ chính nguồn
     * @param posted  giờ đăng theo giờ người nhận
     */
    public static OutgoingMessage one(Story story, StoryArticle lead, String excerpt, LocalDateTime posted, LocalDate today) {
        String detail = story.summary() != null ? story.summary() : lead.source().tier() == Tier.LOCAL ? brief(excerpt) : "";
        String title = headline(story, lead);
        String text = NewsWatchMessages.ONE.formatted(story.topic().shown(), lead.source().shown(), title,
                detail.isBlank() ? "" : NewsWatchMessages.DETAIL.formatted(detail),
                NewsWatchMessages.POSTED.formatted(VnFormat.when(posted, today)), carried(story)) + (story.titleVi() == null ? "" : NewsWatchMessages.BY_AI);
        var less = new Button(NewsWatchMessages.LESS_BUTTON, BUTTON + NewsWatchConstants.LESS + ":" + story.id() + ":" + lead.id());
        var save = new Button(NewsWatchMessages.SAVE_BUTTON, BUTTON + NewsWatchConstants.SAVE + ":" + story.id() + ":" + lead.id());
        return new OutgoingMessage(text, List.of(List.of(less, save))).withLinks(List.of(new Link(title, lead.link())));
    }

    private static String carried(Story story) {
        var papers = story.papers();
        if (papers.size() < 2) return "";
        int shown = Math.min(papers.size(), NewsWatchConstants.SHOWN_PAPERS);
        return NewsWatchMessages.CARRIED.formatted(papers.size(), String.join(", ", papers.subList(0, shown)))
                + (papers.size() > shown ? NewsWatchMessages.AND_MORE.formatted(papers.size() - shown) : "");
    }

    /** Cắt ở chỗ hết từ để câu không bị đứt giữa chữ. */
    private static String brief(String excerpt) {
        if (excerpt.length() <= NewsWatchConstants.SHOWN_EXCERPT) return excerpt;
        int end = excerpt.lastIndexOf(' ', NewsWatchConstants.SHOWN_EXCERPT);
        return excerpt.substring(0, end < 0 ? NewsWatchConstants.SHOWN_EXCERPT : end) + "…";
    }

    /** Nhiều tin lớn cùng lúc, thường là sau giờ yên lặng. */
    public static OutgoingMessage many(NewsTopic topic, List<Story> stories) {
        return linked(NewsWatchMessages.MANY.formatted(stories.size(), topic.shown()) + lines(stories), stories);
    }

    /** Bản gom, mỗi chủ đề một phần. more là còn tin khác để xem thêm. */
    public static OutgoingMessage digest(String title, Map<NewsTopic, List<Story>> chosen, boolean more) {
        var text = new StringBuilder(title);
        chosen.forEach((topic, stories) -> text.append(NewsWatchMessages.SECTION.formatted(topic.icon(), topic.shown().toUpperCase(Locale.ROOT)))
                .append(lines(stories)));
        var all = chosen.values().stream().flatMap(List::stream).toList();
        if (all.stream().anyMatch(s -> !LeadArticle.of(s).title().equals(headline(s)))) text.append(NewsWatchMessages.BY_AI_SOME);
        var message = linked(text.toString(), all);
        if (!more) return message;
        return new OutgoingMessage(message.text(), List.of(List.of(new Button(NewsWatchMessages.MORE_BUTTON, BUTTON + NewsWatchConstants.MORE))))
                .withLinks(message.links());
    }

    /** Câu trả lời cho người chưa bật, kèm nút để bật luôn các chủ đề này. */
    public static OutgoingMessage offer(String text, Set<NewsTopic> topics) {
        String data = BUTTON + NewsWatchConstants.TURN_ON + (topics.size() > 1 ? "" : topics.iterator().next());
        return new OutgoingMessage(text, List.of(List.of(new Button(NewsWatchMessages.ON_BUTTON, data))));
    }

    private static OutgoingMessage linked(String text, List<Story> stories) {
        return OutgoingMessage.of(text).withLinks(stories.stream().map(s -> new Link(headline(s), LeadArticle.of(s).link())).toList());
    }

    /** Tiêu đề tiếng Việt nếu có. Đã có báo Việt đưa thì dùng tiêu đề của báo đó. */
    private static String headline(Story story, StoryArticle lead) {
        return story.titleVi() == null || lead.source().tier() == Tier.LOCAL ? lead.title() : story.titleVi();
    }

    public static String headline(Story story) {
        return headline(story, LeadArticle.of(story));
    }

    private static String lines(List<Story> stories) {
        var out = new StringBuilder();
        for (Story story : stories) {
            int others = story.papers().size() - 1;
            out.append(NewsWatchMessages.LINE.formatted(headline(story),
                    LeadArticle.of(story).source().shown() + (others > 0 ? NewsWatchMessages.MORE_PAPERS.formatted(others) : "")));
        }
        return out.toString();
    }
}
