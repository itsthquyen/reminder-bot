package vn.botnhacviec.conversation.constants;

import java.util.Set;
import java.util.regex.Pattern;

/** Mẫu câu ConversationService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class ConversationPatterns {

    /** “Màu vợ thích là xanh”: một điều cần nhớ, luôn lưu dù bộ đoán thấy lạ. Đọc trên câu bỏ dấu. */
    public static final Pattern FACT = Pattern.compile(".* la .*|.*[:=].*");
    /** Phần thu chi không rõ là giao dịch gì. */
    public static final Pattern VAGUE_MONEY = Pattern.compile("Câu này chưa xác định giao dịch đã xảy ra|Chưa thay đổi sổ nợ\\. Ví dụ|Chưa ghi\\. (?:Hãy gửi số tiền đã nhận|Chỉ gửi tiền gốc)");
    /** Phần thu chi hiểu sang chuyện tiền trong khi người dùng đang nói về một tính năng. */
    public static final Pattern OFF_TOPIC_MONEY = Pattern.compile("Đây là tiền vào hay tiền ra|Đây là câu phủ định|Ví dụ “|Con số này có vẻ không phải tiền|Bạn muốn sửa khoản nào|Câu này có vẻ không phải khoản tiền|Mình chưa ghi giao dịch|Chưa xác định được một giao dịch|Bạn chưa có chuyến nào|📊[^\\n]*toàn kỳ");
    /** Phần lõi đang lúng túng: hỏi lại chung chung hoặc đưa câu ví dụ. */
    public static final Pattern HESITANT = Pattern.compile("Câu này (?:chưa|có vẻ)|Đây là (?:tiền vào|câu phủ)|Ví dụ “|Chưa rõ giao dịch|Chưa ghi thu chi|Chưa lưu\\. Ví dụ|Chưa xác định được|Mình chưa (?:biết bạn muốn sửa|ghi giao dịch|đặt lịch)|Bạn muốn sửa khoản nào|Hiện không có gì đang chờ");
    /** Phần thu chi trả bảng tổng kết hoặc hỏi chiều tiền: có khi câu đó chẳng nói chuyện tiền. */
    public static final Pattern MONEY_GUESS = Pattern.compile("📊|Đây là tiền vào hay tiền ra|Đây là câu phủ định");

    // route
    public static final Pattern OCR_THU_CHI_DOC = Pattern.compile("/ocr(?: thu| chi)?|doc hoa don|quet hoa don");
    public static final Pattern ROUTE_PATTERN = Pattern.compile("[1-9]");
    public static final Pattern XAC_NHAN_GHI_CHU = Pattern.compile("xac nhan (?:ghi chu|lich)|huy|thoi|bo qua");
    public static final Pattern NHO_GIUP_TOI_HAY = Pattern.compile("^(?:nho giup toi|hay nho|ghi nho rang) .+ la .+");
    public static final Pattern SINH_NHAT_CUA_LA = Pattern.compile("^(?:.*\\b)?sinh nhat (?:cua )?(.+?)(?: la| khi| ngay| hom| con|$)");
    public static final Pattern ROUTE_PATTERN_2 = Pattern.compile("[?!.]+$");
    public static final Pattern XOA_RUT_LAI_THU = 
            Pattern.compile("(?:xoa|rut lai|thu hoi)(?: het| tat ca| cac| nhung| may)* cau (?:(?:minh|toi) )?da gui(?: di)?");
    public static final Pattern XEM_GUI_LAI_ANH = Pattern.compile("(?:xem |gui lai )?anh thu (?:nhat|hai|ba|[1-9])");
    public static final Pattern GUI_LAI_XEM_ANH = Pattern.compile("(?:(?:gui lai|xem lai|xem) )?anh (?:do|vua gui|gan nhat|moi nhat)[.!?]*");

    // answerSpoken
    public static final Pattern ANSWER_SPOKEN_PATTERN = Pattern.compile("[.!?]+$");

    // recognized
    public static final Pattern NHAC_DAT_LICH_HEN = Pattern.compile("^(?:nhac|dat lich|hen gio) .*");
    public static final Pattern HUY_XOA_DUNG_NHAC = Pattern.compile(".*\\b(?:huy|xoa|dung nhac|khong nhac|chua nhac)\\b.*");

    private ConversationPatterns() {
    }

    /** Các lệnh vẫn dùng được khi chat đang khóa bằng mã PIN. */
    public static final Set<String> WHILE_LOCKED = Set.of("/dangnhap", "/login", "/pin", "/khoa", "/privacy", "/help", "/start", "/id");
}
