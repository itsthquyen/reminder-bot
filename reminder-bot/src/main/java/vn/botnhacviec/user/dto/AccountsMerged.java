package vn.botnhacviec.user.dto;

/** Hai tài khoản vừa được gộp: dữ liệu của from chuyển sang to. Phát trong cùng giao dịch với việc gộp. */
public record AccountsMerged(long from, long to) {
}
