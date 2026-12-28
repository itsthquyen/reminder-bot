package vn.botnhacviec.ledger.repository;

import java.time.LocalDate;
import java.util.List;

/** Nơi các gói ngoài expense ghi vào sổ thu chi. Gói khác không tự viết SQL ghi vào bảng spending_entry. */
public interface LedgerEntryRepository {

    /** Khoản cùng số tiền, cùng chiều trong khoảng ngày này. */
    boolean similarExists(long userId, long amount, boolean income, LocalDate from, LocalDate to);

    long insert(long userId, LocalDate day, long amount, String labelEnc, boolean income, String category, Long walletId);

    /** Hoàn tiền cho một khoản đã ghi. */
    long insertRefund(long userId, LocalDate day, long amount, long entryId);

    int delete(long userId, List<Long> entryIds);

    int changeCategory(long userId, List<Long> entryIds, String category);

    /** Xóa đúng một khoản, giữ các khoản hoàn tiền của nó. Trả về số dòng đã xóa. */
    int deleteOne(long userId, long entryId);

    /** Khoản chi sinh từ hóa đơn định kỳ của kỳ này. */
    void insertRecurring(long userId, LocalDate day, long amount, String labelEnc, String category, Long walletId, long itemId, LocalDate period);

    int deleteRecurring(long userId, long itemId, LocalDate period);

    /** Phí của một lần chuyển tiền giữa hai ví. */
    void insertTransferFee(long userId, long walletId, long transferId, long fee, LocalDate day, String labelEnc);
}
