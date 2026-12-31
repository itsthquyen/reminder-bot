package vn.botnhacviec.newswatch.utils;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import vn.botnhacviec.newswatch.constants.NewsSource;
import vn.botnhacviec.newswatch.constants.NewsTag;
import vn.botnhacviec.newswatch.constants.NewsTopic;
import vn.botnhacviec.newswatch.dto.Story;
import vn.botnhacviec.newswatch.dto.StoryArticle;
import vn.botnhacviec.newswatch.dto.VietnameseText;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Phần AI viết chỉ được dùng khi đúng khuôn và không có con số lạ. */
class VietnameseReplyTest {

    private static final String ORIGINAL = "SpaceX raises $1.5 billion as Grok 5 launches in 40 countries The company said on Tuesday";

    @Test
    void readsTwoLinesAndForgivesALabel() {
        assertThat(VietnameseReply.read("SpaceX gọi vốn 1,5 tỷ đô la, Grok 5 ra mắt ở 40 nước\nCông ty cho biết hôm thứ Ba.", ORIGINAL))
                .contains(new VietnameseText("SpaceX gọi vốn 1,5 tỷ đô la, Grok 5 ra mắt ở 40 nước", "Công ty cho biết hôm thứ Ba."));
        assertThat(VietnameseReply.read("Dòng 1: Grok 5 ra mắt\n\nDòng 2: Công ty cho biết hôm thứ Ba.", ORIGINAL))
                .contains(new VietnameseText("Grok 5 ra mắt", "Công ty cho biết hôm thứ Ba."));
        assertThat(VietnameseReply.read("40 nước có Grok 5", ORIGINAL)).as("số đứng đầu tiêu đề không phải số thứ tự").contains(new VietnameseText("40 nước có Grok 5", null));
    }

    @Test
    void aWrongNumberInTheSummaryOnlyDropsTheSummary() {
        assertThat(VietnameseReply.read("Grok 5 ra mắt\nCông ty gọi được 2,5 tỷ đô la trong vòng này.", ORIGINAL)).contains(new VietnameseText("Grok 5 ra mắt", null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"KHONG", "", "Grok 6 ra mắt", "Đây là bản dịch:\nGrok 5 ra mắt\nCông ty cho biết hôm thứ Ba.", "KHONG hiểu"})
    void anythingElseIsThrownAway(String answer) {
        assertThat(VietnameseReply.read(answer, ORIGINAL)).isEmpty();
    }

    @Test
    void summaryWithInventedNumbersIsDropped() {
        assertThat(VietnameseReply.numbersKnown("Rẻ hơn 50% và có 2 bản", "The model is 50% cheaper and ships in 2 sizes")).isTrue();
        assertThat(VietnameseReply.numbersKnown("Rẻ hơn 70%", "The model is 50% cheaper")).isFalse();
    }

    private static Story story(String titleVi, NewsSource... sources) {
        return new Story(1, NewsTopic.AI, NewsTag.RELEASE, 7, "", false, 0, 0L, titleVi, "Tóm tắt.",
                java.util.Arrays.stream(sources).map(s -> new StoryArticle(1, 1, s, "https://a.vn/" + s, "Title from " + s, 0, 0)).toList());
    }

    @Test
    void readersSeeTheVietnameseTitleAndWhoWroteIt() {
        var story = story("Tiêu đề tiếng Việt", NewsSource.OPENAI);
        var digest = NewsView.digest("Bản gom", Map.of(NewsTopic.AI, List.of(story)), false);
        assertThat(digest.text()).contains("• Tiêu đề tiếng Việt", "do AI viết").doesNotContain("Title from");
        assertThat(digest.links().getFirst().shown()).as("tiêu đề tiếng Việt vẫn mở bài gốc").isEqualTo("Tiêu đề tiếng Việt");
        var one = NewsView.one(story, LeadArticle.of(story), "", LocalDate.of(2026, 12, 30).atTime(9, 0), LocalDate.of(2026, 12, 30));
        assertThat(one.text()).contains("Tiêu đề tiếng Việt", "Tóm tắt.", "do AI viết lại");
        var plain = NewsView.digest("Bản gom", Map.of(NewsTopic.AI, List.of(story(null, NewsSource.OPENAI))), false);
        assertThat(plain.text()).contains("Title from OPENAI").doesNotContain("do AI viết");
    }
}
