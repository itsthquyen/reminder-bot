package vn.botnhacviec.conversation.constants;

import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.focus.constants.FocusSlot;
import vn.botnhacviec.phraseguess.constants.ContextAct;

import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Ngưỡng và tên hoàn cảnh của bộ hiểu câu nói tiếp. Tên khớp scripts/context-talk/states.tsv. */
public final class ContextTalkConstants {

    public static final String LAST = "last=";
    public static final String OWED_TO_ME = "debt=due";
    public static final String I_OWE = "debt=owe";
    public static final String HAD = "had=";
    public static final String TOPIC = "topic=";
    public static final String TALK = "talk=";
    public static final String WAITING = "wait=time";

    /** Từ đây trở lên thì đổi sang câu gọn và làm luôn. */
    public static final double CERTAIN = 0.8;
    /** Như trên, cho việc chỉ xem hoặc việc phần lõi còn hỏi xác nhận. */
    public static final double FAIRLY = 0.5;
    /** Từ đây trở lên thì hỏi “ý bạn là…?”. */
    public static final double LIKELY = 0.35;
    public static final String SUGGESTED = "GUESS_ASK";

    public static final Set<FeatureKind> LEARNED_FEATURES = Set.of(FeatureKind.SHOPPING, FeatureKind.POMODORO, FeatureKind.MEDICINE, FeatureKind.KEEPING_PLACE, FeatureKind.MONEY_REPORT,
            FeatureKind.MARKET_PRICE, FeatureKind.HEALTH_METRIC, FeatureKind.MESSAGE_DRAFT, FeatureKind.JOURNAL, FeatureKind.TRANSFER_QR, FeatureKind.RENT, FeatureKind.WEATHER_RULE);

