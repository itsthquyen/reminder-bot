package vn.botnhacviec.personalitem.constants;

import java.util.regex.Pattern;

/** Mẫu câu PersonalItemConversationService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class PersonalItemConversationPatterns {

    public static final String HELP="""
            Sổ cá nhân · dùng trong chat riêng
            • Nhớ giúp tôi màu yêu thích là xanh
            • Thêm liên hệ Lan là bạn thân
            • Người yêu tôi tên Linh → Linh thích hoa tulip → Sinh nhật cô ấy 25/12
            • Nên mua gì tặng người yêu? · Linh thích gì?
            • /bantin 07:00 21:00 · /bantin tat
            • /taichinh · Xếp lịch mai đọc sách · Tìm giờ trống mai
            • Ảnh hóa đơn kèm /ocr · Giao dịch kèm /ocr thu hoặc /ocr chi
            • Sinh nhật Lan 20/10 · Còn bao lâu đến sinh nhật Lan?
            • Tạo dự án Website → Thêm việc làm API hạn mai → Việc đầu tiên xong rồi
            • Thêm hóa đơn tiền mạng 250k ngày 15 → Đã đóng tiền mạng
            • Mục tiêu MacBook 30tr trong 6 tháng → Góp 2tr vào quỹ MacBook
            • Theo dõi thói quen đọc sách lúc 20h → Hôm nay đã đọc sách
            • Báo cáo tài chính · Thống kê thói quen · Tìm tài liệu hóa đơn
            • Xem mục #12 · Xóa mục cá nhân #12
            """;
    public static final Pattern TOPIC=Pattern.compile("^(?:nguoi yeu |ban than |vo toi |chong toi |toi hay |minh hay |minh thuong |toi thich |minh thich |bao gio toi |khi nao toi |gio lam viec |hom nay toi |tuan nay |thang nay toi |xem quy |tien do quy |gop them |da tap |toi da |toi lam viec |toi thuong |toi muon mua |sinh nhat |/sotay|so tay ca nhan|xem muc|xoa muc ca nhan|bo nho|ban nho|ban dang nho|danh ba|lien he|danh sach|du an|hoa don|cac khoan co dinh|muc tieu|cac quy|tien do|thong ke thoi quen|thoi quen|tai lieu|bao cao tai chinh|phan tich tai chinh|tim tai lieu|sinh nhat|con bao lau|bao gio den|may ngay nua|mo du an|nho giup|hay nho|ghi nho rang|them lien he|tao du an|them viec|them cong viec|viec |them hoa don|moi thang|da |toi da |minh da |dong xong|tao muc tieu|toi muon|theo doi thoi quen|them thoi quen|danh dau thoi quen|hom nay da |hom nay xong|con viec|dong y|ok|xac nhan|huy|thoi|khong|cap nhat bo nho|quen thong tin).*");
    public static final Pattern PERSONAL_DELETE = Pattern.compile(
            "(?:xoa (?:muc nay|muc vua tao|muc vua luu|cai vua roi|muc do|muc ca nhan nay)(?: di)?|cai vua roi huy di)");
    public static final Pattern PERSONAL_EDIT = Pattern.compile(
            "^(sua|doi ten|chinh sua) (?:lai )?(?:muc nay|muc vua tao|muc vua luu|muc do|bo nho nay|cai vua roi) (?:thanh|sang) (.+)$");
    public static final Pattern COMPARE = Pattern.compile(
            "thang nay (?:(?:toi|t|minh|tui) )?(?:tieu|chi|xai) (?:nhieu|it) hon thang truoc (?:bn|bnh|bao nhieu)");
    public static final Pattern GIFT = Pattern.compile(
            "^(?:sap toi )?(?:(?:toi|minh) )?(?:nen )?(?:mua gi tang|tang qua gi cho|mua qua gi cho|goi y qua tang) (.+)$");
    public static final Pattern LIKE = Pattern.compile("^([\\p{L} ]{1,60}?) (?:rat )?thich (.+)$");
    public static final String RELATION = "nguoi yeu|ban than|vo|chong";
    public static final String PREF = "Sở thích của ";

    // handle
    public static final Pattern HANDLE_PATTERN = Pattern.compile("[.!?]+$");
    public static final Pattern TAO_MUC_TIEU_THEM = 
            Pattern.compile("^(?:tao muc tieu|them hoa don|moi thang ngay|toi muon mua|muc tieu|them thoi quen|tao du an|them viec|theo doi thoi quen) .*");
    public static final Pattern TAICHINH_DU_BAO_NGAN = Pattern.compile("/taichinh|du bao ngan sach|canh bao ngan sach");

    // amount
    public static final Pattern AMOUNT_PATTERN = Pattern.compile("[1-9]\\d{3,7}");

    // person
    public static final Pattern TOI_MINH = Pattern.compile(" (?:toi|minh)$");
    public static final Pattern CUA = Pattern.compile("^cua ");
    public static final Pattern CO_AY_ANH_BAN = Pattern.compile("co ay|anh ay|ban ay|nguoi ay|em ay");
    public static final Pattern PERSON_PATTERN = Pattern.compile(RELATION);

    // route
    public static final Pattern DONG_XAC_NHAN_OK = Pattern.compile("dong y|xac nhan|ok|huy|thoi|khong");
    public static final Pattern HUY_THOI_KHONG = Pattern.compile("huy|thoi|khong");
    public static final Pattern ROUTE_PATTERN = Pattern.compile("[+-]\\d+");
    public static final Pattern DUOC_KHONG_KO_HAY = Pattern.compile(".*\\b(?:duoc khong|duoc ko|duoc k|hay khong|hay la)\\b.*");
    public static final Pattern GHI_CHU_LUU_NOTE = Pattern.compile("^(ghi:|ghi chu |luu |note:|hoc:|nhac |dat lich |hen gio ).*");
    public static final Pattern XEM_MUC_XOA_CA = Pattern.compile("xem muc #\\d{1,18}|xoa muc ca nhan #\\d{1,18}");
    public static final Pattern BAO_GIO_KHI_NAO = 
            Pattern.compile("(?:bao gio|khi nao) toi (?:duoc )?nhan luong|gio lam viec (?:cua toi )?(?:la gi|the nao)");
    public static final Pattern ROUTE_PATTERN_3 = Pattern.compile("[1-9]|[12][0-9]|3[01]");
    public static final Pattern TOI_MINH_HAY_THUONG = Pattern.compile("(?:toi|minh) (?:hay |thuong )(?:uong|an) gi");
    public static final Pattern XEM_TIEN_DO_QUY = Pattern.compile("(?:xem|tien do) quy .+");
    public static final Pattern XEM_TIEN_DO_QUY_2 = Pattern.compile("^(?:xem|tien do) quy ");
    public static final Pattern MAY_HOM_NGAY_BAO = Pattern.compile(".*(?:may hom|may ngay|bao nhieu ngay)$");
    public static final Pattern TOI_MINH_HAY_THUONG_2 = Pattern.compile("toi|minh|toi hay|minh hay|toi thuong|minh thuong");
    public static final Pattern NHO_GIUP_HAY_GHI = 
            Pattern.compile("^(?:nho giup|hay nho|ghi nho|them lien he|cap nhat bo nho|quen thong tin|tao|them) .*");
    public static final Pattern CO_AY_ANH_BAN_2 = Pattern.compile("co ay|anh ay|ban ay|em ay|nguoi ay");
    public static final Pattern GI_NHUNG_CAI = Pattern.compile("gi|nhung gi|cai gi");
    public static final Pattern NEU_CHUA_KHONG_CO = Pattern.compile(".*\\b(?:neu|chua|khong|co le|hinh nhu|khum|ko)\\b.*");
    public static final Pattern CON_BAO_LAU_DEN = 
            Pattern.compile("^(?:(?:con bao lau den|bao gio den|may ngay nua den) )?sinh nhat (.+?)(?: la ngay nao| khi nao| ngay nao| con bao nhieu ngay)?$");
    public static final Pattern ROUTE_PATTERN_2 = Pattern.compile(".*\\d/\\d.*");
    public static final Pattern TOI_MINH_HAY_THUONG_3 = 
            Pattern.compile("(?:toi|minh) (?:hay |thuong )?thich (?:gi|uong gi|an gi)|(?:nguoi yeu|ban than|vo|chong) toi (?:ten )?la ai|(?:nguoi yeu|ban than|vo|chong) toi ten gi");
    public static final Pattern TOI = Pattern.compile(" toi ");
    public static final Pattern CUA_TOI_MINH_LA = Pattern.compile("^(.+?) cua (?:toi|minh) (?:la gi|la ai|the nao)$");
    public static final Pattern TIEN_DO_DU_AN = 
            Pattern.compile("^(?:tien do du an|mo du an|du an) (.+?)(?: duoc bao nhieu phan tram roi| den dau roi)?$");
    public static final Pattern TIEN_DO_SAO_ROI = Pattern.compile("tien do|tien do sao roi|du an duoc bao nhieu phan tram roi|con viec nao");
    public static final Pattern KHONG_CHUA_DUNG_GHI = Pattern.compile(".*\\b(?:khong|chua|dung ghi|khum|neu|du dinh|du kien)\\b.*");
    public static final Pattern NGUOI_YEU_BAN_THAN = 
            Pattern.compile("^(?:(nguoi yeu|ban than|vo|chong) toi ten (?:la )?|(?:toi|minh) (thich) |toi (lam viec) tu |toi thuong (nhan luong) ngay )(.+)$");
    public static final Pattern NAY_NO_DO = Pattern.compile(".*\\b(?:nay|no|do)(?: .*)?");
    public static final Pattern CAP_NHAT_BO_NHO = Pattern.compile("^cap nhat bo nho (.+?) thanh (.+)$");
    public static final Pattern NHO_GIUP_TOI_HAY = Pattern.compile("^(nho giup toi|hay nho|ghi nho rang|them lien he) (.+?) la (.+)$");
    public static final Pattern SINH_NHAT_LA_NGAY = Pattern.compile("^sinh nhat (.+?) (?:la |ngay )?(\\d{1,2})/(\\d{1,2})(?:/\\d{4})?$");
    public static final Pattern CUA_CO_AY_ANH = Pattern.compile("(?:cua )?(?:co ay|anh ay|ban ay|nguoi ay|em ay|(?:" + RELATION + ")(?: toi)?)");
    public static final Pattern TAO_DU_AN_GOM = Pattern.compile("^tao du an (.+?) (?:gom|co cac viec|voi cac viec)(?: cac viec| viec)? (.+)$");
    public static final Pattern GOM_CAC_VIEC = Pattern.compile("(?iuU).* (?:gồm|các việc) .*");
    public static final Pattern VA = Pattern.compile("(?iuU),| và ");
    public static final Pattern VIEC_THU_DAU_TIEN = Pattern.compile("^viec (?:thu )?(dau tien|nhat|hai|ba|[1-9][0-9]?) (?:da )?xong(?: roi)?$");
    public static final Pattern MOI_THANG_NGAY_TOI = 
            Pattern.compile("^moi thang ngay (\\d{1,2}) (?:toi |minh )?(?:dong |tra )?(.+?) (\\d[\\d.,]* *(?:k|tr|trieu|d|dong|ngan|nghin))$");
    public static final Pattern THEM_HOA_DON_MOI = 
            Pattern.compile("^(?:them hoa don |moi thang )(.*?) (\\d[\\d.,]* *(?:k|tr|trieu|d|dong|ngan|nghin)) (?:vao )?ngay (\\d{1,2})$");
    public static final Pattern TOI_MINH_DA_DONG = Pattern.compile("^(?:toi |minh )?(?:da dong |da thanh toan |dong xong )(.+?)(?: roi)?$");
    public static final Pattern THEM_HOA_DON_MOI_2 = Pattern.compile("^(?:them hoa don|moi thang ngay|tao muc tieu|muc tieu) .*");
    public static final Pattern TAO_MUC_TIEU_TOI = 
            Pattern.compile("^(?:tao muc tieu |muc tieu |toi muon tiet kiem mua |toi muon mua )(.+?) (\\d[\\d.,]* *(?:k|tr|trieu|d|dong|ngan|nghin)) trong ([1-9]\\d?) thang$");
    public static final Pattern TOI_MINH_VUA_GOP = Pattern.compile("^(?:toi |minh )?(?:vua )?(gop|bo them|rut) (.+?) (?:vao|khoi|tu) quy (.+)$");
    public static final Pattern THEO_DOI_THOI_QUEN = Pattern.compile("^(?:theo doi thoi quen|them thoi quen) (.+?)(?: luc (\\d{1,2})h)?$");
    public static final Pattern HOM_NAY_TOI_DA = 
            Pattern.compile("^(?:hom nay toi da |hom nay da |toi da |da |danh dau thoi quen )(.+?)(?: xong| roi)?$");

    private PersonalItemConversationPatterns() {
    }
}
