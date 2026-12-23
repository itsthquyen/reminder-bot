package vn.botnhacviec.bankfeed.dto;

import java.time.LocalDate;

/**
 * Một giao dịch đọc được từ tin báo biến động số dư.
 *
 * @param outgoing tiền ra
 * @param content  nội dung chuyển khoản, đã bỏ mã giao dịch; rỗng khi tin không ghi
 */
public record BankAlert(long amount, boolean outgoing, String content, LocalDate day) {

    private static final String BAR = "\\|";

    /** Ghi thành một chuỗi để nhớ trong lúc chờ người dùng đồng ý. */
    public String pack() {
        return amount + "|" + outgoing + "|" + day + "|" + content;
    }

    public static BankAlert unpack(String packed) {
        String[] parts = packed.split(BAR, 4);
        return new BankAlert(Long.parseLong(parts[0]), Boolean.parseBoolean(parts[1]), parts[3], LocalDate.parse(parts[2]));
    }
}
