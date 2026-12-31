package vn.botnhacviec.newswatch.utils;

import vn.botnhacviec.newswatch.constants.NewsTag;
import vn.botnhacviec.newswatch.constants.NewsTopic;
import vn.botnhacviec.newswatch.constants.NewsWatchConstants;
import vn.botnhacviec.newswatch.dto.Story;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Chọn tin cho bản gom: đáng chú ý trước, bỏ bài bên lề, không để một điểm nóng chiếm hết chỗ. */
public final class NewsPicker {

    public static final Comparator<Story> IMPORTANT = Comparator.comparingInt(Story::score).thenComparingInt(s -> s.papers().size())
            .thenComparingLong(Story::firstAt).reversed();
    private static final Set<NewsTag> LEFT_OUT = Set.of(NewsTag.INCIDENT, NewsTag.GUIDE, NewsTag.SOFT);

    private NewsPicker() {
    }

    public static List<Story> pick(List<Story> stories) {
        List<Story> out = new ArrayList<>();
        List<Set<String>> places = new ArrayList<>();
        int singles = 0;
        for (Story story : stories.stream().filter(NewsPicker::listed).sorted(IMPORTANT).toList()) {
            var here = places(story);
            if (places.stream().filter(p -> meets(p, here)).count() >= story.topic().samePlaceLines()) continue;
            if (story.topic() == NewsTopic.POLITICS && single(story) && ++singles > NewsWatchConstants.MAX_SINGLE_LINES) continue;
            out.add(story);
            places.add(here);
            if (out.size() == NewsWatchConstants.DIGEST_LINES) break;
        }
        return out;
    }

    /** Lúc có bài mới nhất của chuyện này. */
    public static long newest(Story story) {
        return story.articles().stream().mapToLong(a -> Math.min(a.publishedAt(), a.seenAt())).max().orElse(0);
    }

    private static boolean single(Story story) {
        return !story.breaking() && story.papers().size() == 1;
    }

    /** Tin chính trị chỉ có báo nước ngoài đưa thì phải đủ nhiều báo mới đáng một dòng tiếng Anh. */
    public static boolean listed(Story story) {
        if (LEFT_OUT.contains(story.tag()) || story.score() <= 0) return false;
        return story.topic() == NewsTopic.AI || story.inVietnamese() || story.papers().size() >= NewsWatchConstants.MANY_PAPERS;
    }

    /** Các nước đang nói tới, trừ những nước có mặt trong quá nhiều tin. */
    private static Set<String> places(Story story) {
        var out = new HashSet<>(EventReader.read(LeadArticle.of(story).title()).places());
        out.removeAll(NewsWatchConstants.EVERYWHERE);
        return out;
    }

    private static boolean meets(Set<String> one, Set<String> two) {
        return one.stream().anyMatch(two::contains);
    }

    /** Diễn biến tiếp của một điểm nóng vừa báo ngay: để dành cho bản gom. Việc đáng kể vừa xảy ra ở đó thì vẫn báo. */
    public static boolean moreOfTheSame(Story story, List<Story> alerted) {
        if (story.topic() != NewsTopic.POLITICS || story.breaking()) return false;
        var here = places(story);
        return alerted.stream().anyMatch(a -> a.topic() == story.topic() && meets(places(a), here));
    }
}
