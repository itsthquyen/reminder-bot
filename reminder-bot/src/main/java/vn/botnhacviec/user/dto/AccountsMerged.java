package vn.botnhacviec.user.dto;

/**
 * Hai tài khoản vừa được gộp: dữ liệu của from chuyển sang to. Phát trong cùng giao dịch với việc gộp,
 * nên gói nào chuyển dữ liệu lỗi thì cả lần gộp được hủy. Mỗi gói tự nghe và chuyển phần của mình.
 *
 * @param fromWorkspace không gian cá nhân của tài khoản cũ
 * @param toWorkspace   không gian cá nhân của tài khoản giữ lại
 */
public record AccountsMerged(long from, long to, long fromWorkspace, long toWorkspace) {
}
