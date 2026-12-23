package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Các câu ngắn cần đổi cách nói một chút là bộ xử lý có sẵn hiểu được. */
public final class PlainQuestionPatterns {

    /** “hạn nộp báo cáo là thứ 6”. */
    public static final Pattern DEADLINE = Pattern.compile("^(?:han(?: chot| cuoi)?|deadline) (?:(nop|dong|gui|tra|lam|dang ky) )?(.+?) la (.+)$");
    /** “mã giảm giá SALE50 hết hạn thứ 2 tuần sau”. */
    public static final Pattern EXPIRES = Pattern.compile("^((?:ma|voucher|khuyen mai|uu dai|phieu|ve|the|goi)\\b.*?) (?:het han|dao han|den han)(?: vao| ngay)? (.+)$");
    /** “chia lương 12tr: 50% thiết yếu, 30% cá nhân”: đang tính cách chia, không phải báo lương về. */
    public static final Pattern SPLIT_SALARY = Pattern.compile("^(?:(?:giup |gium |ho )?(?:minh |toi )?)?(?:chia|phan bo|phan chia|tach) (?:tien )?(?:luong|thu nhap)\\b.*(?:\\d ?%|phan tram|\\bhu\\b|tiet kiem).*");
    /** “Lan mừng cưới mình bao nhiêu”: hỏi tiền người khác mừng mình. */
    public static final Pattern GIFT_ASK = Pattern.compile("^(?:hoi (?:cuoi|dam cuoi|tet)[, ]+(?:minh[, ]+)?)?(?:.+ )?(?:mung(?: cuoi| tuoi)?|li xi) (?:cho )?(?:vo chong |con |dam cuoi )?(?:minh|toi|tui|em) (?:het )?(?:bao nhieu|may tien)(?: tien)?$");
    public static final Pattern RENAME_LAST = Pattern.compile("^(?:doi|sua) (?:ten|noi dung|tieu de) (?:khoan|cai) (?:chi |thu )?(?:vua roi|vua ghi|nay|do) (?:thanh|la) (.+)$");
    public static final Pattern OWES_HOW_MUCH = Pattern.compile("^(\\p{L}+(?: \\p{L}+){0,3}) con no(?: minh| toi| tui)? bao nhieu(?: tien)?$");
    public static final Pattern NOT_A_PERSON = Pattern.compile("(?:toi|minh|tui|the|vay|gio|thang nay|tong|ai|con|no|ho|moi nguoi|tat ca|ca lop|nguoi ta|(?:anh|chi|ong|ba|co|ban|em) (?:ay|ta)|bon no)\\b.*");
    public static final Pattern WALLET_LEFT = Pattern.compile("^(?:cac |trong )?vi(?: cua minh| cua toi| minh)?(?: dang)? con (?:lai )?bao nhieu(?: tien)?$");
    private static final String ALARM = "(?:bao thuc|chuong bao|chuong hen gio)";
    public static final Pattern ALARM_WORD = Pattern.compile(".*\\b(?:" + ALARM + "|danh thuc)\\b.*");
    public static final Pattern ALARM_CANCEL = Pattern.compile("^(?:hay |vui long |lam on |ban )*(?:tat|bo|huy|xoa|ngung|dung|loai bo|go)\\b.*|^(?:toi |minh )?(?:khong|dung)(?: can| muon)? (?:danh thuc|bao thuc)\\b.*|.*\\b(?:tat|huy|xoa) (?:cac |het |tat ca |nhung )*" + ALARM + "\\b.*");
    public static final Pattern ALARM_QUERY = Pattern.compile(".*\\b(?:may gio|khi nao|nhung .* nao|bao nhieu|cho (?:toi|minh) (?:biet|xem)|co .* nao|liet ke|xem|kiem tra|danh sach|hien)\\b.*|.*\\b(?:khong|chua|gi|nao)$");
    public static final Pattern ALARM_WHEN = Pattern.compile("\\b(?:(?:sang|trua|chieu|toi) )?(?:(?:ngay )?mai|hom nay|cuoi tuan|chu nhat|thu (?:hai|ba|tu|nam|sau|bay|[2-7]))\\b|\\b(?:sang|trua|chieu|toi) nay\\b");
    /** “hủy lịch chủ nhật”, “xóa hết việc ngày mai”. */
    /** “In sao kê mất 25k”: việc làm có tốn tiền, không phải đánh mất tiền. */
    public static final Pattern COST_ME = Pattern.compile("^((?:in|photo|scan|cong chung|dich|cap lai|doi) .{2,60}?) mat (\\d\\S*(?: ?(?:k|nghin|ngan|tr|trieu|cu|dong|d))?)$");
    public static final Pattern CANCEL_DAY = Pattern.compile("^(?:huy|xoa|bo)(?: het| tat ca| cac)* (?:lich|viec|hen|lich hen|lich nhac)(?: cua| vao| trong)? ((?:(?:sang|trua|chieu|toi) )?(?:(?:ngay )?mai|hom nay|cuoi tuan(?: nay)?|chu nhat|thu (?:hai|ba|tu|nam|sau|bay|[2-7])|(?:ngay )?\\d{1,2}/\\d{1,2}))$");
    public static final Pattern ALARM_SET = Pattern.compile("^(?:hay |vui long |lam on |ban |toi muon )*(?:dat|cai|them|tao|bat|sua|doi|hen|chinh|thiet lap)\\b.*");
    /** “tạo một sự kiện”, “sắp xếp cuộc họp với Hoàng”: muốn đặt lịch mà chưa nói lúc nào. */
    public static final Pattern NEW_EVENT = Pattern.compile("^(?:\\p{L}+ )?(?:hay |vui long |lam on )?(?:tao|them|dat|sap xep|len lich|lap|xep)(?: cho)?(?: (?:toi|minh))?(?: (?:mot|1))? ((?:su kien|cuoc hop|cuoc hen|buoi hop|buoi hen|lich hop|lich hen)\\b.*)$");
    /** “tôi có những gì cần xử lý”, “hôm nay có cuộc họp nào không”. */
    public static final Pattern ANY_EVENTS = Pattern.compile("^(?:(?:hom nay|ngay mai|mai|tuan nay) )?(?:toi|minh) (?:dang )?(?:co|can) (?:nhung |phai )?(?:gi|viec gi|su kien (?:gi|nao)|cuoc (?:hop|hen) (?:gi|nao))\\b.*|^(?:co )?(?:su kien|cuoc hop|cuoc hen|lich hen) (?:nao|gi)\\b.*\\b(?:toi|minh|hom nay|ngay mai|tuan nay|sap toi)\\b.*");
    // ---- giờ, ngày
    private static final String PLEASE = "^(?:(?:hey|olly|google|bot|vui long|lam on|co the|toi muon|toi co the|hay|noi)[, ]+)*(?:cho (?:toi |minh )?(?:biet|xem) )?(?:biet )?";
    public static final Pattern NOT_A_CLOCK_QUESTION = Pattern.compile(".*\\b(?:nhac|bao thuc|hop|hen|lich|sinh nhat|hoc|lam|ve|mo cua|dong cua|xe|tau|phim|an|ngu|day|uong|di)\\b.*");
    /** Phải có “bây giờ”, “hiện tại”; “mấy giờ nhỉ” trơ trọi thường là hỏi giờ của lịch vừa nói. */
    public static final Pattern ASK_TIME = Pattern.compile(PLEASE + "(?:o \\S.* )?(?:.{0,20} )?(?:bay gio|hien tai|hien|luc nay|gio)(?: (?:o|ben|tai) .+?)? (?:la |dang la )?may gio\\b.*$|.*\\bmay gio\\b.*\\b(?:bay gio|hien tai|luc nay)\\b.*|" + PLEASE + "(?:gio|thoi gian)(?: chinh xac)? (?:hien tai|ngay bay gio)\\b.*$|" + PLEASE + "(?:gio|thoi gian)(?: hien tai| chinh xac)? (?:o|ben|tai|theo|new york|ha noi|sai gon)\\b.*$|" + PLEASE + "may gio (?:o|ben|tai) .+$|^vui long kiem tra thoi gian$");
    public static final Pattern SOMEWHERE_ELSE = Pattern.compile(".*\\b(?:o|ben|tai) (?!day\\b)\\S.*");
    public static final Pattern PLACE_PREFIX = Pattern.compile("(?iuU)^(?:ở|o|bên|ben|nước|nuoc) ");
    public static final Pattern TODAY_DATE = Pattern.compile(PLEASE + "(?:ngay hom nay|ngay hien tai|hom nay(?: la)? ngay (?:may|bao nhieu|gi|nao)|ngay)(?: la (?:ngay )?(?:may|bao nhieu|gi))?$|^hom nay(?: la)? ngay .+ phai khong$|^ngay hom nay la ngay .+ phai khong$");
    // ---- thời tiết hỏi vòng
    public static final Pattern WEATHER_TALK = Pattern.compile(".*\\b(?:nhiet do|do am|muc do am|du bao thoi tiet|chi so uv|troi (?:se |co |dang )?(?:am|nong|lanh|ret|nang|mua|bao|gio|long gio|nhieu may|tot hon|quang)|(?:mac|mang|can|dem) (?:theo )?(?:cai |mot cai |mot chiec )?(?:ao khoac|ao len|ao choang|ao mua|kinh mat|giay di mua|kem chong nang|non|mu)|boi kem chong nang|co gio khong|nong nhu the nao|am the nao|bao nhieu do)\\b.*");
    public static final Pattern WEATHER_QUESTION = Pattern.compile(".*\\b(?:khong|chua|bao nhieu|the nao|nhu the nao|may|sao|phai khong|hay khong|cho (?:toi|minh) biet|nong nhat|lanh nhat)\\b.*");
    public static final Pattern WEATHER_WHEN = Pattern.compile("\\b(?:hom nay|ngay mai|mai|ngay kia|cuoi tuan|tuan nay|(?:sang|trua|chieu|toi|dem) (?:nay|mai)|(?:toi |chieu |sang )?(?:thu (?:hai|ba|tu|nam|sau|bay|[2-7])|chu nhat))\\b");
    public static final Pattern NAMES_A_PLACE = Pattern.compile(".*\\bo \\S+.*");
    /** Câu trả lời ngắn kèm từ đệm: “ê đồng ý”, “đồng ý nhé”. */
    public static final Pattern SHORT_ANSWER = Pattern.compile("^(?:dong y|xac nhan|ok|co|dung|dung roi|khong|huy|thoi|luu|luu di)$");
    public static final int MAX_EXPANDED_LENGTH = 60;

    private PlainQuestionPatterns() {
    }
}
