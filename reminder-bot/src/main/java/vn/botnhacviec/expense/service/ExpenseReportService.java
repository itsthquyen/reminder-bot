package vn.botnhacviec.expense.service;

import vn.botnhacviec.expense.constants.ReportScope;
import vn.botnhacviec.expense.dto.FinanceContext;
import vn.botnhacviec.expense.dto.SpendingTrip;
import vn.botnhacviec.user.domain.AppUser;

import java.time.LocalDate;
import java.util.Optional;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public interface ExpenseReportService {

    void forgetWeb(long uid);

    /** Khoản chi lớn nhất của kỳ, để câu "xóa khoản đó" ngay sau trỏ đúng khoản. */
    Optional<Long> largestId(long uid,String period,LocalDate today);

    String largest(long uid,String period,LocalDate today);

    String average(long uid,LocalDate today);

    Optional<String> webAsk(AppUser user,String session,String text);

    Optional<String> ask(AppUser user,String text);

    String name(SpendingTrip trip);

    String summary(long uid, SpendingTrip trip, String f, LocalDate today, ReportScope scope,FinanceContext state);
}
