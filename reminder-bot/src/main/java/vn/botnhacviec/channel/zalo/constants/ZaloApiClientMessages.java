package vn.botnhacviec.channel.zalo.constants;

/** Câu trả lời của ZaloApiClient. Chỗ %s được điền bằng formatted(). */
public final class ZaloApiClientMessages {

    // sendText
    public static final String LOI_MANG = "Lỗi mạng: %s";
    public static final String PHAN_HOI_RONG = "phản hồi rỗng";

    // token
    public static final String LOI_MANG_KHI_LAY_TOKEN = "Lỗi mạng khi lấy token: %s";
    public static final String KHONG_LAY_DUOC_TOKEN = "Không lấy được token: %s";

    private ZaloApiClientMessages() {
    }
}
