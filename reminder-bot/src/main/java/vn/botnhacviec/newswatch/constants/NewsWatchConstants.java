package vn.botnhacviec.newswatch.constants;

import java.time.Duration;
import java.time.LocalTime;
import java.util.Set;

/** Ngưỡng điểm, giới hạn và giờ của phần theo dõi tin nóng. */
public final class NewsWatchConstants {

    /** Từ mức này thì báo ngay. */
    public static final int BIG = 5;

    // Bao nhiêu báo cùng đưa trong ít giờ là thước đo chính, vì không phải đoán xem tin nào quan trọng
    public static final int TWO_PAPERS = 2;
    public static final int SOME_PAPERS = 3;
    public static final int MANY_PAPERS = 5;
    public static final int TWO_PAPERS_POINTS = 2;
    public static final int SOME_PAPERS_POINTS = 3;
    public static final int MANY_PAPERS_POINTS = 5;

    // Điểm tin AI
    /** Ba báo cùng nói về một hãng lớn là đủ báo ngay: báo công nghệ ít khi cùng viết một chuyện nhỏ. */
    public static final int SOME_PAPERS_AI_POINTS = 4;
    public static final int OFFICIAL_POINTS = 3;
    public static final int BLOG_POINTS = 1;
    public static final int RELEASE_POINTS = 3;
    public static final int NAME_POINTS = 1;
    public static final int SERIOUS_POINTS = 2;
    public static final int GUIDE_POINTS = -4;
    /** Hãng lớn có model mới trên OpenRouter thì báo ngay, hãng nhỏ thì vào bản gom. */
    public static final int BIG_MODEL_POINTS = 5;
    public static final int SMALL_MODEL_POINTS = 2;
    public static final int INCIDENT_POINTS = 5;
    public static final Set<String> BIG_VENDORS = Set.of("openai", "anthropic", "google", "x-ai", "meta-llama", "meta", "deepseek", "qwen", "mistralai");

    // Điểm tin chính trị: không cộng trừ theo tên người, đảng hay nước nào
    public static final int POLITICS_POINTS = 1;
    public static final int NEW_EVENT_POINTS = 2;
    /** Biểu tình, thuế quan, luật, lệnh cấm: nhiều vụ nhỏ, cần thêm một báo nữa mới báo ngay. */
    public static final int MILD_EVENT_POINTS = 1;
    public static final int CEREMONY_POINTS = -4;
    public static final int SOFT_POINTS = -4;

    // Gộp các bài kể cùng một chuyện
    public static final double SAME_WORDS = 0.45;
    /** Tiêu đề giống nhau nhưng nói về hai nơi khác nhau. */
    public static final double ELSEWHERE = 0.5;
    /** Đã có bấy nhiêu bài về cùng việc từ trước thì không còn là chuyện mới. */
    public static final int ONGOING_ARTICLES = 3;
    /** Tên người có mặt trong quá nhiều tiêu đề thì chung tên đó chưa nói lên điều gì. */
    public static final double COMMON_NAME = 0.01;
    public static final int FEW_TITLES = 3;
    public static final Duration REMEMBER_TITLES = Duration.ofHours(72);
    /** Độ dài mã nước trong bảng tên. */
    public static final int COUNTRY_CODE = 2;

    // Đọc nguồn
    public static final Duration TIMEOUT = Duration.ofSeconds(15);
    public static final int MAX_BYTES = 4 * 1024 * 1024;
    public static final int MAX_TITLE_PAGES = 5;
    public static final int MAX_TITLE = 300;
    public static final int MAX_EXCERPT = 1500;
    public static final int MAX_LINK = 1000;
    public static final int MAX_ARTICLES = 1000;
    public static final int MAX_BACKOFF_MINUTES = 60;
    public static final String AGENT = "Mozilla/5.0 (compatible; feed-reader)";
    /** Bài đăng lâu hơn mức này mới thấy thì chỉ ghi nhớ, không gửi. */
    public static final Duration OLD_NEWS = Duration.ofHours(48);
    /** Bot ngắt lâu hơn mức này, hoặc lâu không ai bật, thì tính bài theo giờ đăng chứ không theo giờ bot thấy. */
    public static final Duration RESUMED_AFTER = Duration.ofMinutes(30);
    /** Hỏng hoặc im quá mức này thì báo chủ bot. Vài hãng nghỉ lễ cả tháng nên mức im của hãng để rộng hơn báo. */
    public static final Duration BROKEN_AFTER = Duration.ofHours(24);
    public static final Duration SILENT_PRESS_AFTER = Duration.ofDays(7);
    public static final Duration SILENT_AFTER = Duration.ofDays(30);
    public static final Duration KEEP = Duration.ofDays(60);
    public static final Duration CLEAN_EVERY = Duration.ofHours(12);

