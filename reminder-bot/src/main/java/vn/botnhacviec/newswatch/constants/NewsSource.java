package vn.botnhacviec.newswatch.constants;

import java.util.Set;

import static vn.botnhacviec.newswatch.constants.NewsFormat.*;
import static vn.botnhacviec.newswatch.constants.NewsTopic.*;

/**
 * Các nguồn được theo dõi. Địa chỉ nằm cứng trong mã: bot không bao giờ mở địa chỉ người dùng gõ vào ở phần này.
 * Hai nguồn cùng tên hiện ra là hai chuyên mục của một báo, chỉ tính là một báo khi đếm số báo cùng đưa.
 * Đã gọi thử thật ngày 30/12/2026, cả từ máy chủ lẫn từ mạng ở Việt Nam. BBC không có mặt vì nhà mạng chặn tên miền.
 * RSS của Dân trí, Tuổi Trẻ, VietNamNet và VOV có lúc đứng yên cả giờ, nên các báo này đọc bằng sơ đồ tin mới.
 */
public enum NewsSource {
    OPENAI(AI, "OpenAI", "https://openai.com/news/rss.xml", FEED, 3, Tier.OFFICIAL),
    ANTHROPIC(AI, "Anthropic", "https://www.anthropic.com/sitemap.xml", SITEMAP, 3, Tier.OFFICIAL, "https://www.anthropic.com/news/"),
    DEEPMIND(AI, "Google DeepMind", "https://deepmind.google/blog/rss.xml", FEED, 3, Tier.OFFICIAL),
    GOOGLE(AI, "Google AI", "https://blog.google/technology/ai/rss/", FEED, 3, Tier.OFFICIAL),
    QWEN(AI, "Qwen", "https://qwen.ai/research/rss", FEED, 10, Tier.OFFICIAL),
    MISTRAL(AI, "Mistral", "https://mistral.ai/sitemap-0.xml", SITEMAP, 10, Tier.OFFICIAL, "https://mistral.ai/news/"),
    XAI(AI, "xAI", "https://x.ai/sitemap.xml", SITEMAP, 10, Tier.OFFICIAL, "https://x.ai/news/", "https://spacexsi.com/news/"),
    META(AI, "Meta AI", "https://ai.meta.com/blog/", LINKS, 10, Tier.OFFICIAL, "https://ai.meta.com/blog/"),
    HUGGING_FACE(AI, "Hugging Face", "https://huggingface.co/blog/feed.xml", FEED, 5, Tier.BLOG),
    NVIDIA(AI, "NVIDIA", "https://blogs.nvidia.com/feed/", FEED, 5, Tier.BLOG),
    MICROSOFT(AI, "Microsoft", "https://blogs.microsoft.com/feed/", FEED, 5, Tier.BLOG),
    OPENROUTER(AI, "OpenRouter", "https://openrouter.ai/api/v1/models", MODELS, 10, Tier.MODELS),
    TECHCRUNCH(AI, "TechCrunch", "https://techcrunch.com/category/artificial-intelligence/feed/", FEED, 5, Tier.PRESS),
    VERGE(AI, "The Verge", "https://www.theverge.com/rss/ai-artificial-intelligence/index.xml", FEED, 5, Tier.PRESS),
    ARS(AI, "Ars Technica", "https://arstechnica.com/ai/feed/", FEED, 5, Tier.PRESS),
    WIRED(AI, "Wired", "https://www.wired.com/feed/tag/ai/latest/rss", FEED, 5, Tier.PRESS),
    THE_DECODER(AI, "The Decoder", "https://the-decoder.com/feed/", FEED, 5, Tier.PRESS),
    MIT(AI, "MIT Technology Review", "https://www.technologyreview.com/topic/artificial-intelligence/feed", FEED, 5, Tier.PRESS),
    HACKER_NEWS(AI, "Hacker News", "https://hn.algolia.com/api/v1/search_by_date?tags=story&hitsPerPage=40&numericFilters=points%3E150"
            + "&query=AI%20OpenAI%20Anthropic%20Claude%20Gemini%20GPT%20LLM&optionalWords=AI%20OpenAI%20Anthropic%20Claude%20Gemini%20GPT%20LLM",
            NewsFormat.HACKER_NEWS, 10, Tier.PRESS),
    GENK(AI, "GenK", "https://genk.vn/rss/ai.rss", FEED, 5, Tier.LOCAL),
    VNEXPRESS_TECH(AI, "VnExpress", "https://vnexpress.net/rss/cong-nghe.rss", FEED, 5, Tier.LOCAL),
    THANH_NIEN_TECH(AI, "Thanh Niên", "https://thanhnien.vn/rss/cong-nghe.rss", FEED, 5, Tier.LOCAL),
    TUOI_TRE_TECH(AI, "Tuổi Trẻ", "https://tuoitre.vn/sitemaps/googlenews.ashx", NEWS_SITEMAP, 5, Tier.LOCAL, "https://tuoitre.vn/"),
    DAN_TRI_TECH(AI, "Dân trí", "https://dantri.com.vn/google-news-sitemap.xml", NEWS_SITEMAP, 5, Tier.LOCAL, "https://dantri.com.vn/cong-nghe/"),
    VIETNAMNET_TECH(AI, "VietNamNet", "https://vietnamnet.vn/sitemap-news.xml", NEWS_SITEMAP, 5, Tier.LOCAL, "https://vietnamnet.vn/"),
    VOV_TECH(AI, "VOV", "https://vov.vn/news-sitemap.xml", NEWS_SITEMAP, 5, Tier.LOCAL, "https://vov.vn/cong-nghe/"),
    VTC_NEWS_TECH(AI, "VTC News", "https://vtcnews.vn/rss/khoa-hoc-cong-nghe.rss", FEED, 5, Tier.LOCAL),
    VTV_TECH(AI, "VTV", "https://vtv.vn/rss/cong-nghe.rss", FEED, 5, Tier.LOCAL),
    VIETNAM_PLUS_TECH(AI, "VietnamPlus", "https://www.vietnamplus.vn/rss/khoahoc-congnghe-206.rss", FEED, 5, Tier.LOCAL),
    ZNEWS_TECH(AI, "Znews", "https://znews.vn/rss/cong-nghe.rss", FEED, 10, Tier.LOCAL),
    OPENAI_STATUS(AI, "Sự cố OpenAI", "https://status.openai.com/history.atom", FEED, 5, Tier.STATUS),
    ANTHROPIC_STATUS(AI, "Sự cố Anthropic", "https://status.anthropic.com/history.atom", FEED, 5, Tier.STATUS),

