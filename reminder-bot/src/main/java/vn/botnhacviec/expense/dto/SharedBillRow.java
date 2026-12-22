package vn.botnhacviec.expense.dto;

/** Hóa đơn chia với người khác: tổng tiền và phần của mình. */
public record SharedBillRow(long id, long total, long ownShare, Long wallet, String label) {
}