    // Gửi. Các mức trần tính riêng từng chủ đề.
    public static final int MAX_NOW_PER_DAY = 6;
    public static final int MAX_NOW_PER_HOUR = 2;
    public static final int MAX_EVERYTHING_PER_DAY = 40;
    public static final int MAX_EVERYTHING_PER_HOUR = 6;
    /** Từ khóa quá phổ biến thì phần dư vào bản gom. */
    public static final int MAX_WORD_PER_DAY = 30;
    public static final int MAX_WORD_PER_HOUR = 6;
    /** Mới có báo nước ngoài thì chờ bấy lâu xem báo Việt có đưa không. */
    public static final Duration WAIT_FOR_VIETNAMESE = Duration.ofMinutes(15);
    /** Tin chờ qua đêm vẫn còn đáng báo trong khoảng này. */
    public static final Duration STILL_FRESH = Duration.ofHours(18);
    public static final Duration DELIVER_EVERY = Duration.ofMinutes(1);
    /** Người chưa đặt giờ yên lặng thì tin lớn vẫn không được đánh thức họ. */
    public static final LocalTime NIGHT_FROM = LocalTime.of(22, 0);
    public static final LocalTime NIGHT_UNTIL = LocalTime.of(7, 0);
    public static final Duration TODAY = Duration.ofHours(24);
    /** Trễ quá mức này thì bỏ bản gom đó. */
    public static final int DIGEST_WINDOW_MINUTES = 90;
    public static final Duration DIGEST_LOOK_BACK = Duration.ofHours(12);
    /** Bản đầu tiên, gửi ngay khi vừa bật. Các bản sau mang giờ của mình. */
    public static final int JUST_ON = 0;
    /** Số tin mỗi chủ đề trong một bản gom. */
    public static final int DIGEST_LINES = 8;
    /** Trong tin buổi sáng còn có lịch, thời tiết và giá vàng, nên ít dòng hơn; phần còn lại nằm sau nút Xem thêm. */
    public static final int MORNING_LINES = 5;
    /** Tin chính trị mới có một báo đưa, lại không phải việc vừa xảy ra, chỉ dùng để lấp chỗ trống. */
    public static final int MAX_SINGLE_LINES = 3;
    /** Đã báo một điểm nóng thì trong khoảng này các diễn biến tiếp để dành cho bản gom. */
    public static final Duration SAME_PLACE_QUIET = Duration.ofHours(24);
    public static final int SHOWN_PAPERS = 4;
    public static final int SHOWN_EXCERPT = 220;
    /** Nước có mặt trong quá nhiều tin nên không cho biết hai tin có nói về cùng một điểm nóng hay không. */
    public static final Set<String> EVERYWHERE = Set.of("VN", "US");
    public static final int LESS_TO_MUTE = 3;
    public static final int MAX_WORDS = 20;
    public static final int MAX_WORD = 40;
    public static final int MIN_WORD = 2;

    public static final String NOW = "NOW";
    public static final String WORD = "WORD";
    public static final String DIGEST = "DIGEST";
    public static final String LESS = "less";
    public static final String SAVE = "save";
    public static final String MORE = "more";
    /** Nút Bật ngay, sau đó là tên chủ đề, để trống là mọi chủ đề. */
    public static final String TURN_ON = "on-";

    // Viết lại bằng tiếng Việt nhờ AI
    public static final int MAX_TITLE_VI = 200;
    public static final int MIN_SUMMARY = 15;
    public static final int MAX_SUMMARY = 400;
    public static final int MAX_TRANSLATED_PER_ROUND = 10;
    public static final Duration AI_REST = Duration.ofMinutes(5);

    private NewsWatchConstants() {
    }
}
