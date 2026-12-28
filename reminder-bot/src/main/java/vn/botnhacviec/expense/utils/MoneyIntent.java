package vn.botnhacviec.expense.utils;

import vn.botnhacviec.conversation.utils.PlainTalkDetector;
import vn.botnhacviec.expense.constants.ExpenseCategory;
import vn.botnhacviec.expense.constants.ExpenseWords;
import vn.botnhacviec.expense.constants.IncomeSource;
import vn.botnhacviec.expense.constants.MoneyIntentPatterns;
import vn.botnhacviec.expense.constants.SpendingTextPatterns;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.regex.Pattern;

/** Chỉ phân loại giao dịch có số tiền. Lịch và ghi chú đi qua luồng hội thoại cũ. */
public enum MoneyIntent {
    INCOME, EXPENSE, AMBIGUOUS, SKIP, OTHER;

    private static Pattern words(String alternatives) {
        return Pattern.compile("\\b(?:" + alternatives + ")\\b");
    }
    private static final Pattern PLAN = words("nhac|nho|dat lich|hen gio|ngmai|nmai|smai|cmai|mai|mot ngay nua|ngay kia|tuan sau|thang sau"
            + "|thu [2-7]|chu nhat|cn|se|sap|du tinh|du kien|dinh|can|phai|ke hoach|moi ngay|hang ngay|hang thang|moi thang|hang tuan"
            + "|moi (?:sang|trua|chieu|toi)|(?:phut|tieng|gio|ngay|tuan) nua|\\d+(?:p|h) (?:nua|nx)");
    private static final Pattern NEGATIVE = words("khong|ko|chua|k|chang|dung mua|huy|gia su|neu|khong phai|gia bao nhieu|dinh gia|bao gia|co nen|du khong|con thieu");
    private static final Pattern OTHER_DATA = words("stk|sdt|otp|cccd|ghi chu|ghi nho|luu|tim|sua|xoa|ma pin|usd|eur|dola|ngan sach|han muc|du toan|con lai|so du");
    private static final Pattern IN = words("thu nhap|thu ve|thu duoc|nhan|luong|thuong|hoan tien|tien vao|tien ve|kiem duoc|lai duoc|ban duoc|ban hang|khach tra|duoc tra|duoc cho|duoc tang|duoc chuyen|duoc gui|tip|li xi|tien cong|co tuc|tro cap"
            + "|(?:me|bo|ba|cha|anh|chi|ban|ong|ba ngoai|cong ty|sep|khach) (?:vua |moi |da )?(?:cho|tang|gui|chuyen|ck|tra)"
            + "|(?:cho|chuyen|ck|gui|tra|tang) (?:minh|toi|tui|em|t)");
    private static final Pattern OUT = words("an|uong|com|pho|bun|mi|banh|hu tieu|tra sua|ca phe|cafe|cf|coffee|nuoc|do an|nha hang|an vat|mua|sam|sieu thi|di cho"
            + "|xang|xe om|grab|be bike|taxi|gui xe|do xe|ve xe|ve tau|ve may bay|di xe|xe buyt|phi duong|cuoc xe"
            + "|tra da|khach san|nha nghi|homestay|thue|nha tro|tien nha|tien tro|tien dien|tien mang|internet|hoc phi|vien phi|kham|thuoc|cat toc|ve phim|xem phim|ship|shopee|thanh toan|dong tien|nap tien|bieu|dong ho|dong hui|ung ho|quyen gop|cong duc|mung cuoi|phi|nop|phat|chuyen cho|gui cho|tra tien|tra no|het|ton|chi tieu|tieu|da chi|vua chi");
    private static final Pattern DONE = words("vua|da|xong|roi|luc nay|hoi nay|ban nay|khi nay");
    private static final Pattern PERIOD = words("sang nay|trua nay|chieu nay|toi nay|dem nay");

    public static boolean money(String f) {
        var m = SpendingTextPatterns.MONEY.matcher(PlainTalkDetector.maskMeasuredNumbers(MoneyIntentPatterns.SIGNED.matcher(f).replaceFirst("")));
        while (m.find()) {
            if (m.group(2) != null || MoneyIntentPatterns.MONEY_PATTERN.matcher(m.group(1)).matches()) return true;
        }
        return false;
    }

