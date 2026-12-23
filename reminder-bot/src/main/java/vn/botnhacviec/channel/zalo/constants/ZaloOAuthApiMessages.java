package vn.botnhacviec.channel.zalo.constants;

/** Câu trả lời của ZaloOAuthController. Chỗ %s được điền bằng formatted(). */
public final class ZaloOAuthApiMessages {

    // start
    public static final String SAI_KHOA_QUAN_TRI_APP = "Sai khóa quản trị (APP_ADMIN_KEY phải dài tối thiểu 16 ký tự).";

    // callback
    public static final String YEU_CAU_KHONG_HOP_LE = "Yêu cầu không hợp lệ hoặc đã hết hạn. Mở lại /zalo/oauth/start.";
    public static final String DA_KET_NOI_ZALO_OA = "✅ Đã kết nối Zalo OA. Bạn có thể đóng trang này.";
    public static final String KHONG_LAY_DUOC_TOKEN_TU = "❌ Không lấy được token từ Zalo: %s";

    private ZaloOAuthApiMessages() {
    }
}
