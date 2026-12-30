package vn.botnhacviec.ainews.constants;

import java.util.Set;
import java.util.regex.Pattern;

/** Từ trong tiêu đề để chấm điểm và gộp tin. Tiêu đề đã viết thường, bỏ dấu. */
public final class NewsWordPatterns {

    public static final Pattern RELEASE = Pattern.compile("\\b(?:introduc(?:e|es|ing)|launch(?:es|ed|ing)?|releas(?:e|es|ed|ing)|unveil(?:s|ed|ing)?"
            + "|now available|(?:is|are) here|general availability|open[- ]?sourc(?:e|es|ed|ing)|open[- ]weights?|new model|ra mat|trinh lang|phat hanh|ma nguon mo|model moi)\\b");
    public static final Pattern NAMES = Pattern.compile("\\b(?:openai|chatgpt|gpt|anthropic|claude|google|deepmind|gemini|gemma|meta|llama|xai|grok|mistral"
            + "|deepseek|qwen|alibaba|nvidia|microsoft|copilot|apple|hugging ?face|kimi|moonshot|sora|veo)\\b");
    public static final Pattern POLICY = Pattern.compile("\\b(?:lawsuits?|sue[sd]?|suing|court|ban(?:s|ned)?|regulat(?:e|es|ion|ions|ors?)|antitrust|copyright"
            + "|breach|leak(?:s|ed)?|vulnerabilit(?:y|ies)|jailbreak|khoi kien|kien tung|vu kien|bi cam|lenh cam|dao luat|du luat|ro ri du lieu|ban quyen)\\b");
    public static final Pattern DEAL = Pattern.compile("\\b(?:acquir(?:e|es|ed|ing)|acquisition|merger|buys|raises|funding round|valuation|ipo|thau tom|mua lai|goi von)\\b");
    public static final Pattern GUIDE = Pattern.compile("\\b(?:how to|how .{2,40} (?:uses?|built|is using)|guide|tutorial|tips|webinar|podcast|newsletter|hiring|careers"
            + "|customer stor(?:y|ies)|case study|best .{0,30}deals|coupon|sponsored|build an?|building an?|getting started|meo|huong dan|cach (?:dung|tao|viet)"
            + "|khoa hoc online|tuyen dung|khuyen mai)\\b");
    /** Dân trí và Google Tin tức có cả tin không về AI. */
    public static final Pattern ABOUT_AI = Pattern.compile("\\b(?:ai|a\\.i|tri tue nhan tao|chatbot|openai|chatgpt|gpt|anthropic|claude|gemini|deepseek|llm|nvidia|copilot)\\b");
    /** Tên model có số: gpt-6, claude opus 5.6, grok 4.7, qwen-image-3.5. */
    public static final Pattern MODEL_NAME = Pattern.compile(
            "\\b(gpt|opus|sonnet|haiku|fable|gemini|gemma|llama|grok|qwen|kimi|deepseek|mistral|sora|veo|o)[a-z-]*[ -]?v?(\\d+(?:\\.\\d+)?)\\b");
    /** Tiêu đề mở đầu bằng tên model, ví dụ “Claude Opus 5.6”, “Qwen-Image-3.5: …”. */
    public static final Pattern STARTS_WITH_MODEL = Pattern.compile("^(?:(?:claude|google|openai|meta|xai) )?" + MODEL_NAME.pattern());
    /** Bản khác nhau của cùng một model: GPT-6.2 và GPT-6.2 Cyber là hai tin. */
    public static final Pattern VARIANT = Pattern.compile("\\b(?:mini|nano|flash|pro|max|ultra|lite|cyber|codex|turbo|astra|coder|vision|image|video|audio|live)\\b");
    /** “OpenAI: GPT-6”: tên model trong danh sách của OpenRouter. */
    public static final Pattern LISTED_MODEL = Pattern.compile("^[a-z .]{2,30}: ");
    public static final Pattern NOT_WORD = Pattern.compile("[^a-z0-9.]+");
    public static final Set<String> COMMON_WORDS = Set.of("the", "and", "for", "with", "from", "its", "that", "this", "are", "was", "has", "have", "new", "now",
            "says", "will", "can", "how", "why", "what", "about", "into", "your", "you", "our", "more", "than", "after", "over", "ai", "artificial",
            "intelligence", "cua", "cho", "voi", "mot", "cac", "nhung", "duoc", "trong", "khi", "nay", "tri", "tue", "nhan", "tao", "la", "va", "de");
    public static final Pattern TAGS = Pattern.compile("<[^>]*>");
    public static final Pattern SPACES = Pattern.compile("\\s+");
    public static final Pattern PAGE_TITLE = Pattern.compile("(?is)<meta[^>]+property=[\"']og:title[\"'][^>]+content=[\"']([^\"']+)|<title[^>]*>([^<]+)</title>");
    public static final Pattern PAGE_ABOUT = Pattern.compile("(?is)<meta[^>]+(?:name|property)=[\"'](?:og:)?description[\"'][^>]+content=\"([^\"]+)");
    /** Ngày đăng trên trang bài: dạng máy đọc, hoặc chữ như “December 18, 2026”. */
    public static final Pattern PAGE_DATE = Pattern.compile("(?:datePublished|published_time)[^>0-9]{1,30}(\\d{4}-\\d{2}-\\d{2})");
    public static final Pattern PAGE_DATE_WORDS = Pattern.compile(">\\s*((?:January|February|March|April|May|June|July|August|September|October|November"
            + "|December) \\d{1,2}, 20\\d{2})\\s*<");
    /** “Tên bài | Tên trang” ở tiêu đề trang. */
    public static final Pattern SITE_SUFFIX = Pattern.compile("\\s+(?:[|\\\\]|–|—|-)\\s+(?:Anthropic|xAI|SpaceXSI|Mistral(?: AI)?|Meta(?: AI)?|AI at Meta)\\s*$");
    public static final Pattern HREF = Pattern.compile("href=[\"']([^\"'#?]+)");
    public static final Pattern NUMBER = Pattern.compile("\\d+(?:[.,]\\d+)*");

    /** Khớp cả từ: “claude” không khớp “claudette”. Từ đã bỏ dấu. */
    public static Pattern whole(String word) {
        return Pattern.compile("(?<![a-z0-9])" + Pattern.quote(word) + "(?![a-z0-9])");
    }

    private NewsWordPatterns() {
    }
}