    public static final int FEWEST_WORDS = 3;
    /** Câu từ chừng này chữ thì phần thu chi hay lấy chữ thừa làm tên khoản. */
    public static final int WORDY = 5;
    /** Lời sửa phần thu chi vốn đã hiểu, kể cả khi đang sửa một lần trả nợ chờ xác nhận. */
    public static final Pattern PLAIN_CORRECTION = Pattern.compile("(?:a |oi )?(?:nham|sua|doi|khong phai)");
    /** “Ờ, kiểu là đổi khoản ăn phở thành 45k”: lời sửa nằm giữa câu nên phần thu chi không nhận ra. Đọc trên câu bỏ dấu. */
    public static final Pattern FIXING = Pattern.compile(".+ (?:sua|doi|chinh)(?: lai)? (?:khoan|tien|cai|mon) .+ (?:thanh|con|la) .*\\d.*");
    /** “Bạn mình trả có 40 nghìn à”: giá người khác mua, không phải khoản của mình. */
    public static final Pattern SOMEONE_ELSE = Pattern.compile("(?:.* )?(?:ban be|ban|dong nghiep|hang xom)(?: minh| toi| em)? (?:tra|mua|an) (?:co|chi)\\b.*|(?:.* )?(?:ban|dong nghiep|hang xom|chi|anh|di|co|chu|em) (?:minh|toi|tui|em) (?:tra|mua|an)(?: \\S+){1,3} (?:co |chi )?\\d[\\d.,]* ?(?:k|tr|trieu|nghin|ngan)\\d* (?:a|thoi a|ha)");
    /** Dễ lẫn với lời kể (“sếp hay đến trễ 30 phút”) mà lại đổi dữ liệu ngay: luôn hỏi “ý bạn là…?”. */
    public static final Set<String> ASK_FIRST = Stream.of(ContextAct.REMIND_EARLIER, ContextAct.REMIND_LATER, ContextAct.REMIND_RENAME, ContextAct.REMIND_DETAIL, ContextAct.REMIND_WEEKLY, ContextAct.REMIND_DAILY,
            ContextAct.EXPENSE_RENAME, ContextAct.EXPENSE_AGAIN, ContextAct.DEBT_PART, ContextAct.RENT_PAID, ContextAct.RAIN_OFF).map(ContextAct::key).collect(Collectors.toUnmodifiableSet());
    public static final Set<String> ADJUSTMENTS = Set.of(ContextAct.EXPENSE_MORE.key(), ContextAct.EXPENSE_LESS.key());
    public static final String WHICH_PURCHASE = "Khoản này là gì vậy bạn? Nhắn kèm tên giúp mình, ví dụ “mua rau 70k”. Mình chưa ghi.";
    /** “Nhận lại 100k”, “Minh vừa trả mình”: trả bao nhiêu, vay thêm bao nhiêu thì phần lõi đọc đúng hơn. */
    public static final Pattern HALF_PAID = Pattern.compile("(?:u|uh|ok|dung) .*|da tra roi|.*\\b(?:nua|mot phan|bot)\\b.*|(?:.* )?(?:tra|nhan|thu|dua|gui|vay|muon)\\b(?:.*(?:\\d|\\b(?:chuc|muoi|tram|nghin|ngan|trieu)\\b).*|(?!.*\\b(?:het|du|xong|roi|sach|goi|rui)\\b).*)");
    /** Nêu ngày tháng cụ thể thì là một khoản khác. */
    public static final Pattern NEW_ENTRY = Pattern.compile(".*\\b\\d{1,2}/\\d{1,2}\\b.*");
    public static final Pattern AMOUNT = Pattern.compile("(?iu)(?<![\\p{L}\\d])\\d[\\d.,]*\\s*(?:k|tr|triệu|nghìn|ngàn|đ|đồng)\\d*(?!\\p{L})");
    public static final Set<String> DEBTS = Set.of(ContextAct.DEBT_EDIT.key(), ContextAct.DEBT_REPAID.key(), ContextAct.DEBT_REPAY.key());
    public static final Set<String> CORRECTIONS = Set.of(ContextAct.EXPENSE_EDIT.key(), ContextAct.DEBT_EDIT.key(), ContextAct.DEBT_REPAID.key(), ContextAct.DEBT_REPAY.key());
    /** “Đừng nhắc việc đó nữa”, “không cần nhắc cái này đâu” ngay sau khi đặt lịch là muốn bỏ lịch, không phải bật hay tắt nhắc dai. Đọc trên câu bỏ dấu. */
    public static final Pattern STOP_REMINDING = Pattern.compile("(?!.*\\d)(?:.*[ ,])?(?:dung|thoi|khoi|(?:khong|ko|hong|chang)(?= (?:can|phai)))(?: can| phai| co)* nhac(?: (?:minh|em|toi|tui))?(?: ve)? (?:(?:cai|viec|vc|vu|lich|chuyen)(?: (?:nay|do|ni|no|ay|kia))|(?<=minh |em |toi |tui )|(?<=(?:can|phai) nhac ))(?: ?(?:nua|dau|mo|nghe|lam gi|nhe|nha|nhoa|hen|hi|no|giup|di|vay|a))*(?:,.*)?");
    public static final String CANCEL_IT = "hủy lịch vừa rồi";
    /** Đứng trước lời đính chính chỉ được là lời dẫn hoặc một vế riêng: “lương thực nhận 11tr8” đã nêu tên khoản nên để phần lõi lo. */
    static final String TALK_BEFORE = "(?:.*, ?)?(?:(?:nhan tien|tien the|san day|so la|mac du|a|o|e|cha|thoi|kieu|nghe|u|uh|um|ui|ne|na|ni|nay|alo|bot|ban|oi|thi|ma|la|chet|that|thiet|ra|tinh|quen|roi|gio|minh|cho|noi|chung|chu|de|tui|b)[, ]+)*";
    /** “Thưởng 5 triệu”, rồi “trừ thuế còn 4tr”, “họ trả 4tr thôi”: số thực nhận của chính khoản đó. */
    public static final Pattern RECEIVED = Pattern.compile(TALK_BEFORE + "(?:(?:tru|dong) (?:thue|bao hiem|phi|cac khoan|het)\\b.*\\b(?:con|duoc)|(?:thuc nhan|thuc lanh|ve tay)(?: chi| co| duoc| con| la)*|(?:thang|ky) nay (?:chi )?(?:duoc|co)|(?:cong ty|ho|sep|ben kia)(?: chi| moi| da)* (?:tra|chuyen|gui|dua)(?: co| chi)?) (?:u |o )*(\\d[\\d.,]* ?(?:k|tr|trieu|nghin|ngan)\\d*)(?: (?:thoi|co|a|nhe|nha|moi dung))*");
    public static final Pattern RECEIVED_LESS = Pattern.compile(".*\\b(?:tru|dong|thuc nhan|thuc lanh|ve tay)\\b.*|.*(?:\\d|k|tr|trieu|nghin) (?:thoi|co|moi dung)\\b.*");
    /** “Nhắc mình đổi lịch khám” là việc mới, dù có chữ “đổi lịch”. */
    public static final Pattern TASK_TO_MOVE = Pattern.compile("(?iu).*nhắc (?:mình|tôi|tui|em) (?:lùi|dời|đổi|chuyển|đẩy|hoãn|sửa|hẹn|chỉnh|kéo|đặt|để) .*");
    private static final String SUM = "(?:u |o )*(\\d[\\d.,]* ?(?:k|tr|trieu|nghin|ngan)\\d*)(?: (?:thoi|co|a|nhe|nha|moi dung|nua|giup|chu))*";
    /** “Nhớ là 75k cơ”, “coi lại tin nhắn thì 70k”, “sửa giá lại 25k”: đính chính số tiền vừa nói, không phải khoản mới hay ghi chú. */
    public static final Pattern RECALLED = Pattern.compile(TALK_BEFORE + "(?:(?:nho|hinh nhu|chac|chinh xac|dung ra|that ra|dung)(?: la)?|(?:coi|xem|nhin|kiem tra) lai(?: (?:tin nhan|hoa don|bill|sao ke|app|so))?(?: (?:la|thi|thay|a))+|(?:bill|hoa don|quan|ho|nguoi ta)(?: (?:ghi|tinh|lay|thu|la))+|(?:sua|doi|chinh) (?:gia|so tien|tien)(?: lai)?(?: thanh| la)?|(?:ghi|go|bam) (?:nham|lon|sai)(?: so| tien)*,?) " + SUM + "(?: (?:thi )?phai)?(?:,.*)?");
    public static final String DEBT_IS = "khoản nợ sửa lại %s";
    /** “Đội lên 300k nữa”, “cộng 250k vào khoản đó”. */
    public static final Pattern ADDED_ON = Pattern.compile(TALK_BEFORE + "(?:doi|tang)(?: len| them)+ (\\d[\\d.,]* ?(?:k|tr|trieu|nghin|ngan)\\d*)(?: nua| nhe| nha| roi)*(?:,.*)?|" + TALK_BEFORE + "(?:them|cong)(?: them)? (\\d[\\d.,]* ?(?:k|tr|trieu|nghin|ngan)\\d*) (?:nua )?vao (?:khoan|cai) (?:do|nay|vua roi)\\b.*");
    public static final String ADD_IS = "thêm %s nữa";
    /** “Tiền bún bò lúc nãy bỏ giúp”. */
    public static final Pattern NAMED_DROP = Pattern.compile("(?:(?:a|o|e|quen|nay)[, ]+)*(?:khoan|tien) (.{2,40}?) (?:luc|hoi|khi) nay (?:thi )?(?:xoa|bo|huy)(?: (?:di|giup|ho|minh|nhe|nha))*");
    public static final String NAMED_OFF = "xóa khoản %s";
    /** “Hôm qua cơ, không phải hôm nay”. */
    public static final Pattern WAS_YESTERDAY = Pattern.compile("(?:.*[ ,])?hom qua (?:chu|co|moi dung),? (?:chu )?khong phai hom nay\\b.*");
    public static final String DAY_BEFORE = "khoản vừa rồi là hôm qua";
    /** “Vụ đó êm rồi”, nói ngay sau khi nhắc tới khoản nợ. */
    public static final Pattern SETTLED = Pattern.compile("(?:.*[ ,])?(?:vu|khoan|chuyen|khoan no) (?:do|nay|ay) (?:da |giai quyet |lam )?(?:em|xong|on)(?: xuoi| xong)? roi\\b.*");
    public static final String DEBT_DONE = "khoản nợ trả rồi";
    /** “Đổi việc đó thành họp online”. Đọc trên câu còn dấu. */
    public static final Pattern NEW_TASK_NAME = Pattern.compile("(?iu)(?:.*[ ,])?(?:đổi|sửa) (?:tên |nội dung )?(?:(?:việc|nội dung|tên) (?:đó|này|ấy)|nội dung) (?:sang|thành|lại là) (.+?)(?: nhé| nha| giúp| nghen| đi| tui| mình)*");
    /** “Tính cả phí là 1tr1”: tổng mới của khoản vừa ghi. */
    public static final Pattern ALL_IN = Pattern.compile(TALK_BEFORE + "tinh ca (?:phi|thue|ship|tien ship|tip|tien tip)(?: \\S+)? (?:la|het|thi|thanh) " + SUM);
    /** “Khoản ăn tối khi nãy đổi thành 85k”, nói khi đã sang chuyện khác. */
    public static final Pattern NAMED_FIX = Pattern.compile("(?:(?:a|o|e|quen|nay)[, ]+)*(?:(?:khoan|tien|cai|mon) ([^\\d]{2,40}?)(?: (?:(?:luc|hoi|khi) nay|vua roi))?(?: thi)? (?:sua|doi|chinh)(?: lai)? (?:thanh|sang|la) " + SUM + "|khoan ([^\\d]{2,30}?)(?: (?:(?:luc|hoi|khi) nay|vua roi))? la " + SUM + ")");
    /** “Quay lại vụ ăn vặt, 1tr1 mới đúng”. */
    public static final Pattern BACK_TO = Pattern.compile("(?:.*[ ,])?quay lai (?:vu|khoan|chuyen|cai) (?!no\\b)([^\\d,]{2,40}), ?(?:la |phai la )?" + SUM);
    public static final Pattern QR_AMOUNT = Pattern.compile("(?:.*[ ,])?(?:doi|sua|chinh) (?:lai )?so tien(?: lai)? (?:sang|thanh|la) " + SUM);
    public static final String QR_IS = "đổi thành %s";
    public static final String NAMED_IS = "sửa khoản %s thành %s";
    /** “Để tui rút lịch mới đặt”, “xóa lịch vừa rồi nha”. */
    public static final Pattern DROP_RECENT = Pattern.compile("(?:.*[ ,])?(?:huy|xoa|bo|rut|go)(?: giup| ho| cai| luon| lai)* (?:lich|loi nhac|cuoc hen) (?:vua|moi)(?: dat| tao| roi| xong| nay)*(?: (?:di|nhe|nha|giup|minh|luon|a))*");
    /** “Nhầm ngày hết rồi, xóa lịch đó để đặt lại”. */
    public static final Pattern DROP_TO_REDO = Pattern.compile("(?:.*[ ,])?(?:huy|xoa|bo) (?:cai )?lich (?:do|nay) (?:de |roi )?(?:minh |tui )?dat lai.*|.*\\b(?:nham|sai|lon) (?:ngay|gio)\\b.*\\b(?:huy|xoa|bo) (?:cai )?lich (?:do|nay)\\b.*");
    /** “Nhắc mãi nhé”: bỏ dấu thì “mãi” thành “mai”. Đọc trên câu còn dấu. */
    public static final Pattern KEEP_REMINDING = Pattern.compile("(?iu)(?!.*\\d)(?!.*(?:đừng|không|khỏi|thôi) (?:cần |phải )?nhắc)(?:.*[ ,])?nhắc (?:mình |em |tôi |tui )?(?:mãi|hoài|liên tục)(?!\\p{L}).*");
    public static final String KEEP_ON = "nhắc dai cái này";
    /** “Cùng giờ nhưng là gặp cô giáo”. Đọc trên câu còn dấu. */
    public static final Pattern SAME_TIME = Pattern.compile("(?iu)(?:.*[ ,])?(?:cùng|vẫn) giờ(?: đó| ấy)?,? nhưng(?: mà)?(?: là)+ (.+?)(?: nhé| nha| cơ)*");
    public static final String AMOUNT_IS = "sửa thành %s";
    /** “Cùng số tiền nhưng là cơm tấm”. Đọc trên câu còn dấu. */
    public static final Pattern SAME_PRICE = Pattern.compile("(?iu)(?:.*[ ,])?(?:cùng|vẫn|đúng) (?:số )?(?:tiền|giá)(?: đó| ấy)?,? nhưng(?: mà)?(?: là)? (.+?)(?: nhé| nha| cơ)*");
    public static final String NAME_IS = "đổi tên thành %s";
    public static final Pattern SPACE = Pattern.compile("\\s+");
    public static final List<FocusSlot> WAITING_FOR_YES = List.of(FocusSlot.EXPENSE_BATCH, FocusSlot.EXPENSE_CONFIRMATION, FocusSlot.REMINDER_DRAFT, FocusSlot.PROPOSED_REMINDER);

    private ContextTalkConstants() {
    }
}
