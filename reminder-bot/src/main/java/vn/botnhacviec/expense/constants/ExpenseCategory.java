package vn.botnhacviec.expense.constants;

import vn.botnhacviec.expense.utils.MoneyIntent;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.util.List;
import java.util.regex.Pattern;

/** A specific item wins over a generic word such as “xe”, “mua” or “ăn”. */
public record ExpenseCategory(String group, String detail) {
    public static final List<String> GROUPS = List.of("Ăn uống","Đi lại","Lưu trú","Mua sắm","Sinh hoạt",
            "Thực phẩm","Sức khỏe","Học tập","Gia đình","Thú cưng","Quà tặng và hiếu hỉ",
            "Chăm sóc cá nhân","Thể thao","Giải trí","Tài chính","Công việc","Chi khác");

    private record Rule(ExpenseCategory category, Pattern pattern) {}
    private static Rule item(String group, String detail, String aliases) {
        return new Rule(new ExpenseCategory(group,detail),
                Pattern.compile("\\b(?:" + ChatLanguage.fold(detail) + "|" + aliases + ")\\b"));
    }

    private static final List<Rule> ITEMS = List.of(
            item("Mua sắm", "Phí giao hàng", "phi ship|tien ship|phi van chuyen|ship hang|cuoc ship"),
            item("Chăm sóc cá nhân", "Mỹ phẩm", "skincare|duong da|kem chong nang|sua rua mat|son moi|dau goi|sua tam|kem danh rang"),
            item("Chăm sóc cá nhân", "Tóc và làm đẹp", "cat toc|hot toc|lam toc|nhuom toc|goi dau|lam nail|lam mong|spa|massage"),
            item("Mua sắm", "Điện tử", "mua dien thoai|tai nghe|sac du phong|cap sac|laptop|ban phim|chuot may tinh|phu kien dien thoai"),
            item("Công việc", "Chi phí chạy app", "phi app|phi grab|phi san|chiet khau app|phi nen tang"),
            item("Tài chính", "Phí ngân hàng", "phi atm|phi chuyen khoan|phi thuong nien|phi duy tri|phi quan ly tai khoan|phi sms|phi rut tien"),
            item("Sinh hoạt", "Điện thoại", "cuoc dt|cuoc dien thoai|the cao|nap dt|nap dien thoai|nap the dien thoai|goi data|(?:goi|nap|data|mang) [345]g|cuoc di dong"),
            item("Thú cưng", "Đồ cho thú cưng", "cat meo|cat ve sinh|hat meo|hat cho meo|hat cho cho|pate meo|pate cho meo|thuc an (?:cho )?(?:cho|meo|thu cung)|do an cho (?:cho|meo)"),
            item("Thú cưng", "Thú y", "bac si thu y|kham (?:cho |cho con )?(?:cho|meo)|tiem phong (?:cho )?(?:cho|meo)"),
            item("Gia đình", "Bỉm sữa", "bim|ta cho be|ta em be|sua bot|sua cho (?:be|con)|sua cong thuc|sua em be|tien ta"),
            item("Gia đình", "Trông trẻ", "giu tre|gui tre|bao mau|nha tre|tien trong con|tien gui con"),
            item("Gia đình", "Biếu bố mẹ", "bieu (?:bo|me|ba|ma|cha)|gui (?:tien )?(?:ve nha|cho bo me)|phung duong|chu cap"),
            item("Quà tặng và hiếu hỉ", "Đám cưới", "mung cuoi|di cuoi|an cuoi|tien cuoi|tiec cuoi|phong bi cuoi|dam hoi"),
            item("Quà tặng và hiếu hỉ", "Hiếu hỉ", "hieu hy|phung dieu|phung vieng|vieng dam|dam tang|dam ma|di vieng|thoi noi|day thang|di dam"),
            item("Quà tặng và hiếu hỉ", "Quà tặng", "li xi|mung tuoi|mung tho|mung sinh nhat|mung tan gia|qua sinh nhat|qua sn|mua qua|qua tet|tang qua|qua ky niem|qua cho (?:bo|me|ban|nguoi yeu)"),
            item("Quà tặng và hiếu hỉ", "Từ thiện", "quyen gop|ung ho dong bao|ung ho quy|lam tu thien"),
            item("Sức khỏe", "Nha khoa", "nho rang|tram rang|han rang|lay cao rang|cao voi rang|kham rang|nieng rang"),
            item("Sức khỏe", "Khám chữa bệnh", "kham|vien phi|xet nghiem|sieu am|benh vien|phong mach|tiem phong|tiem vac ?xin|tien vien"),
            item("Sức khỏe", "Thuốc", "nha thuoc|duoc pham|vitamin"),
            item("Sức khỏe", "Bảo hiểm y tế", "bhyt|bao hiem suc khoe"),
            item("Học tập", "Học phí", "tien hoc|dong hoc|hoc them|hoc tieng anh|khoa hoc|tien truong|tien ban tru|hoc ielts"),
            item("Học tập", "Sách vở", "mua sach|giao trinh|dung cu hoc tap|van phong pham|in tai lieu|photo tai lieu|but bi|sach giao khoa"),
            item("Đi lại", "Bảo dưỡng xe", "sua xe|thay nhot|thay dau|va xe|va lop|rua xe|thay lop|bom xe|bao tri xe|bao duong o to|bao duong xe may|thay xam"),
            item("Đi lại", "Gửi xe", "giu xe|do xe|dau xe|ve thang gui xe|tien bai xe|gui bai|gui gara|gui oto|gui o to|phi bai xe|trong xe|ve gui xe"),
            item("Đi lại", "Xăng dầu", "xang|do dau xe|nhien lieu|sac xe|tien sac pin xe"),
            item("Đi lại", "Phí đường bộ", "phi duong|cau duong|cao toc|qua tram|vetc|phi cau|phi bot"),
            item("Đi lại", "Vé máy bay", "may bay|ve bay"),
            item("Đi lại", "Tàu xe", "ve xe|xe buyt|xe bus|ve tau|metro|xe khach|xe limousine|ve thang xe"),
            item("Sinh hoạt", "Điện nước", "tien dien nuoc|hoa don dien nuoc"),
            item("Sinh hoạt", "Tiền điện", "hoa don dien|dong dien|dien luc|tien dien sinh hoat"),
            item("Sinh hoạt", "Tiền nước", "hoa don nuoc|dong nuoc|nuoc sinh hoat"),
            item("Sinh hoạt", "Tiền nhà", "tien tro|nha tro|thue nha|tien phong tro|thue tro|thue phong tro|tien thue phong|tien thue nha|tien ktx|ky tuc xa|chu tro"),
            item("Sinh hoạt", "Internet", "wifi|wi fi|tien mang|cuoc mang|cap quang|tien net|mang fpt"),
            item("Sinh hoạt", "Phí chung cư", "phi quan ly|phi dich vu toa nha|phi ve sinh|tien rac"),
            item("Sinh hoạt", "Đồ gia dụng", "nuoc giat|nuoc rua chen|bot giat|giay ve sinh|binh gas|doi gas|tien gas|noi com dien|may giat|tu lanh|sua ong nuoc|sua dieu hoa"),
            item("Sinh hoạt", "Giặt ủi", "giat la|giat say|giat do"),
            item("Lưu trú", "Khách sạn", "nha nghi|homestay|hostel|resort|booking phong"),
            item("Ăn uống", "Cà phê", "ca phe|cafe|cf|caphe|coffee|bac xiu|latte|espresso|cappuccino"),
            item("Ăn uống", "Trà sữa", "trasua|tra sua tran chau|matcha"),
            item("Ăn uống", "Đồ uống", "tra da|nuoc ep|sinh to|nuoc mia|tra dao|tra chanh|nuoc ngot|nuoc suoi|nuoc dong chai|nuoc loc|chai nuoc|tra tac|tra quat"),
            item("Ăn uống", "Ăn vặt", "banh trang|banh ngot|snack|kho ga|an xe|an dem|an kem"),
            item("Ăn uống", "Ăn ngoài", "nha hang|di nhau|nhau|quan nhau|lau|buffet|tiec tat nien|bia|ruou"),
            item("Ăn uống", "Đặt đồ ăn", "grab ?food|shopp?ee? ?food|be ?food|ship do an|dat mon|order do an"),
            item("Đi lại", "Taxi", "xe om|xe cong nghe|xanh ?sm|be ?bike|be ?car|di be|dat be"),
            item("Đi lại", "Grab", "grab ?bike|grab ?car|grap"),
            item("Ăn uống", "Ăn sáng", "bua sang|com sang|diem tam"),
            item("Ăn uống", "Ăn trưa", "bua trua|com trua|com van phong"),
            item("Ăn uống", "Ăn tối", "bua toi|com toi"),
            item("Ăn uống", "Bữa ăn", "com|pho|bun|banh mi|mi quang|hu tieu|xoi|banh cuon|banh canh|mi tom|chao long|banh bao|mi cay|mi y|com tam|pho bo"),
            item("Thực phẩm", "Đi chợ", "tien cho|ca chua|khoai tay|dau phu|rau muong|mua rau|mua thit|mua ca tuoi|thit heo|thit bo|mua gao|mua trung|trai cay|hoa qua|mua do nau|rau cu|gao an"),
            item("Thực phẩm", "Siêu thị", "winmart|coopmart|bach hoa xanh|big c|lotte mart"),
            item("Thể thao", "Gym", "phong tap|the tap|tien tap|yoga|pilates|fitness"),
            item("Thể thao", "Sân bãi", "cau long|da bong|tien san|thue san|pickleball|boi loi|ve boi|bong da|tennis"),
            item("Giải trí", "Phim ảnh", "xem phim|ve phim|rap phim|rap chieu|cgv|lotte cinema"),
            item("Giải trí", "Thuê bao số", "netflix|spotify|youtube premium|youtube pre|icloud|google one|chatgpt plus|goi chatgpt|canva pro|apple music"),
            item("Giải trí", "Vui chơi", "karaoke|concert|ve nhac|ve vao cong|ve tham quan|khu vui choi|nap game|tien game|board game"),
            item("Mua sắm", "Quần áo", "mua ao|mua quan(?! an)|ao khoac|ao thun|ao so mi|mua vay|mua dam|mua do mac|thoi trang"),
            item("Mua sắm", "Giày dép", "mua giay|mua dep|sneaker|doi giay|doi dep"),
            item("Mua sắm", "Mua online", "shopp?ee?|lazada|tiktok shop|tiki|mua tren mang|dat hang online"),
            item("Tài chính", "Bảo hiểm", "bhxh|bao hiem nhan tho|bao hiem xe"),
            item("Công việc", "Vật tư", "nhap hang|nguyen lieu|vat lieu|mua bao bi|tien hang nhap|phi quang cao|chay quang cao")
    );
    private static final List<Rule> PARENTS = GROUPS.stream().map(g -> new Rule(new ExpenseCategory(g,""),
            Pattern.compile("\\b" + ChatLanguage.fold(g) + "\\b"))).toList();

