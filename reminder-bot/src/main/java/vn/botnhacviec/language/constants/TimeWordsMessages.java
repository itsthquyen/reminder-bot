package vn.botnhacviec.language.constants;

/** Câu trả lời của TimeWords. Chỗ %s được điền bằng formatted(). */
public final class TimeWordsMessages {

    // shared
    public static final String KHONG = "không";
    public static final String MOT = "một";
    public static final String BON = "bốn";
    public static final String NAM = "năm";
    public static final String SAU = "sáu";
    public static final String BAY = "bảy";
    public static final String TAM = "tám";
    public static final String CHIN = "chín";

    // number
    public static final String BAY_2 = "bẩy";
    public static final String MUOI = "mười";
    public static final String TU = "tư";
    public static final String MUOI_2 = "mươi";

    // digits
    public static final String THANG_MOT_1_LAN_NUA = "\\b%s tháng(?= (?:\\d|%s\\b))(?! (?:một|1) lần| nữa)";
    public static final String THANG = "%s tháng";
    public static final String DIGITS_TEXT_1_2_THANG_LAN = "\\b(\\d{1,2}) tháng %s(?! lần)";
    public static final String THANG_2 = "%s tháng %s";
    public static final String NGAY_MUNG_MONG_LAN = "\\b(ngày|mùng|mồng) %s(?! lần)";
    public static final String HANG_MOI_CUOI_DAU_TRONG = "\\b(?<!hàng |hằng |mỗi |cuối |đầu |trong |cả )%s (giờ|tiếng|phút|ngày|tuần|rưỡi)\\b";
    public static final String GIO_KEM = "\\b(giờ|h) kém %s";
    public static final String KEM = "%s kém %s";
    public static final String DIGITS_TEXT_1_2_GIO_THANG = "\\b(\\d{1,2} giờ) %s(?! tháng)";

    // normalize
    public static final String NORMALIZE_TEXT_1_2_GIO_KEM_PHUT = 
            "\\b(\\d{1,2})(?: ?(?:giờ|gio|h|g))? ?kém ?(\\d{1,2})(?: ?(?:phút|p))?(?![\\p{L}\\d])";
    public static final String NORMALIZE_TEXT_1_2_NUA = "$1 $2 nữa";
    public static final String NUA = "nữa";

    // name
    public static final String RAM = "Rằm";
    public static final String MUNG = "Mùng ";
    public static final String NGAY = "Ngày ";
    public static final String GIENG = "Giêng";
    public static final String CHAP = "Chạp";
    public static final String THANG_3 = " tháng %s";
    public static final String AM_LICH = "%s âm lịch";

    // lunar
    public static final String CHAP_2 = "chạp";
    public static final String GIENG_2 = "giêng";

    // lunarNote
    public static final String LA_DUONG_LICH = "🌙 %s là %s dương lịch.";

    // repeats
    public static final String REPEATS_TEXT_1_HANG_TUAN = "$1 hàng tuần";
    public static final String HANG_NAM = "hằng năm";
    public static final String REPEATS_TEXT_1_THU_2_3_4 = "$1 thứ 2,3,4,5,6,7";
    public static final String REPEATS_TEXT_1_THU_2_3_4_2 = "$1 thứ 2,3,4,5,6";
    public static final String MOI_CU_TIENG_GIO_MOT = 
            "\\b(?:mỗi|cứ) (?:(\\d) )?(?:tiếng|giờ)(?: (?:một|1) lần)?( .*?)? từ (\\d{1,2}) ?(?:h|giờ) (?:sáng )?(?:đến|tới) (\\d{1,2}) ?(?:h|giờ)(?: (chiều|tối))?";
    public static final String MOI_NGAY = "mỗi ngày %s%s";

    // refusal
    public static final String MINH_DAT_DUOC_TUNG_NGAY = 
            "Mình đặt được từng ngày một. Bạn gửi hai câu: “nhắc mùng 1 âm hàng tháng 7h …” và “nhắc rằm hàng tháng 7h …”. Chưa đặt lịch.";
    public static final String LA = " là %s";
    public static final String BOT_CHUA_LAP_DUOC_KIEU = 
            "Bot chưa lặp được kiểu này theo âm lịch. Lần gần nhất: %s%s. Bạn đặt nhắc từng lần nhé. Chưa đặt lịch.";
    public static final String THANG_CHAP_TOI_CHI_CO = ", tháng Chạp tới chỉ có 29 ngày. 29 Tết là %s";
    public static final String THANG_AM_NAY_KHONG_CO = "Tháng âm này không có ngày %s%s. Bạn chọn ngày khác nhé. Chưa đặt lịch.";
    public static final String BOT_CHUA_HO_TRO_LAP = 
            "Bot chưa hỗ trợ lặp “%s”. Bạn đặt nhắc cho ngày gần nhất, hoặc dùng “hàng tháng”. Chưa đặt lịch.";
    public static final String MINH_DAT_DUOC_TUNG_NGAY_2 = 
            "Mình đặt được từng ngày một. Bạn gửi hai câu, một cho ngày %s và một cho ngày %s hàng tháng nhé. Chưa đặt lịch.";
    public static final String THOI_DIEM_NAY_DA_QUA = "Thời điểm này đã qua rồi. Bạn chọn ngày giờ khác nhé. Chưa đặt lịch.";
    public static final String CAU_NAY_CO_GIO_KHAC = 
            "Câu này có %s giờ khác nhau. Mình đặt từng lịch một cho chắc, bạn gửi mỗi giờ một câu nhé. Chưa đặt lịch.";
    public static final String BAN_MUON_MINH_NHAC_VAO = "Bạn muốn mình nhắc vào ngày nào, mấy giờ? Chưa đặt lịch.";

    private TimeWordsMessages() {
    }
}
