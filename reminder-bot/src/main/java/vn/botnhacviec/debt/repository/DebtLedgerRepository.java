package vn.botnhacviec.debt.repository;

import vn.botnhacviec.debt.dto.DebtEventView;
import vn.botnhacviec.debt.dto.DebtPaymentTotal;
import vn.botnhacviec.debt.dto.DebtView;

import java.time.*;
import java.time.LocalDate;
import java.util.*;
import java.util.List;

/** Truy vấn cơ sở dữ liệu của DebtLedgerService. */
public interface DebtLedgerRepository {

    List<DebtView> findPersonalDebtByUserId(long uid);

    List<DebtEventView> findDebtEventByUserId(String clause, Object[] userId);

    Long lockAppUserById(long uid);

    int insertPersonalDebt(long uid, String creditorEnc, long value, boolean receivable);

    Long findPersonalDebtByUserId2(long uid);

    int insertDebtEvent(long uid, long id, long value, long createdAt, LocalDate date);

    Long sumDebtEventByUserIdAndReceivableAndOccurredOn(LocalDate from, Object [] userId);

    int updatePersonalDebtClosedAmountByUserIdAndId(boolean closed, long amount, long uid, long id);

    int updateReminderStatusByUserIdAndDebtIdAndStatus(long uid, long id);

    int insertDebtEvent2(long uid, long id, String kind, long before, long after, long paid, LocalDate date, long createdAt, Long reversal,
            Object requestKey, Long wallet);

    /** Tổng đã trả của từng người, nhiều nhất trước. from = null là tính từ đầu. */
    List<DebtPaymentTotal> sumPaymentsByPerson(long uid, boolean receivable, LocalDate from, LocalDate until);
}
