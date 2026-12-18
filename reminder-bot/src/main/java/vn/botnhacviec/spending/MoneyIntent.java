package vn.botnhacviec.spending;

import vn.botnhacviec.parser.ChatLanguage;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.regex.Pattern;

/** Chỉ phân loại giao dịch có số tiền. Lịch và ghi chú đi qua luồng hội thoại cũ. */
enum MoneyIntent {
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
            + "|tra da|khach san|nha nghi|homestay|thue|nha tro|tien nha|tien tro|tien dien|tien mang|internet|hoc phi|vien phi|kham|thuoc|cat toc|ve phim|xem phim|ship|shopee|thanh toan|dong tien|nap tien|chuyen cho|gui cho|tra tien|tra no|het|ton|chi tieu|tieu|da chi|vua chi");
    private static final Pattern DONE = words("vua|da|xong|roi|luc nay|hoi nay|ban nay|khi nay");
    private static final Pattern CLOCK = Pattern.compile("\\b(\\d{1,2})(?:h|g|:| gio)(\\d{1,2})?\\b");
    private static final Pattern PERIOD = words("sang nay|trua nay|chieu nay|toi nay|dem nay");
    private static final Pattern SIGNED = Pattern.compile("^[+-]\\s*(?=\\d)");

    static boolean money(String f) {
        var m = SpendingText.MONEY.matcher(SIGNED.matcher(f).replaceFirst(""));
        while (m.find()) {
            if (m.group(2) != null || m.group(1).matches("[1-9]\\d{3,7}|\\d{1,3}(?:[.,]\\d{3})+")) return true;
        }
        return false;
    }

    static MoneyIntent detect(String text, LocalDate today, LocalTime now, boolean active) {
        String f = ChatLanguage.fold(text);
        // Ngày có thể đứng trước chữ chi: “10/12 chi: 90k xe”.
        boolean explicit = SpendingText.PREFIX.matcher(SpendingText.DATE.matcher(f).replaceFirst("").strip()).find();
        String keywords = ChatLanguage.fold(ChatLanguage.maskProducts(text));
        if (PLAN.matcher(keywords).find() || OTHER_DATA.matcher(keywords.replace("tra sua","tra milk")).find() || ChatLanguage.password(text)
                || f.matches(".*[$€£?=].*")) return OTHER;
        if (!money(f) && !explicit && !(active && f.matches("\\d+"))) return OTHER;
        if (f.matches(".*\\b(?:ngay mot|toi thu|sang thu|chieu thu)\\b.*")) return OTHER;
        if (ChatLanguage.negative(text) || NEGATIVE.matcher(keywords).find()) return SKIP;
        LocalDate day = SpendingText.day(f, today);
        if (day != null && day.isAfter(today)) return OTHER;
        boolean completed = DONE.matcher(f).find() || day != null && day.isBefore(today);
        var clock = CLOCK.matcher(f);
        if (clock.find() && !completed) {
            int h = Integer.parseInt(clock.group(1));
            int min = clock.group(2) == null ? 0 : Integer.parseInt(clock.group(2));
            if (h < 12 && f.matches(".*\\b(?:chieu nay|toi nay|dem nay)\\b.*")) h += 12;
            if (h > 23 || min > 59 || !LocalTime.of(h, min).isBefore(now)
                    || day == null && !words("het|ton|thanh toan").matcher(f).find()) return OTHER;
        }
        var period = PERIOD.matcher(f);
        if (!completed && period.find()) {
            int hour = switch (period.group()) {
                case "sang nay" -> 8;
                case "trua nay" -> 12;
                case "chieu nay" -> 14;
                case "toi nay" -> 20;
                default -> 22;
            };
            if (now.getHour() < hour) return OTHER;
        }
        if (f.startsWith("+")) return INCOME;
        if (f.startsWith("-")) return EXPENSE;
        if (words("vay|muon tien|cho muon|chuyen khoan noi bo|rut tien").matcher(f).find()) return AMBIGUOUS;
        if (f.matches(".*\\b(?:tra luong cho|tra tien|minh tra|toi tra|toi cho|minh cho|chuyen cho|gui cho|cho me|cho bo|chuyen tien cho)\\b.*")
                && !f.contains("duoc") && !f.contains("khach tra")) return EXPENSE;
        if (IN.matcher(f).find() || f.matches("^(?:thu|ban) \\d.*") || f.matches(".*\\bduoc (?:\\S+ )?(?:cho|chuyen|tang|gui)\\b.*")
                || f.matches(".*\\b(?:duoc|nhan ve|cong ty tra) \\d.*") && !OUT.matcher(f).find()) return INCOME;
        if (explicit || OUT.matcher(f).find() || active) return EXPENSE;
        return AMBIGUOUS;
    }

    static String prepare(String text) {
        String s = SIGNED.matcher(text).replaceFirst("");
        var clock = CLOCK.matcher(ChatLanguage.fold(s));
        if (clock.find()) s = (s.substring(0, clock.start()) + " " + s.substring(clock.end())).strip();
        return s;
    }

    static String cleanLabel(String label) {
        return label.replaceFirst("(?iuU)^(?:(?:mình|minh|tôi|tui|tớ|t|em|vừa|vua|đã|da|mới|moi)\\s+)+", "")
                .replaceFirst("(?iuU)\\s+(?:hết|het|nhé|nhe|nha|ạ|rồi|roi|nhá|thôi|thoi)(?:\\s+(?:nhé|nhe|nha|ạ))?$", "").strip();
    }

    private static final Pattern FOOD = words("an|uong|com|pho|bun|mi|banh|cafe|cf|coffee|ca phe|tra sua|do an|tra da|hu tieu");

    static boolean food(String label) {
        String f = ChatLanguage.fold(label);
        return f.matches("(?:bua )?(?:sang|trua|toi)") || FOOD.matcher(f).find();
    }

    static String category(String label, boolean income) {
        String f = ChatLanguage.fold(label);
        if (income) {
            if (words("luong|thuong|tien cong").matcher(f).find()) return "Lương và thưởng";
            if (f.contains("hoan tien")) return "Hoàn tiền";
            if (words("cho|tang|li xi").matcher(f).find()) return "Quà tặng";
            return "Thu khác";
        }
        if (food(label)) return "Ăn uống";
        if (words("di lai").matcher(f).find()) return "Đi lại";
        if (words("taxi|xang|xe|grab|ve tau|may bay").matcher(f).find()) return "Đi lại";
        if (words("khach san|nha nghi|homestay").matcher(f).find()) return "Lưu trú";
        if (words("tien dien|tien nha|tien tro|tien nuoc|tien mang").matcher(f).find()) return "Sinh hoạt";
        if (words("mua|sieu thi|shopee").matcher(f).find()) return "Mua sắm";
        return "Chi khác";
    }
}
