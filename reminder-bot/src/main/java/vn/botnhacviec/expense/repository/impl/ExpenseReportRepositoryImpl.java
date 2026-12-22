package vn.botnhacviec.expense.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.expense.dto.EntryView;
import vn.botnhacviec.expense.repository.ExpenseReportRepository;

import java.time.*;
import java.util.*;
import java.util.List;

@Repository
public class ExpenseReportRepositoryImpl implements ExpenseReportRepository {

    private static final String FIND_SPENDING_ENTRY_BY_USER_ID_AND_IS_INCOME_AND_REFUND_OF =
            "select id from spending_entry where user_id=? and is_income=false and refund_of is null and spent_on between ? and ? order by amount desc,id desc limit 1";
    private static final String FIND_SPENDING_ENTRY_BY_USER_ID_AND_IS_INCOME_AND_REFUND_OF2 =
            "select id,label_enc,amount,is_income,spent_on from spending_entry where user_id=? and is_income=false and refund_of is null and spent_on between ? and ? order by amount desc,id desc limit 3";
    private static final String SUM_SPENDING_ENTRY_BY_USER_ID_AND_IS_INCOME_AND_SPENT_ON =
            "select coalesce(sum(case when refund_of is null then amount else -amount end),0) from spending_entry where user_id=? and is_income=false and spent_on between ? and ?";

    private final JdbcTemplate db;
    private final CryptoService crypto;

    public ExpenseReportRepositoryImpl(JdbcTemplate db, CryptoService crypto) {
        this.db = db;
        this.crypto = crypto;
    }

    @Override
    public List<Long> findSpendingEntryByUserIdAndIsIncomeAndRefundOf(long uid, java.sql.Date spentOn, java.sql.Date value) {
        return db.queryForList(FIND_SPENDING_ENTRY_BY_USER_ID_AND_IS_INCOME_AND_REFUND_OF, Long.class, uid, spentOn, value);
    }

    @Override
    public List<EntryView> findSpendingEntryByUserIdAndIsIncomeAndRefundOf2(long uid, java.sql.Date spentOn, java.sql.Date value) {
        return db.query(FIND_SPENDING_ENTRY_BY_USER_ID_AND_IS_INCOME_AND_REFUND_OF2, (rs,i)->new EntryView(rs.getLong(1),crypto.decryptText(rs.getString(2)),rs.getLong(3),false,rs.getDate(5).toLocalDate()), uid, spentOn, value);
    }

    @Override
    public Long sumSpendingEntryByUserIdAndIsIncomeAndSpentOn(long uid, java.sql.Date spentOn, java.sql.Date value) {
        return db.queryForObject(SUM_SPENDING_ENTRY_BY_USER_ID_AND_IS_INCOME_AND_SPENT_ON, Long.class, uid, spentOn, value);
    }
}