    /** Cách gọi khác của cả nhóm, chỉ xét khi không khớp nhóm nào ở trên. */
    private static final List<Rule> OTHER_NAMES = List.of(
            new Rule(new ExpenseCategory("Gia đình",""), Pattern.compile("\\bcon cai\\b")),
            new Rule(new ExpenseCategory("Chăm sóc cá nhân",""), Pattern.compile("\\blam dep\\b")),
            new Rule(new ExpenseCategory("Sinh hoạt",""), Pattern.compile("\\bnha cua\\b")),
            new Rule(new ExpenseCategory("Quà tặng và hiếu hỉ",""), Pattern.compile("\\bqua tang\\b")),
            new Rule(new ExpenseCategory("Mua sắm",""), Pattern.compile("\\bquan ao\\b")));

    private static final Pattern FOOD = Pattern.compile("\\b(?:an|uong|mi|banh|do an|tien an)\\b");
    private static final Pattern GENERIC_BUY = Pattern.compile("\\b(?:mua|sam)\\b");
    private static final Pattern VEHICLE = Pattern.compile("\\bxe\\b");
    private static final Pattern REPAIR = Pattern.compile("\\bsua (?:xe|ong nuoc|dieu hoa)\\b");

    public static boolean repair(String f) { return REPAIR.matcher(f).find(); }

