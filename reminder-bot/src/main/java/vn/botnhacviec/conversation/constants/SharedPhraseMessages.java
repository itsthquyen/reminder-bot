package vn.botnhacviec.conversation.constants;

/** Câu trả lời của SharedPhraseService. Chỗ %s được điền bằng formatted(). */
public final class SharedPhraseMessages {

    // send
    public static final String CAU_NAY_CO_MAT_KHAU = "Câu này có mật khẩu nên mình không gửi đi.";
    public static final String CAU_NAY_QUA_DAI_HOAC = "Câu này quá dài hoặc quá ngắn nên chưa gửi được.";
    public static final String BAN_DA_GUI_DU_CAU = "Bạn đã gửi đủ %s câu. Nhắn “xóa câu đã gửi” để gửi thêm.";
    public static final String DA_GUI_CAM_ON_BAN = 
            "📨 Đã gửi: “%s”\nCảm ơn bạn, người quản lý bot sẽ dùng câu này để dạy bot. Số dài và tên riêng đã được che. Muốn rút lại, nhắn “xóa câu đã gửi”.";

    // withdraw
    public static final String BAN_CHUA_GUI_CAU_NAO = "Bạn chưa gửi câu nào.";
    public static final String DA_XOA_CAU_BAN_TUNG = "Đã xóa %s câu bạn từng gửi.";

    private SharedPhraseMessages() {
    }
}
