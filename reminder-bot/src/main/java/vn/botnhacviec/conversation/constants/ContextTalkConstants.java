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
    public static final Pattern SOMEONE_ELSE = Pattern.compile("(?:.* )?(?:ban be|ban|dong nghiep|hang xom)(?: minh| toi| em)? (?:tra|mua|an) (?:co|chi)\\b.*");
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
    public static final Pattern SPACE = Pattern.compile("\\s+");
    public static final List<FocusSlot> WAITING_FOR_YES = List.of(FocusSlot.EXPENSE_BATCH, FocusSlot.EXPENSE_CONFIRMATION, FocusSlot.REMINDER_DRAFT, FocusSlot.PROPOSED_REMINDER);

    private ContextTalkConstants() {
    }
}
