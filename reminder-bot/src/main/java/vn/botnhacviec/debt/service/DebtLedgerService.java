package vn.botnhacviec.debt.service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface DebtLedgerService {

    record Debt(long id, String name, long amount, long revision, boolean receivable) {}

    record Event(long id, long debtId, String kind, long beforeVnd, long afterVnd,
                        long paid, LocalDate day, long createdAt, Long reversalOf, Long walletId,Long billId) {}

    record PaymentTotal(String name,long amount) {}

    List<Debt> all(long uid);

    List<Debt> side(long uid,boolean receivable);

    List<Event> history(long uid,long id);

    Debt create(long uid,String name,long value,LocalDate date,boolean receivable);

    long open(long uid,String name,long value,LocalDate date,boolean receivable);

    long repayments(long uid, LocalDate from, LocalDate until);

    // paid includes signed corrections and reversals on the original payment date.
    List<PaymentTotal> payments(long uid, boolean receivable, LocalDate from, LocalDate until);

    long principal(long uid,LocalDate from,LocalDate until,boolean receivable);

    Event reverse(long uid,long eventId,long revision,UUID key);

    Event change(long uid,long id,long revision,String kind,long value,LocalDate date,UUID request);

    Event change(long uid,long id,long revision,String kind,long value,LocalDate date,UUID request,Long wallet);
}
