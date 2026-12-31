package vn.botnhacviec.newswatch.constants;

import java.util.Set;
import java.util.regex.Pattern;

/** Từ trong tiêu đề để lọc, chấm điểm và gộp tin. Tiêu đề đã viết thường nhưng giữ dấu, vì “đảng” khác “đang”, “luật” khác “luất”. */
public final class NewsWordPatterns {

    // ------------------------------------------------------------------ chủ đề AI
    public static final Pattern NAMES = words("openai|chatgpt|gpt|anthropic|claude|google|deepmind|gemini|gemma|meta|llama|xai|grok|mistral|deepseek|qwen|alibaba|nvidia"
            + "|microsoft|copilot|apple|hugging ?face|kimi|moonshot|sora|veo");
    public static final Pattern GUIDE = words("how to|how .{2,40} (?:uses?|built|is using)|guide|tutorial|tips|webinar|podcast|newsletter|hiring|careers"
            + "|customer stor(?:y|ies)|case study|best .{0,30}deals|coupon|sponsored|build an?|building an?|getting started|mẹo|hướng dẫn|cách (?:dùng|tạo|viết|cài)"
            + "|\\d+ (?:ways|tips|things|lessons|reasons|tricks)|of our biggest|news we announced|year in review|in review|recap|look back"
            + "|khóa học|tuyển dụng|khuyến mãi|trên tay|đánh giá");
    public static final Pattern ABOUT_AI = words("ai|a\\.i|trí tuệ nhân tạo|chatbot|openai|chatgpt|gpt|anthropic|claude|gemini|deepseek|llms?|nvidia|copilot|deepmind|grok|xai|qwen");
    /** Tên model có số: gpt-6, claude opus 5.6, grok 4.7, qwen-image-3.5. */
    public static final Pattern MODEL_NAME = Pattern.compile(
            "\\b(gpt|opus|sonnet|haiku|fable|gemini|gemma|llama|grok|qwen|kimi|deepseek|mistral|sora|veo|o)[a-z-]*[ -]?v?(\\d+(?:\\.\\d+)?)\\b");
    /** Tiêu đề mở đầu bằng tên model, ví dụ “Claude Opus 5.6”, “Qwen-Image-3.5: …”. */
    public static final Pattern STARTS_WITH_MODEL = Pattern.compile("^(?:(?:claude|google|openai|meta|xai) )?" + MODEL_NAME.pattern());
    /** Bản khác nhau của cùng một model: GPT-6.2 và GPT-6.2 Cyber là hai tin. */
    public static final Pattern VARIANT = words("mini|nano|flash|pro|max|ultra|lite|cyber|codex|turbo|astra|coder|vision|image|video|audio|live");
    /** “OpenAI: GPT-6”: tên model trong danh sách của OpenRouter. */
    public static final Pattern LISTED_MODEL = Pattern.compile("^[a-z .]{2,30}: ");

