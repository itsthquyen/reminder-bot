package vn.botnhacviec.bankstatement.repository;

import java.time.LocalDate;
import java.util.List;

/** Ghi các dòng sao kê vào sổ thu chi. */
public interface StatementEntryRepository {

    /** Khoản cùng số tiền, cùng chiều trong khoảng ngày này. */
    boolean similarExists(long userId, long amount, boolean income, LocalDate from, LocalDate to);

    long insert(long userId, LocalDate day, long amount, String labelEnc, boolean income, String category, Long walletId);

    /** Hoàn tiền cho một khoản đã ghi. */
    long insertRefund(long userId, LocalDate day, long amount, long entryId);

    int delete(long userId, List<Long> entryIds);

    int changeCategory(long userId, List<Long> entryIds, String category);
}
