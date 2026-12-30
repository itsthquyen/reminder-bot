package vn.botnhacviec.ainews.constants;

import java.time.Duration;
import java.util.List;
import java.util.Set;

/** Ngưỡng điểm, giới hạn và giờ của phần theo dõi tin AI. */
public final class AiNewsConstants {

    // Điểm
    public static final int BIG = 5;
    public static final int OFFICIAL_POINTS = 3;
    public static final int BLOG_POINTS = 1;
    public static final int RELEASE_POINTS = 3;
    public static final int NAME_POINTS = 1;
    public static final int SERIOUS_POINTS = 2;
    public static final int GUIDE_POINTS = -4;
    public static final int SPREAD_POINTS = 3;
    /** Hãng lớn có model mới trên OpenRouter thì báo ngay, hãng nhỏ thì vào bản gom. */
    public static final int BIG_MODEL_POINTS = 5;
    public static final int SMALL_MODEL_POINTS = 2;
    public static final int INCIDENT_POINTS = 5;
    /** Bấy nhiêu nguồn khác nhau cùng đưa trong khoảng này thì là chuyện lớn. */
    public static final int SPREAD_SOURCES = 3;
    public static final Duration SPREAD_WITHIN = Duration.ofHours(6);
    public static final Set<String> BIG_VENDORS = Set.of("openai", "anthropic", "google", "x-ai", "meta-llama", "meta", "deepseek", "qwen", "mistralai");

    // Gộp tin trùng
    public static final Duration SAME_STORY_WITHIN = Duration.ofHours(48);
    public static final double SAME_WORDS = 0.5;
    public static final int MIN_SAME_WORDS = 3;

    // Đọc nguồn
    public static final Duration TIMEOUT = Duration.ofSeconds(15);
    public static final int MAX_BYTES = 4 * 1024 * 1024;
    public static final int MAX_TITLE_PAGES = 5;
    public static final int MAX_TITLE = 300;
    public static final int MAX_EXCERPT = 1500;
    public static final int MAX_LINK = 1000;
    public static final int MAX_ARTICLES = 300;
    public static final int MAX_BACKOFF_MINUTES = 60;
    public static final String AGENT = "Mozilla/5.0 (compatible; feed-reader)";
    /** Bài đăng lâu hơn mức này mới thấy thì chỉ ghi nhớ, không gửi. */
    public static final Duration OLD_NEWS = Duration.ofHours(48);
    /** Hỏng hoặc im quá mức này thì báo chủ bot. Vài hãng nghỉ lễ cả tháng nên mức im để rộng. */
    public static final Duration BROKEN_AFTER = Duration.ofHours(24);
    public static final Duration SILENT_AFTER = Duration.ofDays(30);
    public static final Duration KEEP = Duration.ofDays(60);

    // Gửi
    public static final int MAX_NOW_PER_DAY = 6;
    public static final int MAX_NOW_PER_HOUR = 2;
    public static final int MAX_EVERYTHING_PER_DAY = 40;
    public static final int MAX_EVERYTHING_PER_HOUR = 6;
    /** Tin chờ qua đêm vẫn còn đáng báo trong khoảng này. */
    public static final Duration STILL_FRESH = Duration.ofHours(18);
    public static final List<Integer> DIGEST_HOURS = List.of(12, 20);
    /** Trễ quá mức này thì bỏ bản gom đó. */
    public static final int DIGEST_WINDOW_MINUTES = 90;
    public static final int DIGEST_LINES = 10;
    public static final Duration DIGEST_LOOK_BACK = Duration.ofHours(24);
    public static final int LESS_TO_MUTE = 3;
    public static final int MAX_WORDS = 20;
    public static final int MAX_WORD = 40;
    public static final int MIN_WORD = 2;

    public static final String NOW = "NOW";
    public static final String WORD = "WORD";
    public static final String DIGEST = "DIGEST";
    public static final String LESS = "less";
    public static final String SAVE = "save";

    // Tóm tắt bằng AI
    public static final int SUMMARY_LOWEST_SCORE = 3;
    public static final int MAX_SUMMARY = 400;
    public static final int MAX_SUMMARIES_PER_ROUND = 5;

    private AiNewsConstants() {
    }
}