    public static String intentWords(String f) {
        // Có chữ "chi" đứng trước thì "sửa điện thoại" là tiền công sửa, không phải lệnh sửa khoản.
        f = f.replaceFirst("^chi sua (?!(?:khoan|lai|thanh|dong|so|tien)\\b|[#\\d])(?!.*\\bthanh\\b)", "chi bao tri ");
        return REPAIR.matcher(f.replace("nho rang", "nha khoa")).replaceAll("bao tri");
    }

    public static ExpenseCategory find(String f) {
        if (f.contains("qua tang va hieu hi")) return new ExpenseCategory("Quà tặng và hiếu hỉ","");
        for (Rule r : ITEMS) if (r.pattern.matcher(f).find()) return r.category;
        for (Rule r : PARENTS) if (r.pattern.matcher(f).find()) return r.category;
        for (Rule r : OTHER_NAMES) if (r.pattern.matcher(f).find()) return r.category;
        return null;
    }

    public static ExpenseCategory classify(String label, String override) {
        String f = ChatLanguage.fold(label);
        var match = find(f);
        if (override != null && (match == null || !override.equals(match.group)))
            return new ExpenseCategory(override,"");
        if (match != null) return match;
        if (f.matches("sang|trua|toi")) return find("an " + f);
        if (FOOD.matcher(f.replace("du an","")).find())
            return new ExpenseCategory("Ăn uống","");
        if (VEHICLE.matcher(f).find()) return new ExpenseCategory("Đi lại","");
        if (GENERIC_BUY.matcher(f).find()) return new ExpenseCategory("Mua sắm","");
        return new ExpenseCategory("Chi khác","");
    }

