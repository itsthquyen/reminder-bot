package vn.botnhacviec.expense.service;

import vn.botnhacviec.expense.dto.MoneyPlan;
import java.time.LocalDate;

/** Ghi bản xem trước đã được đồng ý xuống sổ. */
public interface MoneyPlanCommitService {

    String commit(long uid,MoneyPlan p,LocalDate today);
}
