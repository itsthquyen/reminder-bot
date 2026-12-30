package vn.botnhacviec.nag.constants;

import java.util.regex.Pattern;

/** Mẫu câu đặt lời nhắc lặp từ lúc làm xong và luân phiên người làm. Câu đã bỏ dấu. */
public final class ReminderCarePatterns {

    private static final String ASK = "^(?:nhac (?:lai )?(?:(?:toi|minh|em|tui) )?)?";
    private static final String GAP = "(\\d{1,3}|mot|hai|ba|bon|nam|sau) (ngay|tuan|thang|nam)";
    private static final String AGAIN = "(?:,? (?:thi )?nhac(?: lai)?(?: (?:toi|minh|em|tui))?)?$";

    /** “thay lõi lọc nước, 3 tháng sau khi làm xong nhắc lại”: việc, số, đơn vị. */
    public static final Pattern THING_FIRST = Pattern.compile(ASK + "(.+?),? " + GAP + " sau (?:khi|lan)(?: lam)? (?:xong|truoc|cuoi)" + AGAIN);
    /** “thay lõi lọc nước 3 tháng một lần tính từ lúc làm xong”. */
    public static final Pattern EVERY_FROM_DONE =
            Pattern.compile(ASK + "(.+?),? (?:cu )?" + GAP + " (?:(?:mot|1) lan,? )?(?:tinh |ke )?tu (?:luc |khi |lan )?(?:lam )?xong" + AGAIN);
    /** “nhắc 3 tháng sau khi thay lõi lọc nước xong”: số, đơn vị, việc. */
    public static final Pattern GAP_FIRST = Pattern.compile(ASK + GAP + " sau khi (.+?) xong" + AGAIN);

    private static final String WHEN = "((?:moi|hang|cu|thu|toi|sang|trua|chieu|chu nhat|ngay|\\d{1,2} ?(?:h|gio|:)).*)";
    /** “luân phiên rửa bát: mẹ, Nam mỗi ngày 20h”: việc, tên, giờ. */
    public static final Pattern TURNS_LIST = Pattern.compile("^luan phien (.+?) ?: ?(.+?),? " + WHEN + "$");
    /** “mẹ và Nam luân phiên rửa bát mỗi ngày 20h”: tên, việc, giờ. */
    public static final Pattern TURNS_NAMES = Pattern.compile("^(.+?) (?:thay phien|luan phien)(?: nhau)? (.+?),? " + WHEN + "$");
    public static final Pattern TURNS_WITHOUT_TIME = Pattern.compile("^(?:luan phien .+:.+|.+ (?:va|,) .+ (?:thay phien|luan phien) .+)$");
    public static final Pattern NAMES = Pattern.compile("(?iuU)\\s*,\\s*|\\s+(?:và|va|với|voi)\\s+");
    public static final int MIN_PEOPLE = 2;
    public static final int MAX_PEOPLE = 10;
    public static final int MAX_NAME = 40;

    private ReminderCarePatterns() {
    }
}
