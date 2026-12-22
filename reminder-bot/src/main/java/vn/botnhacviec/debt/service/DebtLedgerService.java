package vn.botnhacviec.debt.service;

import vn.botnhacviec.debt.dto.DebtEventView;
import vn.botnhacviec.debt.dto.DebtPaymentTotal;
import vn.botnhacviec.debt.dto.DebtView;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface DebtLedgerService {




    List<DebtView> all(long uid);

    List<DebtView> side(long uid,boolean receivable);

    List<DebtEventView> history(long uid,long id);

    DebtView create(long uid,String name,long value,LocalDate date,boolean receivable);

    long open(long uid,String name,long value,LocalDate date,boolean receivable);

    long repayments(long uid, LocalDate from, LocalDate until);

    // paid includes signed corrections and reversals on the original payment date.
    List<DebtPaymentTotal> payments(long uid, boolean receivable, LocalDate from, LocalDate until);

    long principal(long uid,LocalDate from,LocalDate until,boolean receivable);

    DebtEventView reverse(long uid,long eventId,long revision,UUID key);

    DebtEventView change(long uid,long id,long revision,String kind,long value,LocalDate date,UUID request);

    DebtEventView change(long uid,long id,long revision,String kind,long value,LocalDate date,UUID request,Long wallet);
}