    VNEXPRESS_HOME(POLITICS, "VnExpress", "https://vnexpress.net/rss/thoi-su.rss", FEED, 5, Tier.LOCAL),
    VNEXPRESS_WORLD(POLITICS, "VnExpress", "https://vnexpress.net/rss/the-gioi.rss", FEED, 5, Tier.LOCAL),
    DAN_TRI(POLITICS, "Dân trí", "https://dantri.com.vn/google-news-sitemap.xml", NEWS_SITEMAP, 5, Tier.LOCAL,
            "https://dantri.com.vn/thoi-su/", "https://dantri.com.vn/the-gioi/", "https://dantri.com.vn/noi-vu/"),
    TUOI_TRE(POLITICS, "Tuổi Trẻ", "https://tuoitre.vn/sitemaps/googlenews.ashx", NEWS_SITEMAP, 5, Tier.LOCAL, "https://tuoitre.vn/"),
    VIETNAMNET(POLITICS, "VietNamNet", "https://vietnamnet.vn/sitemap-news.xml", NEWS_SITEMAP, 5, Tier.LOCAL, "https://vietnamnet.vn/"),
    VOV(POLITICS, "VOV", "https://vov.vn/news-sitemap.xml", NEWS_SITEMAP, 5, Tier.LOCAL,
            "https://vov.vn/chinh-tri/", "https://vov.vn/the-gioi/", "https://vov.vn/quan-su-quoc-phong/", "https://vov.vn/xa-hoi/"),
    THANH_NIEN_HOME(POLITICS, "Thanh Niên", "https://thanhnien.vn/rss/thoi-su.rss", FEED, 5, Tier.LOCAL),
    THANH_NIEN_WORLD(POLITICS, "Thanh Niên", "https://thanhnien.vn/rss/the-gioi.rss", FEED, 5, Tier.LOCAL),
    VIETNAM_PLUS_HOME(POLITICS, "VietnamPlus", "https://www.vietnamplus.vn/rss/chinhtri-291.rss", FEED, 5, Tier.LOCAL),
    VIETNAM_PLUS_WORLD(POLITICS, "VietnamPlus", "https://www.vietnamplus.vn/rss/thegioi-209.rss", FEED, 5, Tier.LOCAL),
    NHAN_DAN(POLITICS, "Nhân Dân", "https://nhandan.vn/rss/chinhtri-1171.rss", FEED, 5, Tier.LOCAL),
    AL_JAZEERA(POLITICS, "Al Jazeera", "https://www.aljazeera.com/xml/rss/all.xml", FEED, 5, Tier.PRESS),
    FRANCE_24(POLITICS, "France 24", "https://www.france24.com/en/rss", FEED, 5, Tier.PRESS),
    DW(POLITICS, "DW", "https://rss.dw.com/rdf/rss-en-world", FEED, 5, Tier.PRESS),
    CNA(POLITICS, "CNA", "https://www.channelnewsasia.com/api/v1/rss-outbound-feed?_format=xml&category=6311", FEED, 5, Tier.PRESS),
    NEW_YORK_TIMES(POLITICS, "New York Times", "https://rss.nytimes.com/services/xml/rss/nyt/World.xml", FEED, 5, Tier.PAID),
    WALL_STREET_JOURNAL(POLITICS, "Wall Street Journal", "https://feeds.content.dowjones.io/public/rss/RSSWorldNews", FEED, 5, Tier.PAID);

