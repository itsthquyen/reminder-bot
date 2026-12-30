package vn.botnhacviec.ainews;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.botnhacviec.ainews.constants.AiNewsConstants;
import vn.botnhacviec.ainews.constants.NewsSource;
import vn.botnhacviec.ainews.dto.NewsItem;
import vn.botnhacviec.ainews.service.impl.NewsFetcherImpl;
import vn.botnhacviec.ainews.utils.NewsReader;
import vn.botnhacviec.ainews.utils.NewsScorer;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Comparator;

/** Gọi các nguồn thật và in điểm từng tin, để chỉnh cách chấm. Không chạy mặc định: mvn test -Dtest=AiNewsLiveTest -Dai.news.live=14 */
class AiNewsLiveTest {

    @Test
    @EnabledIfSystemProperty(named = "ai.news.live", matches = "\\d+")
    void scoresRealNews() {
        Instant since = Instant.now().minus(Duration.ofDays(Integer.getInteger("ai.news.live")));
        var fetcher = new NewsFetcherImpl();
        Arrays.stream(NewsSource.values()).parallel().map(source -> {
            var out = new StringBuilder();
            try {
                var page = fetcher.fetch(source.url(), null, null);
                var items = page.ok() ? NewsReader.read(source, page.body()) : java.util.List.<NewsItem>of();
                out.append("== ").append(source).append(page.ok() ? "" : " HỎNG").append(" · ").append(items.size()).append(" bài, thiếu ngày ")
                        .append(items.stream().filter(i -> i.at() == null).count()).append('\n');
                items.stream().filter(i -> i.at() == null || i.at().isAfter(since)).sorted(Comparator.comparing((NewsItem i) -> i.at() == null ? Instant.EPOCH : i.at())
                        .reversed()).limit(12).map(i -> i.title() != null ? i : NewsReader.page(i, fetcher.fetch(i.link(), null, null).body())).forEach(i -> {
                    if (i == null) {
                        out.append("  ?? không lấy được tiêu đề\n");
                        return;
                    }
                    var score = NewsScorer.score(source, i);
                    out.append(score.points() >= AiNewsConstants.BIG ? "  🚨 " : "     ").append(score.points()).append(' ').append(score.tag()).append(" | ").append(i.title())
                            .append(NewsScorer.aboutAi(source, i.title()) ? "" : "  (không về AI, bỏ)").append('\n');
                });
            } catch (Exception e) {
                out.append("== ").append(source).append(" LỖI ").append(e).append('\n');
            }
            return out.toString();
        }).forEach(System.out::print);
    }
}
