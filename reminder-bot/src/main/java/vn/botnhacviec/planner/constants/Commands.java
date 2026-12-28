package vn.botnhacviec.planner.constants;

import java.util.List;
import java.util.regex.Pattern;

/** Câu ví dụ và mẫu nhận dạng của lệnh /plan. Thứ tự ví dụ đi theo số trong {@link PlannerFeature}. */
public final class Commands {
    private Commands() {}

    /** Dấu ngăn các ô khi ghép lệnh. */
    public static final String SEPARATOR="|";
    /** Đứng trước một câu chỉ sửa bản nháp đang chờ lưu. */
    public static final String ADJUST="~";
    public static final String CANCEL="huy";
    public static final String DROP="thoi";
    /** Xem trước tới tuần sau khi câu nói không nêu ngày. */
    public static final String WITHIN_WEEK="+7";
    public static final String MORNING="09:00";
    public static final String AFTERNOON="14:00";
    public static final String EVENING="19:00";
    public static final List<String> EXAMPLES = List.of(
            "hẹn|mai 09:00|45|họp",
            "kiểm tra|mai 09:15|30",
            "giờ trống|mai|90",
            "đệm|1|20",
            "dời|1|mai 14:00",
            "dời loạt|mai|+2|đón con",
            "riêng|1|14:00",
            "chu kỳ|mai|08:00-16:00,20:00-06:00,-|2",
            "đi nghỉ|mai|+5|tưới cây",
            "quá hạn",
            "việc|báo giá|15|1|+3|bán hàng",
            "rảnh|15",
            "chia buổi|đồ án|180|6|+7",
            "sau|gửi|duyệt",
            "mẫu|lưu|khai giảng",
            "đếm ngược|giao hàng|+7|đóng gói:1,nhập hàng:3",
            "chờ|duyệt|Lan|+3",
            "tập trung|báo giá|25",
            "vượt giờ|2",
            "tải việc|+7",
            "đặt cọc|shop|500k",
            "hoàn đơn|1|80k",
            "tách đơn|siêu thị|500k|đồ ăn:350k,đồ nhà:150k",
            "đối chiếu|hôm nay",
            "kiểm ví|820k|kiểm kê",
            "ứng hộ|văn phòng|600k",
            "quyết toán|Đà Nẵng",
            "dòng tiền|+10",
            "nếu mua|2tr|+10",
            "khóa sổ|2026-09",
            "kho|gạo|3|5kg",
            "mức mua|gạo|2kg",
            "món|cơm|4|gạo:400g,thịt:300g",
            "thực đơn|cơm:6",
            "so giá|gạo|750g:90k,1kg:115k|chợ",
            "chỉ số|điện|1520|1410",
            "thùng|B3|phòng mới|sách,bút",
            "hành lý|biển|4|áo*,kính",
            "thú cưng|Mít|sáng",
            "đón trẻ|bé A|mai|nhận",
            "mở ca|trực|mai 08:00|120|3",
            "đổi ca|trực|chiều|2",
            "xếp hàng|trực",
            "chốt|B|đủ phiếu",
            "sau họp|B|lập báo cáo:2:mai",
            "chi quỹ|thiết bị|1500k",
            "chia sẻ|chợ|2|+3|gạo và rau",
            "tiến độ",
            "lịch sử|trực",
            "thiết bị|thêm|máy cũ");
    public static final Pattern APPOINTMENT=Pattern.compile("^(?:hen |nhac minh )?(mai|hom nay) (\\d{1,2})[h:](\\d{2})? (.+?) (?:khoang |trong )?(mot|\\d+) (tieng|gio|phut)[.!]?$");
    public static final Pattern FREE=Pattern.compile("^(mai|hom nay) ranh luc nao.*? (\\d+) phut\\??$");
    public static final Pattern SPARE=Pattern.compile("^(?:gio )?co (\\d+) phut thi lam gi\\??$");
    public static final Pattern TIME=Pattern.compile("^(\\d{1,2})[h:](\\d{2})?$");
    public static final Pattern COST=Pattern.compile("^(\\d+(?:[.,]\\d{1,3})?)(k|tr|d)?$");
    public static final Pattern UNIT=Pattern.compile("^(\\d+(?:[.,]\\d{1,3})?)\\s*(kg|g|l|ml|cai|hop|qua|tui|chai)$");
    public static final Pattern INDEX=Pattern.compile("\\d{1,3}");
    public static final String SPLIT="\\s*\\|\\s*";
    public static final Pattern LEFTOVER=Pattern.compile("^con viec gi ton\\??$");
    public static final Pattern CHANGE=Pattern.compile("^(?:(?:doi|doi sang|chuyen sang|sua thanh) )?(sang|chieu|toi|\\d{1,2}[h:]\\d{0,2})(?: di)?(?:,? (?:nho )?chua (\\d+) phut(?: truoc do)?(?: de chuan bi)?)?[.!]?$");
    public static final Pattern DURATION=Pattern.compile("^(?:doi thanh|sua thanh|chi) (\\d+) phut(?: thoi)?[.!]?$");
    public static final Pattern BUFFER=Pattern.compile("^(?:nho )?chua (\\d+) phut (?:di duong|chuan bi)[.!]?$");
    public static final Pattern PURCHASE=Pattern.compile("^neu (?:minh )?mua .+? (\\d+(?:[.,]\\d+)?)\\s*(trieu|tr|k)(?: thi sao)?\\??$");
    public static final Pattern STOCK=Pattern.compile("^nha con (\\d+) (?:tui|hop|chai) (.+?),? moi (?:tui|hop|chai) (\\d+\\s*(?:kg|g|l|ml))[.!]?$");
    public static final Pattern MINIMUM=Pattern.compile("^(?:nha )?con duoi (\\d+\\s*(?:kg|g|l|ml)) (.+?) thi them vao danh sach di cho(?: nhe)?[.!]?$");
    public static final Pattern METER=Pattern.compile("^(dien|nuoc) thang nay (\\d+),? thang truoc (\\d+)[.!]?$");
    public static final Pattern SESSIONS=Pattern.compile("^chia (\\d+) gio (.+?) thanh (\\d+) buoi (?:trong )?7 ngay(?: toi)?[.!]?$");
    public static final Pattern UNLINK=Pattern.compile("^ngat lich tren (.+?)[.!]?$");
    public static final Pattern LOCK_MONTH=Pattern.compile("^khoa so thang (\\d{1,2})/(\\d{4})[.!]?$");
    public static final Pattern HOME_PRICE=Pattern.compile("^(?:goi )?(\\d+(?:kg|g|ml|l)) gia (\\d+k) hay (\\d+(?:kg|g|ml|l)) gia (\\d+k) re hon\\??$");
}
