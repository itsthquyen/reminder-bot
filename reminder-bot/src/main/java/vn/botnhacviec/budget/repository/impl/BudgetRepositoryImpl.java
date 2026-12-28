package vn.botnhacviec.budget.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.budget.constants.BudgetPatterns;
import vn.botnhacviec.budget.dto.BudgetLimit;
import vn.botnhacviec.budget.dto.CategoryRule;
import vn.botnhacviec.budget.repository.BudgetRepository;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.ledger.constants.ExpenseCategory;
import vn.botnhacviec.ledger.dto.EntryPart;
import vn.botnhacviec.ledger.utils.MoneyIntent;

import java.time.*;
import java.time.LocalDate;
import java.util.*;

@Repository
public class BudgetRepositoryImpl implements BudgetRepository {

    private static final String FIND_FINANCE_RULE_BY_USER_ID =
            "select id,phrase_enc,category,revision from finance_rule where user_id=? order by id desc";
    private static final String DELETE_FINANCE_BUDGET_BY_USER_ID_AND_MONTH_START_AND_CATEGORY =
            "delete from finance_budget where user_id=? and month_start=? and category=?";
    private static final String INSERT_FINANCE_BUDGET =
            "insert into finance_budget(user_id,month_start,category,amount) values(?,?,?,?)";
    private static final String FIND_SPENDING_ENTRY_BY_USER_ID_AND_IS_INCOME_AND_SPENT_ON =
            "select id,label_enc,amount,category_override,refund_of from spending_entry where user_id=? and is_income=false and "
            + "spent_on>=? and spent_on<? and id not in (select entry_id from budget_excluded_entry) and (refund_of is null or refund_of "
            + "not in (select entry_id from budget_excluded_entry))";
    private static final String FIND_FINANCE_BUDGET_BY_USER_ID_AND_MONTH_START =
            "select id,category,amount,revision from finance_budget where user_id=? and month_start=? order by id desc";
    private static final String INSERT_FINANCE_RULE =
            "insert into finance_rule(user_id,phrase_enc,category) values(?,?,?)";
    private static final String UPDATE_FINANCE_RULE_CATEGORY_BY_ID_AND_USER_ID =
            "update finance_rule set category=?,revision=revision+1 where id=? and user_id=?";
    private static final String DELETE_FINANCE_RULE_BY_ID_AND_USER_ID_AND_REVISION =
            "delete from finance_rule where id=? and user_id=? and revision=?";

    private final JdbcTemplate db;
    private final CryptoService crypto;

    public BudgetRepositoryImpl(JdbcTemplate db, CryptoService crypto) {
        this.db = db;
        this.crypto = crypto;
    }

    @Override
    public List<CategoryRule> findFinanceRuleByUserId(long uid) {
        return db.query(FIND_FINANCE_RULE_BY_USER_ID,
                (rs,i)->new CategoryRule(rs.getLong(1),crypto.decryptText(rs.getString(2)),rs.getString(3),rs.getLong(4)), uid);
    }

    @Override
    public int deleteFinanceBudgetByUserIdAndMonthStartAndCategory(long uid, LocalDate month, String category) {
        return db.update(DELETE_FINANCE_BUDGET_BY_USER_ID_AND_MONTH_START_AND_CATEGORY, uid, month, category);
    }

    @Override
    public int insertFinanceBudget(long uid, LocalDate month, String category, long value) {
        return db.update(INSERT_FINANCE_BUDGET, uid, month, category, value);
    }

    @Override
    public void findSpendingEntryByUserIdAndIsIncomeAndSpentOn(HashMap<String,Long> sums, Map<Long,List<EntryPart>> parts, long uid,
            LocalDate first, LocalDate spentOn) {
        db.query(FIND_SPENDING_ENTRY_BY_USER_ID_AND_IS_INCOME_AND_SPENT_ON, rs->{
                    long amount=rs.getLong(3)*(rs.getObject(5)==null?1:-1);
                    sums.merge(BudgetPatterns.ALL,amount,Math::addExact);
                    var items=parts.get(rs.getLong(1));
                    if(items==null) {
                        String label=crypto.decryptText(rs.getString(2));
                        String category=rs.getString(4);
                        if(category==null) category=MoneyIntent.category(label,false);
                        sums.merge(category,amount,Math::addExact);
                        String detail=ExpenseCategory.classify(label,rs.getString(4)).detail();
                        if(!detail.isEmpty()) sums.merge(detail,amount,Math::addExact);
                    } else for(var part:items) sums.merge(part.category(),part.amount(),Math::addExact);
                }, uid, first, spentOn);
    }

    @Override
    public List<BudgetLimit> findFinanceBudgetByUserIdAndMonthStart(long uid, LocalDate first) {
        return db.query(FIND_FINANCE_BUDGET_BY_USER_ID_AND_MONTH_START,
                (rs,i)->new BudgetLimit(rs.getLong(1),rs.getString(2),rs.getLong(3),0,rs.getLong(4)), uid, first);
    }

    @Override
    public int insertFinanceRule(long uid, String phraseEnc, String category) {
        return db.update(INSERT_FINANCE_RULE, uid, phraseEnc, category);
    }

    @Override
    public int updateFinanceRuleCategoryByIdAndUserId(String category, long id, long uid) {
        return db.update(UPDATE_FINANCE_RULE_CATEGORY_BY_ID_AND_USER_ID, category, id, uid);
    }

    @Override
    public int deleteFinanceRuleByIdAndUserIdAndRevision(long id, long uid, long revision) {
        return db.update(DELETE_FINANCE_RULE_BY_ID_AND_USER_ID_AND_REVISION, id, uid, revision);
    }
}
