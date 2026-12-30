package vn.botnhacviec.personalitem.service;

import java.time.LocalDate;

/** Việc bot tự làm với hóa đơn hằng tháng: ghi là đã trả, gắn với khoản đã có, đổi giá. */
public interface BillPaymentService {

    /** Ghi là đã trả trong tháng, đúng ngày và số tiền đó. Trả về mã khoản vừa ghi trong sổ. */
    long settle(long uid, long id, LocalDate day, long amount);

    /** Đã trả trong tháng bằng một khoản có sẵn trong sổ. named: lấy tên và nhóm của hóa đơn cho khoản đó. */
    void settleWith(long uid, long id, LocalDate day, long amount, long entryId, boolean named);

    /** Đổi số tiền cho các kỳ sau, kể cả khi kỳ này đã trả. */
    void reprice(long uid, long id, long amount);
}
