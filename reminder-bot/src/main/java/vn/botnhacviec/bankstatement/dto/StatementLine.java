package vn.botnhacviec.bankstatement.dto;

import java.time.LocalDate;

/** Một giao dịch đọc được từ tệp, chưa xét trùng hay phân nhóm. */
public record StatementLine(LocalDate day, long amount, boolean outgoing, String description) {
}
