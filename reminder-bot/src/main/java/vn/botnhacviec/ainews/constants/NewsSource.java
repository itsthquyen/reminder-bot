package vn.botnhacviec.ainews.constants;

import java.util.Set;

import static vn.botnhacviec.ainews.constants.NewsFormat.*;

/**
 * Các nguồn được theo dõi. Địa chỉ nằm cứng trong mã: bot không bao giờ mở địa chỉ người dùng gõ vào ở phần này.
 * Đã gọi thử thật ngày 30/12/2026.
 */
public enum NewsSource {
    OPENAI("OpenAI", "https://openai.com/news/rss.xml", FEED, 3, Tier.OFFICIAL),
    ANTHROPIC("Anthropic", "https://www.anthropic.com/sitemap.xml", SITEMAP, 3, Tier.OFFICIAL, "https://www.anthropic.com/news/"),
    DEEPMIND("Google DeepMind", "https://deepmind.google/blog/rss.xml", FEED, 3, Tier.OFFICIAL),
    GOOGLE("Google AI", "https://blog.google/technology/ai/rss/", FEED, 3, Tier.OFFICIAL),
    HUGGING_FACE("Hugging Face", "https://huggingface.co/blog/feed.xml", FEED, 3, Tier.BLOG),
    NVIDIA("NVIDIA", "https://blogs.nvidia.com/feed/", FEED, 3, Tier.BLOG),
    QWEN("Qwen", "https://qwen.ai/research/rss", FEED, 10, Tier.OFFICIAL),
    MISTRAL("Mistral", "https://mistral.ai/sitemap-0.xml", SITEMAP, 10, Tier.OFFICIAL, "https://mistral.ai/news/"),
    XAI("xAI", "https://x.ai/sitemap.xml", SITEMAP, 10, Tier.OFFICIAL, "https://x.ai/news/", "https://spacexsi.com/news/"),
    META("Meta AI", "https://ai.meta.com/blog/", LINKS, 10, Tier.OFFICIAL, "https://ai.meta.com/blog/"),
    OPENROUTER("OpenRouter", "https://openrouter.ai/api/v1/models", MODELS, 10, Tier.MODELS),
    TECHCRUNCH("TechCrunch", "https://techcrunch.com/category/artificial-intelligence/feed/", FEED, 5, Tier.PRESS),
    VERGE("The Verge", "https://www.theverge.com/rss/ai-artificial-intelligence/index.xml", FEED, 5, Tier.PRESS),
    ARS("Ars Technica", "https://arstechnica.com/ai/feed/", FEED, 5, Tier.PRESS),
    MIT("MIT Technology Review", "https://www.technologyreview.com/topic/artificial-intelligence/feed", FEED, 5, Tier.PRESS),
    HACKER_NEWS("Hacker News", "https://hn.algolia.com/api/v1/search_by_date?tags=story&hitsPerPage=40&numericFilters=points%3E150"
            + "&query=AI%20OpenAI%20Anthropic%20Claude%20Gemini%20GPT%20LLM&optionalWords=AI%20OpenAI%20Anthropic%20Claude%20Gemini%20GPT%20LLM",
            NewsFormat.HACKER_NEWS, 10, Tier.PRESS),
    GENK("GenK", "https://genk.vn/rss/ai.rss", FEED, 10, Tier.LOCAL),
    GOOGLE_NEWS("Google Tin tức",
            "https://news.google.com/rss/search?q=tr%C3%AD+tu%E1%BB%87+nh%C3%A2n+t%E1%BA%A1o+when:1d&hl=vi&gl=VN&ceid=VN:vi", FEED, 10, Tier.LOCAL),
    DAN_TRI("Dân trí", "https://dantri.com.vn/rss/cong-nghe.rss", FEED, 10, Tier.LOCAL),
    OPENAI_STATUS("Sự cố OpenAI", "https://status.openai.com/history.atom", FEED, 5, Tier.STATUS),
    ANTHROPIC_STATUS("Sự cố Anthropic", "https://status.anthropic.com/history.atom", FEED, 5, Tier.STATUS);

    /** Độ tin và cách dùng của nguồn. */
    public enum Tier {
        /** Trang chính thức của hãng AI. */
        OFFICIAL,
        /** Blog của hãng nhưng phần lớn là bài kỹ thuật và bài cộng đồng, nên không đáng tin lớn sẵn. */
        BLOG,
        PRESS,
        /** Báo tiếng Việt, chỉ vào bản gom. */
        LOCAL,
        MODELS,
        /** Trang trạng thái dịch vụ, chỉ gửi người đã xin báo sự cố. */
        STATUS
    }

    private final String shown;
    private final String url;
    private final NewsFormat format;
    private final int minutes;
    private final Tier tier;
    private final Set<String> articles;

    NewsSource(String shown, String url, NewsFormat format, int minutes, Tier tier, String... articles) {
        this.shown = shown;
        this.url = url;
        this.format = format;
        this.minutes = minutes;
        this.tier = tier;
        this.articles = Set.of(articles);
    }

    public String shown() { return shown; }

    public String url() { return url; }

    public NewsFormat format() { return format; }

    /** Hỏi lại sau bao nhiêu phút. */
    public int minutes() { return minutes; }

    public Tier tier() { return tier; }

    /** Có được phép báo ngay không. Báo tiếng Việt chỉ vào bản gom. */
    public boolean push() { return tier != Tier.LOCAL; }

    /** Đường dẫn này có phải một bài của nguồn không; dùng khi đọc sơ đồ trang và trang HTML. */
    public boolean owns(String link) {
        return articles.stream().anyMatch(prefix -> link.startsWith(prefix) && link.length() > prefix.length());
    }
}
