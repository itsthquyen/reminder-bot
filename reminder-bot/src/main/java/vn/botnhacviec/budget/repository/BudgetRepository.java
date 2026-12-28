package vn.botnhacviec.budget.repository;

import vn.botnhacviec.budget.dto.BudgetLimit;
import vn.botnhacviec.budget.dto.CategoryRule;
import vn.botnhacviec.ledger.dto.EntryPart;

import java.time.*;
import java.time.LocalDate;
import java.util.*;

/** Truy vấn cơ sở dữ liệu của BudgetService. */
public interface BudgetRepository {

    List<CategoryRule> findFinanceRuleByUserId(long uid);

    int deleteFinanceBudgetByUserIdAndMonthStartAndCategory(long uid, LocalDate month, String category);

    int insertFinanceBudget(long uid, LocalDate month, String category, long value);

    void findSpendingEntryByUserIdAndIsIncomeAndSpentOn(HashMap<String,Long> sums, Map<Long,List<EntryPart>> parts, long uid,
            LocalDate first, LocalDate spentOn);

    List<BudgetLimit> findFinanceBudgetByUserIdAndMonthStart(long uid, LocalDate first);

    int insertFinanceRule(long uid, String phraseEnc, String category);

    int updateFinanceRuleCategoryByIdAndUserId(String category, long id, long uid);

    int deleteFinanceRuleByIdAndUserIdAndRevision(long id, long uid, long revision);
}