    /** Độ tin và cách dùng của nguồn. Thứ tự khai báo cũng là thứ tự ưu tiên khi chọn bài đại diện cho một chuyện. */
    public enum Tier {
        /** Trang chính thức của hãng AI. */
        OFFICIAL,
        /** Báo tiếng Việt. */
        LOCAL,
        /** Danh sách model mới. */
        MODELS,
        PRESS,
        /** Blog của hãng nhưng phần lớn là bài kỹ thuật và bài cộng đồng, nên không đáng tin lớn sẵn. */
        BLOG,
        /** Báo phải trả tiền mới đọc hết. Vẫn tính khi đếm số báo cùng đưa. */
        PAID,
        /** Trang trạng thái dịch vụ, chỉ gửi người đã xin báo sự cố. */
        STATUS
    }

    /** Chuyên mục có lẫn tin ngoài chủ đề, phải lọc theo tiêu đề. */
    private static final Set<NewsSource> MIXED = Set.of(HACKER_NEWS, VNEXPRESS_TECH, TUOI_TRE_TECH, THANH_NIEN_TECH, DAN_TRI_TECH, MICROSOFT,
            VIETNAMNET_TECH, VTC_NEWS_TECH, VTV_TECH, VIETNAM_PLUS_TECH, VOV_TECH, ZNEWS_TECH, DAN_TRI, TUOI_TRE, VIETNAMNET, VOV,
            VNEXPRESS_HOME, VNEXPRESS_WORLD, THANH_NIEN_HOME, THANH_NIEN_WORLD, VIETNAM_PLUS_WORLD,
            AL_JAZEERA, FRANCE_24, DW, CNA, NEW_YORK_TIMES, WALL_STREET_JOURNAL);

    private final NewsTopic topic;
    private final String shown;
    private final String url;
    private final NewsFormat format;
    private final int minutes;
    private final Tier tier;
    private final Set<String> articles;

    NewsSource(NewsTopic topic, String shown, String url, NewsFormat format, int minutes, Tier tier, String... articles) {
        this.topic = topic;
        this.shown = shown;
        this.url = url;
        this.format = format;
        this.minutes = minutes;
        this.tier = tier;
        this.articles = Set.of(articles);
    }

    public NewsTopic topic() { return topic; }

    /** Tên báo hiện cho người dùng, cũng là cách phân biệt các báo khi đếm. */
    public String shown() { return shown; }

    public String url() { return url; }

    public NewsFormat format() { return format; }

    /** Hỏi lại sau bao nhiêu phút. */
    public int minutes() { return minutes; }

    public Tier tier() { return tier; }

    public boolean mixed() { return MIXED.contains(this); }

    /** Đường dẫn này có phải một bài của nguồn không; dùng khi đọc sơ đồ trang và trang HTML. */
    public boolean owns(String link) {
        return articles.stream().anyMatch(prefix -> link.startsWith(prefix) && link.length() > prefix.length());
    }
}
