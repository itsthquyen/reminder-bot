package vn.botnhacviec.channel.telegram.constants;

/** Câu trả lời của TelegramApiClient. Chỗ %s được điền bằng formatted(). */
public final class TelegramApiClientMessages {

    // downloadFile
    public static final String ANH_VUOT_10_MIB = "Ảnh vượt 10 MiB";
    public static final String TELEGRAM_KHONG_TRA_DUONG_DAN = "Telegram không trả đường dẫn file";
    public static final String FILE_RONG = "File rỗng";

    // uploadPhoto
    public static final String PHAN_HOI_RONG = "phản hồi rỗng";

    // call
    public static final String PHAN_HOI_RONG_TU = "Phản hồi rỗng từ %s";

    private TelegramApiClientMessages() {
    }
}
