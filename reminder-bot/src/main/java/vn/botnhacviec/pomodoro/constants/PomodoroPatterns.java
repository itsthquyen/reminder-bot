package vn.botnhacviec.pomodoro.constants;

import java.util.regex.Pattern;

/** Mẫu câu đếm giờ tập trung, viết trên câu đã bỏ dấu. */
public final class PomodoroPatterns {

    private static final String LENGTH = "(\\d{1,3}) ?(?:phut|p)\\b";

    // ---- bắt đầu
    public static final Pattern START = Pattern.compile("^(?:minh |toi )?(?:muon )?(?:tap trung|bam gio|(?:bat |chay |lam )?pomodoro|dem(?: nguoc)?|canh gio|hen gio lam)(?: cho (?:minh|toi))? (?:lam )?" + LENGTH + "(?: cho (?:minh|toi))?(?:,? (?:de |lam )?(.+))?$");
    public static final Pattern START_TASK_FIRST = Pattern.compile("^(?:minh |toi )?(.+?) " + LENGTH + ",? (?:canh gio|bam gio|dem gio|hen gio)(?: cho| giup| gium)?(?: (?:minh|toi))?$");
    public static final Pattern START_PLAIN = Pattern.compile("^(?:bat dau |bat |chay )?pomodoro$");
    public static final Pattern STUDY = Pattern.compile("^((?:hoc|viet|on|lam|doc|code|dich|soan|luyen) .+?) " + LENGTH + "$");
    public static final Pattern NOT_FOCUS = Pattern.compile(".*\\b(?:nhac|dong ho|mua|nua|cong truong|hop|xem phim|luoc|nau)\\b.*");
    public static final Pattern ROUNDS = Pattern.compile("(?:,? ?)?(?:lam )?\\b(\\d{1,2}|hai|ba|bon|nam) hiep\\b");

    // ---- đang chạy
    public static final Pattern REST = Pattern.compile(".*\\bnghi(?: giua)?(?: moi hiep)? " + LENGTH + ".*");
    public static final Pattern REST_ONLY = Pattern.compile("^(?:thoi )?nghi(?: giua)? " + LENGTH + "$");
    public static final Pattern REST_THEN = Pattern.compile("^(?:thoi )?nghi " + LENGTH + "(?: (?:roi|xong) (?:lam )?tiep)?$");
    public static final Pattern LEFT = Pattern.compile("^(?:hiep nay )?con (?:bao lau|may phut|bao nhieu phut|lau khong|bao nhieu)(?: nua)?$");
    public static final Pattern WHICH_ROUND = Pattern.compile("^(?:dang )?(?:la )?hiep (?:may|thu may|bao nhieu)(?: roi)?$");
    public static final Pattern STOP = Pattern.compile("^(?:dung|stop|thoi|huy|ket thuc)(?: lai| luon| di)?$|^(?:thoi )?nghi luon$");
    public static final Pattern PAUSE = Pattern.compile("^(?:tam (?:dung|ngung)|pause|khoan)\\b.*");
    public static final Pattern RESUME = Pattern.compile("^(?:chay |lam |bat dau )?(?:tiep(?: tuc)?|lai)(?: di| nao| thoi)?$");
    public static final Pattern EXTEND = Pattern.compile("^(?:chua xong[, ]*)?(?:them|cong them|cho them) " + LENGTH + "(?: nua)?$");
    public static final Pattern MUTE = Pattern.compile("^dung (?:nhan|lam phien|goi|bao)(?: gi| tin)?\\b.*");
    public static final Pattern RESTART = Pattern.compile("^(?:bat dau|lam|tinh|dem) lai(?: tu dau)?$");
    public static final Pattern DONE_EARLY = Pattern.compile("^(?:lam )?xong (?:som |het )?roi$|^xong(?: som)?$");
    public static final Pattern NEW_LENGTH = Pattern.compile("^(?:a |lan nay |hiep nay |doi thanh |sua thanh )*" + LENGTH + "(?: thoi| di)?$");
    public static final Pattern CHANGE_TASK = Pattern.compile("^(?:doi|chuyen) (?:sang|qua) (.+)$");
    public static final Pattern NEXT_TASK = Pattern.compile("^xong .+?[, ]+(?:chuyen|doi|gio) (?:sang|qua|lam) (.+)$");

    /** Câu chỉ có nghĩa khi đang đếm giờ. */
    public static final Pattern CONTROL = Pattern.compile("^(?:chay|lam) tiep(?: di)?$|^con (?:bao lau|may phut)(?: nua)?$|^(?:dang )?hiep may(?: roi)?$|^tam (?:dung|ngung)\\b.*");

    // ---- hết giờ
    public static final Pattern AGAIN = Pattern.compile("^(?:lam |them |chay )?(?:mot |1 )?hiep (?:nua|moi|tiep)(?: di)?$|^(?:lam )?(?:tiep|nua)(?: di| tuc| nao)*$");
    public static final Pattern ENOUGH = Pattern.compile("^(?:thoi )?(?:hom nay )?(?:the la )?du roi$|^thoi (?:hom nay )?(?:nghi|du)(?: thoi| roi)?$|^nghi thoi$");
    public static final Pattern DISTRACTED = Pattern.compile(".*\\b(?:luot|nghich|choi) (?:dien thoai|face|tiktok|mang)\\b.*|^khong tap trung (?:duoc|noi)$");
    public static final Pattern DISCARD = Pattern.compile("^(?:dung tinh|bo|xoa) (?:hiep|phien|lan) (?:vua roi|vua xong|do|nay)$");

    // ---- thống kê
    public static final Pattern TODAY = Pattern.compile("^hom nay (?:minh )?(?:tap trung|lam|hoc)(?: duoc)? (?:bao lau|may tieng|bao nhieu(?: phut| tieng| hiep)?|may hiep)(?: roi)?$");
    public static final Pattern YESTERDAY = Pattern.compile("^(?:con |the )*hom qua(?: (?:minh )?(?:co lam gi khong|tap trung.*|thi sao|the nao))?$");
    public static final Pattern WEEK = Pattern.compile("^tuan nay (?:minh )?(?:the nao|tap trung.*|duoc (?:bao lau|may tieng))$");
    public static final Pattern BY_TASK = Pattern.compile("^rieng (.+?) (?:duoc |thi )?(?:may tieng|bao lau|bao nhieu(?: phut| tieng)?|sao)(?: roi)?$");
    public static final Pattern GOAL = Pattern.compile("^(?:dat )?muc tieu (?:tap trung )?(?:moi|hang|mot) ngay (\\d{1,2}(?:[.,]5)?) ?(tieng|gio|h|phut)(?: (ruoi))?$");
    public static final Pattern GOAL_OFF = Pattern.compile("^(?:tat|bo|xoa) muc tieu(?: di)?$");
    public static final Pattern GOAL_CHECK = Pattern.compile("^(?:da )?(?:dat|du) muc tieu chua$|^muc tieu (?:the nao|sao) roi$");
    public static final Pattern BEST_HOUR = Pattern.compile("^(?:may gio|luc nao|khi nao|gio nao)(?: thi)? (?:minh )?tap trung (?:tot|nhieu|cao) nhat$");

    private PomodoroPatterns() {
    }
}
