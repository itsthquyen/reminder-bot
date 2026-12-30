package vn.botnhacviec.bankfeed.dto;

import java.time.LocalDate;

/**
 * Một giao dịch vừa được báo tới, từ SePay hoặc từ điện thoại.
 *
 * @param id mã của bên gửi, để báo hai lần không ghi hai lần
 */
public record BankTransaction(String id, long amount, boolean outgoing, String content, LocalDate day, EventTrace trace) {
}