    // ------------------------------------------------------------------ chủ đề chính trị
    /** Chuyên mục Thời sự và Thế giới có cả tai nạn, thời tiết, chuyện lạ. */
    public static final Pattern ABOUT_POLITICS = words("chính trị|quốc hội|nghị viện|nghị sĩ|thượng viện|hạ viện|chính phủ|nội các|thủ tướng|tổng bí thư|chủ tịch nước"
            + "|bộ trưởng|thứ trưởng|ngoại trưởng|tổng thống|quốc vương|bộ chính trị|ban bí thư|trung ương|đảng|đảng viên|đại biểu|hội đồng nhân dân|hđnd|ubnd"
            + "|ủy ban nhân dân|tỉnh ủy|thành ủy|bí thư|nghị quyết|nghị định|dự luật|luật|hiến pháp|tòa (?:án )?tối cao|thẩm phán|trưng cầu|bầu cử|cử tri|tranh cử"
            + "|sáp nhập|tinh gọn|bộ máy|biên chế|kỷ luật|kỉ luật|khai trừ|bổ nhiệm|miễn nhiệm|điều động|luân chuyển|ngoại giao|đại sứ|lãnh sự|hội đàm|điện đàm"
            + "|thượng đỉnh|hiệp ước|hiệp định|liên hợp quốc|lhq|hội đồng bảo an|nato|eu|asean|apec|brics|g7|g20|quân sự|quân đội|quốc phòng|binh sĩ|tên lửa|hạt nhân"
            + "|không quân|hải quân|tàu chiến|tiêm kích|uav|ngừng bắn|chiến sự|xung đột|chiến tranh|tấn công|tập kích|không kích|biểu tình|bạo loạn|đảo chính|nổi dậy"
            + "|trừng phạt|cấm vận|thuế quan|biên giới|chủ quyền|biển đông|nhà trắng|điện kremlin|lầu năm góc|tình báo|gián điệp|khủng bố|tị nạn|nhập cư|con tin"
            + "|tù binh|chính sách|lãnh đạo|từ chức|quan hệ (?:mỹ|nga|trung|việt|với)");
    /** Từ chính trị dùng theo nghĩa khác: HLV từ chức, bổ nhiệm tổng giám đốc, hàng công tấn công. */
    public static final Pattern NOT_POLITICS = words("hlv|huấn luyện viên|đội tuyển|tuyển thủ|cầu thủ|bóng đá|vff|v-league|world cup|sea games|asian cup|ngoại hạng anh|ca sĩ|diễn viên"
            + "|hoa hậu|nghệ sĩ|phim|showbiz|sao việt|tổng giám đốc|giá vàng|chứng khoán|cổ phiếu|bệnh viện|học bổng|podcast|siêu thị|bão số|áp thấp nhiệt đới|không khí lạnh|mưa lũ|nghiệp vụ sư phạm|trường (?:cao đẳng|đại học|thpt|thcs)");
    /** Báo nước ngoài gộp cả thể thao, kinh doanh, đời sống vào một nguồn. */
    public static final Pattern ABOUT_POLITICS_ENGLISH = words("politics|political|politicians?|president|presidential|prime minister|ministers?|ministry|parliament|senate|senators?"
            + "|congress|congressional|lawmakers?|mps?|assembly|cabinet|government|governments|elections?|vote[sd]?|voters?|ballot|party|opposition|far-right|supreme court|laws?|bill"
            + "|constitution|sanctions?|tariffs?|embargo|treaty|summit|diplomats?|diplomacy|diplomatic|ambassador|embassy|un|u\\.n|united nations|security council|nato|eu|european union"
            + "|asean|white house|kremlin|pentagon|militar(?:y|ies)|army|navy|troops|soldiers?|generals?|wars?|warships?|strikes?|struck|missiles?|drones?|attacks?|attacked|airstrikes?|invasion"
            + "|ceasefire|cease-fire|truce|peace|nuclear|border|occupied|settlements?|hostages?|prisoners? of war|rebels?|militants?|terroris[mt]s?|coup|protests?|protesters?|riots?|uprising"
            + "|crackdown|refugees?|migrants?|immigration|asylum|deport(?:ed|ation|ations)?|world leaders?|leaders?|regime|dictator|spy|spies|espionage|intelligence chief|resigns?|resigned|impeach(?:ed|ment)?"
            + "|houthis?|hamas|hezbollah|taliban");
    /** Hội nghị, thăm hỏi, kỷ niệm: báo nào cũng đăng nên không thể đo bằng số báo. Tính theo kiểu sự kiện, không theo người. */
    public static final Pattern CEREMONY = Pattern.compile("^\\[ảnh\\]|^ảnh:|^chùm ảnh|^hoạt động của|lễ thượng cờ|hội nghị (?:toàn quốc )?(?:tổng kết|triển khai|sơ kết|cán bộ)|tổng kết (?:công tác|năm|\\d)"
            + "|triển khai (?:nhiệm vụ|công tác|phương hướng)|lễ (?:kỷ niệm|trao|khánh thành|khởi công|công bố|ra mắt|viếng)|kỷ niệm \\d+ năm|ngày truyền thống"
            + "|chúc mừng|chúc tết|thăm hỏi|gặp mặt|dâng hương|thư khen|điện mừng|huân chương|trao (?:tặng|quyết định|quà)|sự kiện (?:, hoạt động )?tiêu biểu|dấu ấn"
            + "|hữu nghị|họp ban chỉ đạo|phiên họp ban chỉ đạo|phát biểu (?:của|tại)|thịnh vượng chung"
            + "|(?:tổng bí thư|chủ tịch nước|chủ tịch quốc hội|thủ tướng|thường trực ban bí thư|bí thư|bộ trưởng|đồng chí)[^:]{0,60} (?:dự|tiếp|thăm|chủ trì|làm việc với) ");
    /** Phân tích, hỏi đáp, điểm tin: có ích nhưng không phải việc vừa xảy ra. */
    public static final Pattern SOFT = Pattern.compile("^(?:vì sao|tại sao|lý do|những |\\d+ (?:điều|sự kiện|vấn đề|câu hỏi|dấu ấn))|là ai\\b|điều gì|ra sao|như thế nào|nhìn lại|(?:trong )?năm qua$|(?:nhất|nổi bật|đáng chú ý) (?:trong )?năm (?:qua|\\d{4})"
            + "|góc nhìn|bình luận:|chân dung|hành trình|toàn cảnh|infographic|podcast|\\[video\\]|video:|trắc nghiệm|tra cứu:|tin (?:quốc tế|thế giới) ngày"
            + "|thời sự (?:quốc tế )?(?:sáng|trưa|chiều|tối|24h)|điểm tin|\\?\\s*$");
    public static final Pattern SOFT_ENGLISH = Pattern.compile("^(?:why|how|what|who|can|has|is|analysis|opinion|commentary|explainer|fact check|watch|in pictures|photos|replay"
            + "|live q&a|here’s what)\\b|newsletter|\\?\\s*$");

