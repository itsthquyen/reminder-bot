package vn.botnhacviec.ledger.utils;

import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.language.constants.SpendingTextPatterns;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.PlainTalkDetector;
import vn.botnhacviec.language.utils.SpendingText;
import vn.botnhacviec.ledger.constants.ExpenseCategory;
import vn.botnhacviec.ledger.constants.IncomeSource;
import vn.botnhacviec.ledger.constants.MoneyIntentPatterns;
import vn.botnhacviec.ledger.constants.MoneyIntentWords;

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
    private static final Pattern NEGATIVE =
            words("khong|ko|chua|k|chang|dung mua|huy|gia su|neu|khong phai|gia bao nhieu|dinh gia|bao gia|co nen|du khong|con thieu");
    private static final Pattern OTHER_DATA =
            words("stk|sdt|otp|cccd|ghi chu|ghi nho|luu|tim|sua|xoa|ma pin|usd|eur|dola|ngan sach|han muc|du toan|con lai|so du");
    private static final Pattern IN =
            words("thu nhap|thu ve|thu duoc|nhan|luong|thuong|hoan tien|tien vao|tien ve|kiem duoc|lai duoc|ban duoc|ban hang|khach "
                    + "tra|duoc tra|duoc cho|duoc tang|duoc chuyen|duoc gui|tip|li xi|tien cong|co tuc|tro cap"
            + "|(?:me|bo|ba|cha|anh|chi|ban|ong|ba ngoai|cong ty|sep|khach) (?:vua |moi |da )?(?:cho|tang|gui|chuyen|ck|tra)"
            + "|(?:cho|chuyen|ck|gui|tra|tang) (?:minh|toi|tui|em|t)");
    private static final Pattern OUT =
            words("an|uong|com|pho|bun|mi|banh|hu tieu|tra sua|ca phe|cafe|cf|coffee|nuoc|do an|nha hang|an vat|mua|sam|sieu thi|di cho"
            + "|xang|xe om|grab|be bike|taxi|gui xe|do xe|ve xe|ve tau|ve may bay|di xe|xe buyt|phi duong|cuoc xe"
            + "|tra da|khach san|nha nghi|homestay|thue|nha tro|tien nha|tien tro|tien dien|tien mang|internet|hoc phi|vien "
            + "phi|kham|thuoc|cat toc|ve phim|xem phim|ship|shopee|thanh toan|dong tien|nap tien|bieu|dong ho|dong hui|ung ho|quyen "
            + "gop|cong duc|mung cuoi|phi|nop|phat|chuyen cho|gui cho|tra tien|tra no|het|ton|chi tieu|tieu|da chi|vua chi");
    private static final Pattern DONE = words("vua|da|xong|roi|luc nay|hoi nay|ban nay|khi nay");
    private static final Pattern PERIOD = words("sang nay|trua nay|chieu nay|toi nay|dem nay");

    public static boolean money(String f) {
        var m = SpendingTextPatterns.MONEY.matcher(PlainTalkDetector.maskMeasuredNumbers(MoneyIntentPatterns.SIGNED.matcher(f).replaceFirst("")));
        while (m.find()) {
            if (m.group(2) != null || MoneyIntentPatterns.WRITTEN_AMOUNT.matcher(m.group(1)).matches()) return true;
        }
        return false;
    }

    public static MoneyIntent detect(String text, LocalDate today, LocalTime now, boolean active) {
        return Decision.firstOf(new MoneySentence(text, today, now, active), null,
                MoneyIntent::readWords, MoneyIntent::notMoney, MoneyIntent::inTheFuture, MoneyIntent::signsAndGifts,
                MoneyIntent::spendingWords, MoneyIntent::incomeWords, MoneyIntent::fallback);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class MoneySentence {
        private final String text;
        private final LocalDate today;
        private final LocalTime now;
        private final boolean active;
        private String f;
        private boolean explicit;
        private String intentText;
        private String keywords;
        private ExpenseCategory expense;

        private MoneySentence(String text, LocalDate today, LocalTime now, boolean active) {
            this.text = text;
            this.today = today;
            this.now = now;
            this.active = active;
        }
    }

    /** Kế hoạch, dữ liệu khác, mật khẩu: không phải câu tiền. */
    private static Decision<MoneyIntent> readWords(MoneySentence turn) {
        turn.f = ChatLanguage.fold(turn.text);
        // Ngày có thể đứng trước chữ chi: “10/12 chi: 90k xe”.
        turn.explicit = SpendingTextPatterns.PREFIX.matcher(SpendingTextPatterns.DATE.matcher(turn.f).replaceFirst("").strip()).find();
        turn.intentText = IncomeSource.intentText(turn.text);
        turn.keywords = ChatLanguage.fold(ChatLanguage.maskProducts(turn.intentText));
        // “Nhổ” and “sửa” here describe a service, not a reminder or an edit.
        turn.keywords = MoneyIntentPatterns.SOUR_FOOD.matcher(ExpenseCategory.intentWords(turn.keywords)).replaceAll("$1");
        turn.keywords = MoneyIntentPatterns.SMALL_ONES.matcher(turn.keywords).replaceAll("$1");
        if (PLAN.matcher(turn.keywords).find() || OTHER_DATA.matcher(turn.keywords.replace("tra sua","tra milk")).find() || ChatLanguage.password(turn.text)
                || MoneyIntentPatterns.FOREIGN_OR_FORMULA.matcher(turn.f).matches()) return Decision.of(OTHER);
        return Decision.next();
    }

    /** Không có số tiền, câu phủ định, tiền chưa về. */
    private static Decision<MoneyIntent> notMoney(MoneySentence turn) {
        if (!money(turn.f) && !turn.explicit && !(turn.active && turn.f.matches("\\d+"))) return Decision.of(OTHER);
        if (PlainTalkDetector.mentionsMoneyOnly(turn.f)) return Decision.of(OTHER);
        if (MoneyIntentPatterns.NGAY_MOT_TOI_THU.matcher(turn.f).matches()) return Decision.of(OTHER);
        if (ChatLanguage.negative(turn.intentText) || NEGATIVE.matcher(turn.keywords).find()) return Decision.of(SKIP);
        if (IncomeSource.holdReason(turn.f) != null) return Decision.of(SKIP);
        return Decision.next();
    }

    /** Ngày, giờ chưa tới thì chưa phải khoản đã chi. */
    private static Decision<MoneyIntent> inTheFuture(MoneySentence turn) {
        LocalDate day = SpendingText.day(turn.f, turn.today);
        if (day != null && day.isAfter(turn.today)) return Decision.of(OTHER);
        boolean completed = DONE.matcher(turn.f).find() || day != null && day.isBefore(turn.today);
        var clock = MoneyIntentPatterns.CLOCK.matcher(turn.f);
        if (clock.find() && !completed) {
            int h = Integer.parseInt(clock.group(1));
            int min = clock.group(2) == null ? 0 : Integer.parseInt(clock.group(2));
            if (h < 12 && MoneyIntentPatterns.CHIEU_NAY_TOI_DEM.matcher(turn.f).matches()) h += 12;
            if (h > 23 || min > 59 || !LocalTime.of(h, min).isBefore(turn.now)
                    || day == null && !words("het|ton|thanh toan").matcher(turn.f).find()) return Decision.of(OTHER);
        }
        var period = PERIOD.matcher(turn.f);
        if (!completed && period.find()) {
            int hour = switch (period.group()) {
                case MoneyIntentWords.SANG_NAY -> 8;
                case MoneyIntentWords.TRUA_NAY -> 12;
                case MoneyIntentWords.CHIEU_NAY -> 14;
                case MoneyIntentWords.TOI_NAY -> 20;
                default -> 22;
            };
            if (turn.now.getHour() < hour) return Decision.of(OTHER);
        }
        return Decision.next();
    }

    /** Dấu cộng trừ, tiền mừng, vay mượn. */
    private static Decision<MoneyIntent> signsAndGifts(MoneySentence turn) {
        if (turn.f.startsWith("+")) return Decision.of(INCOME);
        if (turn.f.startsWith("-")) return Decision.of(EXPENSE);
        if (MoneyIntentPatterns.GIFT_EACH.matcher(turn.f).matches()) return Decision.of(SKIP);
        if (MoneyIntentPatterns.GIFT_TO_ME.matcher(turn.f).matches()) return Decision.of(INCOME);
        if (MoneyIntentPatterns.GIFT_FROM_ME.matcher(turn.f).matches()) return Decision.of(EXPENSE);
        if (words("vay|muon tien|cho muon|chuyen khoan noi bo|rut tien").matcher(ChatLanguage.fold(ChatLanguage.maskProducts(turn.text)))
                .find()) return Decision.of(AMBIGUOUS);
        return Decision.next();
    }

    /** Từ chỉ khoản chi. */
    private static Decision<MoneyIntent> spendingWords(MoneySentence turn) {
        turn.expense = ExpenseCategory.find(turn.f);
        if (turn.expense != null && (MoneyIntentPatterns.NGAY_THANG_NAM_BUOI.matcher(turn.f).matches()
                || words("uoc tinh|du tru|du toan|tham khao|gia niem yet|don gia|gia ban|bao gia|trung binh").matcher(turn.f).find())) return Decision.of(SKIP);
        if (turn.expense != null && !MoneyIntentPatterns.DUOC_HOAN_TIEN_THU.matcher(turn.f).matches()
                && (turn.explicit && !turn.f.contains(MoneyIntentWords.HET_CA)
                        || words("mua|dong hoc|tra phi|phi app|phi grab|phi san|gui tien ve nha|bieu bo|bieu me|mung cuoi").matcher(turn.f)
                        .find()))
            return Decision.of(EXPENSE);
        return Decision.next();
    }

    /** Từ chỉ khoản thu. */
    private static Decision<MoneyIntent> incomeWords(MoneySentence turn) {
        if (words("khach (?:vua |moi |da )?tra tien").matcher(turn.f).find() && !turn.f.contains(MoneyIntentWords.TRA_TIEN_CHO_KHACH))
            return Decision.of(INCOME);
        if (MoneyIntentPatterns.TRA_LUONG_CHO_TIEN.matcher(turn.f).matches()
                && !turn.f.contains(MoneyIntentWords.DUOC) && !turn.f.contains(MoneyIntentWords.KHACH_TRA)) return Decision.of(EXPENSE);
        String incomeText = turn.f.replace("phi thuong nien","phi nam").replace("bao hiem nhan tho","bao hiem");
        if (IncomeSource.earned(incomeText) || IN.matcher(incomeText).find() || MoneyIntentPatterns.THU_BAN.matcher(turn.f).matches()
                || MoneyIntentPatterns.DUOC_CHO_CHUYEN_TANG.matcher(turn.f).matches()
                || MoneyIntentPatterns.DUOC_NHAN_VE_CONG.matcher(turn.f).matches() && !OUT.matcher(turn.f).find()) return Decision.of(INCOME);
        return Decision.next();
    }

    /** Còn lại: có dấu hiệu chi thì là chi, không thì chưa rõ. */
    private static Decision<MoneyIntent> fallback(MoneySentence turn) {
        if (turn.explicit || OUT.matcher(turn.f).find() || turn.expense != null || turn.active) return Decision.of(EXPENSE);
        return Decision.of(AMBIGUOUS);
    }

    public static String prepare(String text) {
        String s = MoneyIntentPatterns.SIGNED.matcher(text).replaceFirst("");
        var clock = MoneyIntentPatterns.CLOCK.matcher(ChatLanguage.fold(s));
        if (clock.find()) s = (s.substring(0, clock.start()) + " " + s.substring(clock.end())).strip();
        return s;
    }


    public static String category(String label, boolean income) {
        return income ? IncomeSource.category(label) : ExpenseCategory.classify(label,null).group();
    }
}