    /** Có đúng nhóm lớn hoặc nhóm nhỏ tên này không. */
    public static boolean known(String name) {
        return GROUPS.contains(name) || ITEMS.stream().anyMatch(r -> r.category.detail.equals(name));
    }

    public String name() { return detail.isEmpty() ? group : detail; }
    public String display() { return detail.isEmpty() ? group : group + " › " + detail; }
    public boolean includes(ExpenseCategory actual) {
        return group.equals(actual.group) && (detail.isEmpty() || detail.equals(actual.detail));
    }

    public static boolean followUp(String f) {
        String name = f.replaceFirst("^(?:the |con |vay )", "").replaceFirst(" thi sao$", "");
        String shortName = name.replaceFirst("^tien ", "");
        return ITEMS.stream().anyMatch(r -> r.pattern.matcher(name).matches() || r.pattern.matcher(shortName).matches()) ||
                PARENTS.stream().anyMatch(r -> r.pattern.matcher(name).matches());
    }

    public static boolean query(String f) {
        return !MoneyIntent.money(f) && find(f) != null &&
                f.matches(".*\\b(?:chi|tieu|ton|het|bao nhieu|may tien|bn|thong ke|bao cao|xem|hom nay|hom qua|tuan nay|tuan truoc|thang (?:nay|truoc|\\d{1,2}))\\b.*")
                && !f.matches(".*\\b(?:calo|kcal|kg|bao nhieu lan|bao nhieu bua|may bua|bao nhieu lit)\\b.*");
    }
}
