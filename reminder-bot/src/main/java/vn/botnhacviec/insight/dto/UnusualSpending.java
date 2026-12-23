package vn.botnhacviec.insight.dto;

/** Một nhóm chi cao hơn hẳn trung bình cùng kỳ các tháng trước. */
public record UnusualSpending(String category, long amount, long usual) {
}