    /** Lời nói về một việc, chứ không phải chính việc đó: “lên án vụ tấn công”, “Trung Quốc: …”. */
    public static final Pattern REACTION = Pattern.compile("^[^:]{2,45}: |lên án|phản đối|kêu gọi|phản ứng|chỉ trích|lên tiếng|quan ngại|nói gì|bình luận|nhận định|đánh giá"
            + "|\\b(?:condemns?|condemned|reacts?|reactions?|calls? (?:for|on)|warns?|urges?|slams?|criticis(?:es|ed|m)|criticiz(?:es|ed)|weighs?|questions?)\\b");

    /** Phần nhắc lại chuyện đã xảy ra: “… sau vụ Mỹ tập kích”, “… over Cuba strikes”. */
    public static final Pattern BACKGROUND = Pattern.compile("(?<!\\p{L})(?:sau|vì|về|do|trước|quanh|liên quan)(?: tới| đến| khi| các)* (?:vụ|cuộc|đợt|việc|chiến dịch|khi|giờ) .*$"
            + "|\\b(?:after|over|following|amid|since|before|despite) .*$");

    // ------------------------------------------------------------------ so hai tiêu đề
    public static final Pattern NOT_WORD = Pattern.compile("[^\\p{L}\\p{N}.%]+");
    public static final Pattern EDGE_DOTS = Pattern.compile("^\\.+|\\.+$");
    /** Bỏ đuôi tiếng Anh thường gặp để strikes, striking gần strike hơn. */
    public static final Pattern ENGLISH_ENDING = Pattern.compile("^([a-z]{4,}?)(?:ing|ed|es|s)$");
    public static final Set<String> COMMON_WORDS = Set.of(("và của cho với một các những được trong khi này là để về từ tại ở ra vào đến trên dưới sau trước ông bà có không đã đang"
            + " sẽ bị do như hơn nhiều người ngày năm tháng nói gì nào vì sao nhất mới thêm lại còn rất phải theo cùng tới đầu lần the an of to in on for and with as at by from"
            + " is are be was after over his her its it says say said who what how why has have had not but new more than into up out he she they their this that will ai").split(" "));
    /** Một từ viết hoa trong tiêu đề, kèm dấu chấm hay dấu nháy bên trong: U.S, Cuba’s. */
    public static final Pattern TOKEN = Pattern.compile("[\\p{L}\\p{N}]+(?:[.’'][\\p{L}\\p{N}]+)*");
    public static final Pattern POSSESSIVE = Pattern.compile("[’']s$");
    /** Không tính é, í, ã vì tên như Díaz, São Paulo cũng có. */
    public static final Pattern VIETNAMESE = Pattern.compile("[\\u1EA0-\\u1EF9\\u0102\\u0103\\u0110\\u0111\\u0128\\u0129\\u0168\\u0169\\u01A0\\u01A1\\u01AF\\u01B0]");
    /** Tên riêng nước ngoài viết giống nhau ở cả hai tiếng: Trump, Rubio, Hormuz. */
    public static final Pattern PLAIN_NAME = Pattern.compile("[A-Z][A-Za-z]{3,}");
    /** Một tiếng Việt không dấu, như Minh, Quang: tên người Việt rất hay trùng nhau nên không dùng để so. */
    public static final Pattern SYLLABLE = Pattern.compile("(?i)(?:ngh|ng|nh|gh|gi|kh|ph|qu|th|tr|ch|[bcdghklmnpqrstvx])?[aeiouy]{1,3}(?:ch|ng|nh|[cmnpt])?");

