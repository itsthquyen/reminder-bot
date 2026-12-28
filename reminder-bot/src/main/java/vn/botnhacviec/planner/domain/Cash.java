package vn.botnhacviec.planner.domain;

/** Ví mặc định và số dư theo sổ. {@code id} là null khi chưa tạo ví nào. */
public record Cash(Long id, long balance) {
}
