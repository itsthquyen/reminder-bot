package vn.botnhacviec.bankfeed.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Phần cần dùng trong tin SePay gửi tới. Số tài khoản và số dư cố ý không đọc. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record SepayTransaction(Long id, String transactionDate, String content, String transferType, Long transferAmount) {
}
