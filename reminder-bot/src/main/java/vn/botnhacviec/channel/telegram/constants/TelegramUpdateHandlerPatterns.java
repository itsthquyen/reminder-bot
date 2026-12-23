package vn.botnhacviec.channel.telegram.constants;

import java.util.regex.Pattern;

/** Mẫu câu TelegramUpdateHandler dùng để nhận ý. Biên dịch sẵn một lần. */
public final class TelegramUpdateHandlerPatterns {

    // toIncoming
    public static final Pattern PDF_DOCX_XLSX_TXT = Pattern.compile("(?iu).+\\.(?:pdf|docx|xlsx|xls|txt|csv)");

    private TelegramUpdateHandlerPatterns() {
    }
}
