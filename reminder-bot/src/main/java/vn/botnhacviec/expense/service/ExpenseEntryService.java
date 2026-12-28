package vn.botnhacviec.expense.service;

import vn.botnhacviec.expense.dto.EntryView;
import vn.botnhacviec.expense.dto.SpendingTrip;
import vn.botnhacviec.expense.dto.TitleEdit;
import vn.botnhacviec.ledger.dto.FinanceContext;

import java.time.LocalDate;
import java.util.List;

import static vn.botnhacviec.language.utils.SpendingText.*;

public interface ExpenseEntryService {

    String renameEntry(long uid,TitleEdit edit,FinanceContext state);

    List<EntryView> latest(long uid,int limit);

    String moveEntry(long uid,long id,LocalDate day);

    String flipEntry(long uid,long id,boolean income);

    String tagEntry(long uid,long id,String category);

    List<SpendingTrip> trips(long user);

    void moveUser(long from, long to);

    String correct(long uid, String f, LocalDate today);
}