    public static MoneyIntent detect(String text, LocalDate today, LocalTime now, boolean active) {
        String f = ChatLanguage.fold(text);
        // Ngày có thể đứng trước chữ chi: “10/12 chi: 90k xe”.
        boolean explicit = SpendingTextPatterns.PREFIX.matcher(SpendingTextPatterns.DATE.matcher(f).replaceFirst("").strip()).find();
        String intentText = IncomeSource.intentText(text);
        String keywords = ChatLanguage.fold(ChatLanguage.maskProducts(intentText));
        // “Nhổ” and “sửa” here describe a service, not a reminder or an edit.
        keywords = MoneyIntentPatterns.SOUR_FOOD.matcher(ExpenseCategory.intentWords(keywords)).replaceAll("$1");
        keywords = MoneyIntentPatterns.SMALL_ONES.matcher(keywords).replaceAll("$1");
        if (PLAN.matcher(keywords).find() || OTHER_DATA.matcher(keywords.replace("tra sua","tra milk")).find() || ChatLanguage.password(text)
                || MoneyIntentPatterns.DETECT_PATTERN.matcher(f).matches()) return OTHER;
        if (!money(f) && !explicit && !(active && f.matches("\\d+"))) return OTHER;
        if (PlainTalkDetector.mentionsMoneyOnly(f)) return OTHER;
        if (MoneyIntentPatterns.NGAY_MOT_TOI_THU.matcher(f).matches()) return OTHER;
        if (ChatLanguage.negative(intentText) || NEGATIVE.matcher(keywords).find()) return SKIP;
        if (IncomeSource.holdReason(f) != null) return SKIP;
        LocalDate day = SpendingText.day(f, today);
        if (day != null && day.isAfter(today)) return OTHER;
        boolean completed = DONE.matcher(f).find() || day != null && day.isBefore(today);
        var clock = MoneyIntentPatterns.CLOCK.matcher(f);
        if (clock.find() && !completed) {
            int h = Integer.parseInt(clock.group(1));
            int min = clock.group(2) == null ? 0 : Integer.parseInt(clock.group(2));
            if (h < 12 && MoneyIntentPatterns.CHIEU_NAY_TOI_DEM.matcher(f).matches()) h += 12;
            if (h > 23 || min > 59 || !LocalTime.of(h, min).isBefore(now)
                    || day == null && !words("het|ton|thanh toan").matcher(f).find()) return OTHER;
        }
        var period = PERIOD.matcher(f);
        if (!completed && period.find()) {
            int hour = switch (period.group()) {
                case ExpenseWords.SANG_NAY -> 8;
                case ExpenseWords.TRUA_NAY -> 12;
                case ExpenseWords.CHIEU_NAY -> 14;
                case ExpenseWords.TOI_NAY -> 20;
                default -> 22;
            };
            if (now.getHour() < hour) return OTHER;
        }
        if (f.startsWith("+")) return INCOME;
        if (f.startsWith("-")) return EXPENSE;
        if (MoneyIntentPatterns.GIFT_EACH.matcher(f).matches()) return SKIP;
        if (MoneyIntentPatterns.GIFT_TO_ME.matcher(f).matches()) return INCOME;
        if (MoneyIntentPatterns.GIFT_FROM_ME.matcher(f).matches()) return EXPENSE;
        if (words("vay|muon tien|cho muon|chuyen khoan noi bo|rut tien").matcher(ChatLanguage.fold(ChatLanguage.maskProducts(text))).find()) return AMBIGUOUS;
        var expense = ExpenseCategory.find(f);
        if (expense != null && (MoneyIntentPatterns.NGAY_THANG_NAM_BUOI.matcher(f).matches()
                || words("uoc tinh|du tru|du toan|tham khao|gia niem yet|don gia|gia ban|bao gia|trung binh").matcher(f).find())) return SKIP;
        if (expense != null && !MoneyIntentPatterns.DUOC_HOAN_TIEN_THU.matcher(f).matches()
                && (explicit && !f.contains(ExpenseWords.HET_CA) || words("mua|dong hoc|tra phi|phi app|phi grab|phi san|gui tien ve nha|bieu bo|bieu me|mung cuoi").matcher(f).find()))
            return EXPENSE;
        if (words("khach (?:vua |moi |da )?tra tien").matcher(f).find() && !f.contains(ExpenseWords.TRA_TIEN_CHO_KHACH))
            return INCOME;
        if (MoneyIntentPatterns.TRA_LUONG_CHO_TIEN.matcher(f).matches()
                && !f.contains(ExpenseWords.DUOC) && !f.contains(ExpenseWords.KHACH_TRA)) return EXPENSE;
        String incomeText = f.replace("phi thuong nien","phi nam").replace("bao hiem nhan tho","bao hiem");
        if (IncomeSource.earned(incomeText) || IN.matcher(incomeText).find() || MoneyIntentPatterns.THU_BAN.matcher(f).matches() || MoneyIntentPatterns.DUOC_CHO_CHUYEN_TANG.matcher(f).matches()
                || MoneyIntentPatterns.DUOC_NHAN_VE_CONG.matcher(f).matches() && !OUT.matcher(f).find()) return INCOME;
        if (explicit || OUT.matcher(f).find() || expense != null || active) return EXPENSE;
        return AMBIGUOUS;
    }

    public static String prepare(String text) {
        String s = MoneyIntentPatterns.SIGNED.matcher(text).replaceFirst("");
        var clock = MoneyIntentPatterns.CLOCK.matcher(ChatLanguage.fold(s));
        if (clock.find()) s = (s.substring(0, clock.start()) + " " + s.substring(clock.end())).strip();
        return s;
    }

    public static String cleanLabel(String label) {
        return MoneyIntentPatterns.HET_NHE_NHA_ROI.matcher(MoneyIntentPatterns.MINH_TOI_TUI_TO.matcher(label).replaceFirst("")).replaceFirst("").strip();
    }

    public static String category(String label, boolean income) {
        return income ? IncomeSource.category(label) : ExpenseCategory.classify(label,null).group();
    }
}