    // ------------------------------------------------------------------ đọc trang
    /** “VOV.VN - ”, “(Dân trí) - ”, “TTO - ” ở đầu đoạn giới thiệu. */
    public static final Pattern PAPER_PREFIX = Pattern.compile("^(?:.{0,20}\\([^)]{2,20}\\)|\\p{Lu}[\\p{Lu}.]{1,9}) ?[-–—] ");
    /** Có báo dùng khoảng trắng đặc biệt giữa giờ và PM. */
    public static final Pattern ODD_SPACES = Pattern.compile("[\\u00A0\\u202F\\u2009]");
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
    public static final Pattern SEPARATOR = Pattern.compile("[.,]");
    /** “Dòng 1:”, “1. ”, “- ” mà AI lỡ viết ở đầu dòng. */
    public static final Pattern LINE_MARK = Pattern.compile("(?iu)^(?:dòng ?\\d ?[:.)-] ?|\\d[.):] +|[-•*] +)");
    /** “Wed, 30 Dec 26 17:42:00 +07:00”: ngày kiểu RSS, chấp nhận năm hai số và múi giờ viết thiếu. */
    public static final Pattern RSS_DATE = Pattern.compile("(\\d{1,2}) ([A-Za-z]{3})[a-z]* (\\d{2}|\\d{4}) (\\d{1,2}):(\\d{2})(?::(\\d{2}))?(?: (?:GMT|UTC|Z)?([+-]\\d{1,2}):?(\\d{2})?)?");
    /** “12/30/2026 4:35:00 PM”: Tuổi Trẻ ghi tháng trước ngày, giờ Việt Nam. */
    public static final Pattern US_DATE = Pattern.compile("(\\d{1,2})/(\\d{1,2})/(\\d{4}) (\\d{1,2}):(\\d{2})(?::(\\d{2}))? ([AP])M");

    private NewsWordPatterns() {
    }

    /** Tiêu đề tiếng Việt nào cũng có ít nhất một chữ chỉ tiếng Việt mới có. */
    public static boolean vietnamese(String title) {
        return VIETNAMESE.matcher(title).find();
    }

    /** Bài phân tích, hỏi đáp, điểm tin. Mỗi tiếng một mẫu, vì “Can thiệp quân sự” không phải câu hỏi “Can…”. */
    public static boolean soft(String title) {
        return (vietnamese(title) ? SOFT : SOFT_ENGLISH).matcher(title).find();
    }

    /** Khớp cả từ, kể cả chữ có dấu, thứ mà \b mặc định của Java không hiểu. */
    public static Pattern words(String alternatives) {
        return Pattern.compile("(?<![\\p{L}\\p{N}])(?:" + alternatives + ")(?![\\p{L}\\p{N}])");
    }

    /** Một từ khóa người dùng gõ, so trên chữ đã bỏ dấu: “claude” không khớp “claudette”. */
    public static Pattern whole(String word) {
        return words(Pattern.quote(word));
    }
}
