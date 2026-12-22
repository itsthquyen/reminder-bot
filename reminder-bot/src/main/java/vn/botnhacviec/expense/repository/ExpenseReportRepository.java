package vn.botnhacviec.expense.repository;

import vn.botnhacviec.expense.dto.EntryView;

import java.time.*;
import java.util.*;
import java.util.List;

/** Truy vấn cơ sở dữ liệu của ExpenseReportService. */
public interface ExpenseReportRepository {

    List<Long> findSpendingEntryByUserIdAndIsIncomeAndRefundOf(long uid, java.sql.Date spentOn, java.sql.Date value);

    List<EntryView> findSpendingEntryByUserIdAndIsIncomeAndRefundOf2(long uid, java.sql.Date spentOn, java.sql.Date value);

    Long sumSpendingEntryByUserIdAndIsIncomeAndSpentOn(long uid, java.sql.Date spentOn, java.sql.Date value);
}
