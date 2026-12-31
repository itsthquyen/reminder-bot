package vn.botnhacviec.newswatch.constants;

import java.util.Set;
import java.util.regex.Pattern;

import static vn.botnhacviec.newswatch.constants.NewsTopic.AI;
import static vn.botnhacviec.newswatch.constants.NewsTopic.POLITICS;

/**
 * Loại sự việc đọc được từ tiêu đề. Chỉ nói chuyện gì xảy ra, không dựa vào ai hay phe nào.
 * Mẫu tiếng Việt và tiếng Anh tách riêng, vì “ban” trong “Ủy ban” không phải là “ban” (lệnh cấm).
 */
public enum NewsEvent {
    ATTACK(2, NewsTag.CONFLICT, "tấn công(?! mạng)|tập kích|không kích|oanh tạc|oanh kích|pháo kích|ném bom|đánh bom|(?:phóng|bắn|nã) (?:\\d+ |loạt |hàng loạt )?tên lửa"
            + "|bắn hạ|bắn rơi|đổ bộ|xâm lược",
            "strikes?|struck|attacks?|attacked|bomb(?:s|ed|ing|ings)?|airstrikes?|(?:fires?|fired|launch(?:es|ed)?) (?:\\w+ ){0,2}(?:missiles?|rockets?|drones?)"
            + "|invade[sd]?|invasion|shot down|shoots? down|shelling", POLITICS),
    TRUCE(1, NewsTag.CONFLICT, "ngừng bắn|đình chiến|thỏa thuận hòa bình|thoả thuận hoà bình|hiệp định hòa bình",
            "ceasefire|cease-fire|truce|peace (?:deal|agreement|accord)", POLITICS),
    COUP(1, NewsTag.POWER, "đảo chính|binh biến|thiết quân luật", "coup|martial law|mutiny", POLITICS),
    STEP_DOWN(1, NewsTag.POWER, "từ chức|bãi nhiệm|miễn nhiệm|cách chức|phế truất|luận tội|bất tín nhiệm|giải tán (?:quốc hội|hạ viện)",
            "resigns?|resigned|resignation|steps? down|ousted|impeach(?:ed|ment)?|no-confidence|sacked", POLITICS, AI),
    DISCIPLINE(1, NewsTag.POWER, "khai trừ|(?:bị|đề nghị|xử lý|thi hành) k[ỷỉ] luật|k[ỷỉ] luật (?:\\d+|hai|ba|bốn|nhiều|hàng loạt|loạt|nguyên|cựu|cán bộ|đảng viên"
            + "|lãnh đạo|giám đốc|bí thư|chủ tịch|ông|bà|cảnh cáo|khiển trách)|khởi tố|bắt tạm giam|bắt giam|truy tố",
            "indicted|arrested|convicted|sentenced|jailed", POLITICS),
    ELECTION(1, NewsTag.POWER, "đắc cử|thắng cử|kết quả bầu cử|thắng trong cuộc bầu cử",
            "(?:wins?|won) (?:the |re-?|presidential |general )*election|re-?elected|landslide", POLITICS),
    DEATH(1, NewsTag.POWER, "qua đời|từ trần|ám sát", "dies|died|assassinat(?:ed|ion)", POLITICS),
    BREAK_TIES(2, NewsTag.DIPLOMACY, "cắt đứt quan hệ|cắt quan hệ|trục xuất|triệu hồi đại sứ|đóng cửa đại sứ quán|phong tỏa|phong toả",
            "(?:cuts?|severs?|severed|breaks? off) (?:diplomatic )?(?:ties|relations)|expels?|expelled|recalls? (?:its )?ambassador|blockade", POLITICS),
    SANCTION(2, NewsTag.DIPLOMACY, "trừng phạt|cấm vận|áp thuế|thuế quan|thuế đối ứng", "sanctions?|sanctioned|tariffs?|embargo", POLITICS, AI),
    LAW(0, NewsTag.LAW, "thông qua (?:luật|nghị quyết|dự luật|dự thảo|hiến pháp)|sửa (?:đổi )?hiến pháp|ban hành (?:luật|nghị quyết|nghị định)|sáp nhập|hợp nhất"
            + "|tinh gọn|giảm (?:\\d+% )?biên chế", "(?:passes|approves|approved|signs|signed) .{0,40}(?:bill|law|act)|supreme court", POLITICS, AI),
    EMERGENCY(1, NewsTag.UNREST, "tình trạng khẩn cấp", "state of emergency", POLITICS),
    PROTEST(1, NewsTag.UNREST, "biểu tình|bạo loạn|bạo động|nổi dậy", "protests?|protesters?|riots?|uprising", POLITICS),
    HACK(1, NewsTag.SECURITY, "đánh cắp|rò rỉ|tin tặc|hacker|bị hack|tấn công mạng",
            "stolen|steals?|stole|theft|hack|hacked|hackers?|breach|breached|leaks?|leaked|exfiltration|vulnerabilit(?:y|ies)", AI),
    LAWSUIT(2, NewsTag.LAW, "bị kiện|khởi kiện|kiện tụng|vụ kiện|kiện", "lawsuits?|sues?|sued|suing|antitrust|copyright", AI),
    /** Trong tin chính trị thì ngày nào hai bên cũng tố nhau, nên chỉ dùng cho tin AI. */
    ACCUSED(Integer.MAX_VALUE, NewsTag.LAW, "bị tố|bị cáo buộc|cáo buộc|tố cáo", "accus(?:es|ed|ing)|accusations?|alleg(?:es|ed|edly|ations?)", AI),
    BAN(2, NewsTag.LAW, "bị cấm|lệnh cấm|cấm bán|cấm xuất khẩu", "banned|bans?|export controls?|regulators?|regulations?", POLITICS, AI),
    DEAL(1, NewsTag.DEAL, "thâu tóm|mua lại|gọi vốn|ipo", "acquires?|acquired|acquiring|acquisition|merger|buys|raises|funding round|valuation|ipo", AI),
    /** Không tự nó là tin lớn, nhưng giúp nhận ra các báo đang nói cùng một chuyện. */
    APOLOGY(1, NewsTag.OTHER, "xin lỗi", "apologi[sz]es?|apologi[sz]ed|apology"),
    /** Hai lần ra mắt khác nhau không được coi là một, nên không dùng để gộp. */
    RELEASE(0, NewsTag.RELEASE, "ra mắt|trình làng|phát hành|mở mã nguồn", "introduc(?:e|es|ing)|launch(?:es|ed|ing)?|releas(?:e|es|ed|ing)|unveil(?:s|ed|ing)?"
            + "|now available|(?:is|are) here|general availability|open[- ]?sourc(?:e|es|ed|ing)|open[- ]weights?|new model");

    private final int parties;
    private final NewsTag tag;
    private final Pattern vietnamese;
    private final Pattern english;
    private final Set<NewsTopic> serious;

    NewsEvent(int parties, NewsTag tag, String vietnamese, String english, NewsTopic... serious) {
        this.parties = parties;
        this.tag = tag;
        this.vietnamese = NewsWordPatterns.words(vietnamese);
        this.english = NewsWordPatterns.words(english);
        this.serious = Set.of(serious);
    }

    /** Hai bài phải chung bấy nhiêu nước, tổ chức thì mới là cùng một sự kiện. 0 là không dùng loại này để gộp. */
    public int parties() { return parties; }

    /** Trong chủ đề này thì đây là việc đáng kể. */
    public boolean serious(NewsTopic topic) { return serious.contains(topic); }

    public NewsTag tag() { return tag; }

    /** Tiêu đề đã viết thường, còn dấu. */
    public boolean in(String title) {
        return (NewsWordPatterns.vietnamese(title) ? vietnamese : english).matcher(title).find();
    }
}
