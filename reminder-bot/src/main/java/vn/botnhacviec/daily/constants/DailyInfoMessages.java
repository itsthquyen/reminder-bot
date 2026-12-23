package vn.botnhacviec.daily.constants;

/** Câu trả lời của DailyInfoService. Chỗ %s được điền bằng formatted(). */
public final class DailyInfoMessages {

    // shared
    public static final String THE_THAO = "thể thao";
    public static final String THE_GIOI = "thế giới";
    public static final String PHAP_LUAT = "pháp luật";
    public static final String GIAI_TRI = "giải trí";
    public static final String CONG_NGHE = "công nghệ";
    public static final String SUC_KHOE = "sức khỏe";
    public static final String GIAO_DUC = "giáo dục";
    public static final String THOI_SU = "thời sự";
    public static final String HA_NOI = "Hà Nội";

    // reply
    public static final String PHAN_THOI_TIET_VA_TIN = "Phần thời tiết và tin tức đang tắt.";
    public static final String TIN = "Tin %s";
    public static final String CHUA_LAY_DUOC_TIN_LUC = "Chưa lấy được tin lúc này. Bạn thử lại sau nhé.";
    public static final String MINH_CHUA_LOC_DUOC_TIN = "\nMình chưa lọc được tin theo chủ đề này, đây là tin mới chung.";
    public static final String MINH_KHONG_TIM_THAY_NOI = "Mình không tìm thấy nơi “%s”. Thử tên tỉnh hoặc thành phố, ví dụ “thời tiết Đà Lạt”.";
    public static final String MINH_CHI_XEM_DUOC_DU = "Mình chỉ xem được dự báo trong 7 ngày tới, từ hôm nay đến %s.";

    // orSorry
    public static final String CHUA_LAY_DUOC_THOI_TIET = "Chưa lấy được thời tiết lúc này. Bạn thử lại sau nhé.";

    // today
    public static final String DOI_NOI_XEM_THOITIET_DA = "%s\nĐổi nơi xem: /thoitiet Đà Nẵng";

    // find
    public static final String HO_CHI_MINH = "Ho Chi Minh";

    // choose
    public static final String TEN_NOI_DAI_QUA_VI = "Tên nơi dài quá. Ví dụ: /thoitiet Đà Nẵng";
    public static final String MINH_KHONG_TIM_THAY_NOI_2 = "Mình không tìm thấy nơi này. Thử tên tỉnh hoặc thành phố, ví dụ: /thoitiet Đà Nẵng";
    public static final String DA_CHON_DE_XEM_THOI = "Đã chọn %s để xem thời tiết.%s";

    // now
    public static final String THOI_TIET = "🌤 Thời tiết ";
    public static final String BAY_GIO = "\nBây giờ ";
    public static final String CA_NGAY = " · cả ngày ";
    public static final String DEN = " đến ";
    public static final String KHA_NANG_MUA = "\nKhả năng mưa ";
    public static final String NHO_MANG_AO_MUA = " · nhớ mang áo mưa";

    // days
    public static final String KHA_NANG_MUA_2 = ", khả năng mưa ";

    // sky
    public static final String TROI_QUANG = "trời quang";
    public static final String IT_MAY = "ít mây";
    public static final String NHIEU_MAY = "nhiều mây";
    public static final String SUONG_MU = "sương mù";
    public static final String MUA_PHUN = "mưa phùn";
    public static final String CO_MUA = "có mưa";
    public static final String CO_TUYET = "có tuyết";
    public static final String MUA_RAO = "mưa rào";
    public static final String CO_DONG = "có dông";
    public static final String THOI_TIET_THAY_DOI = "thời tiết thay đổi";

    // newsSection
    public static final String TIN_MOI = "Tin mới";
    public static final String TIN_NONG = "Tin nóng hôm nay";
    public static final String NEWS_SECTION_TEXT = "📰 ";
    public static final String DAN_TRI = " (Dân trí)";

    private DailyInfoMessages() {
    }
}
