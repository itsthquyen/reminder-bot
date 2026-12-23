package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu ConversationMemoryService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class ConversationMemoryPatterns {

    public static final Pattern ENTRY = Pattern.compile("(?s)^(?:💸 |💰 )?Đã (?:ghi|sửa|cập nhật)[^#]*khoản[^#]*#(\\d{1,18}).*");
    public static final Pattern LIMIT = Pattern.compile("(?s)^(?:Đã lưu hạn mức tháng \\d+/\\d+ · |Ngân sách \\d+/\\d+ · [^\n]*\n)(.+?) (?:· Đã chi|[\\d.]+ đ).*");

    // touchedMoney
    public static final Pattern TONG_CHI_BAO_NHIEU = Pattern.compile(".*\\b(?:tong chi|chi bao nhieu|tieu bao nhieu|chi tiet thu chi|thu chi)\\b.*");
    public static final Pattern NO_TRA = Pattern.compile("(?s).*(?:nợ|trả nợ).*");

    // touchedBatch
    public static final Pattern DA_GHI_KHOAN = Pattern.compile("(?s)^Đã ghi (\\d{1,2}) khoản.*");

    // touchedDaily
    public static final Pattern THOI_TIET = Pattern.compile("(?s)^🌤 Thời tiết ([^:\n]+)[:\n].*$");
    public static final Pattern HOM_NAY_NGAY_MAI = 
            Pattern.compile("\\b(hom nay|(?:ngay )?mai|ngay kia|mot|cuoi tuan|tuan nay|(?:thu [2-7]|thu (?:hai|ba|tu|nam|sau|bay))|chu nhat)\\b");

    private ConversationMemoryPatterns() {
    }
}
