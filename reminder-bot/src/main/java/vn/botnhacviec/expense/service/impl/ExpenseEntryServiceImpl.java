package vn.botnhacviec.expense.service.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.expense.constants.ExpenseEntryMessages;
import vn.botnhacviec.expense.constants.ExpenseEntryPatterns;
import vn.botnhacviec.expense.constants.FinancePolicyConstants;
import vn.botnhacviec.expense.dto.EntryView;
import vn.botnhacviec.expense.dto.SpendingTrip;
import vn.botnhacviec.expense.dto.TitleEdit;
import vn.botnhacviec.expense.service.ExpenseEntryEditService;
import vn.botnhacviec.expense.service.ExpenseEntryService;
import vn.botnhacviec.expense.service.FinanceContextService;
import vn.botnhacviec.expense.service.FinancePolicyService;

import java.time.LocalDate;
import java.util.List;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

@Service
public class ExpenseEntryServiceImpl implements ExpenseEntryService {

    private final JdbcTemplate db;
    private final ExpenseEntryEditService actions;
    private final CryptoService crypto;
    private final FinancePolicyService policy;

    public ExpenseEntryServiceImpl(JdbcTemplate db, ExpenseEntryEditService actions, CryptoService crypto, FinancePolicyService policy) {
        this.db = db;
        this.actions = actions;
        this.crypto = crypto;
        this.policy = policy;
    }

    @Override
    public String renameEntry(long uid,TitleEdit edit,FinanceContextService.State state) {
        long id=edit.id();
        if(edit.type().equals("ghi chu") || edit.type().equals("anh")) return ExpenseEntryMessages.KHONG_TIM_THAY_GHI_CHU.formatted(id);
        if(edit.title().length()>250) return ExpenseEntryMessages.TIEU_DE_TOI_DA_KY;
        var rows=db.queryForList("select amount,revision,is_income from spending_entry where user_id=? and id=?",uid,id);
        if(rows.isEmpty()) return ExpenseEntryMessages.KHONG_TIM_THAY_MUC_TRONG.formatted(id);
        if(actions.linked(uid,id)) return ExpenseEntryMessages.KHONG_THE_DOI_TRUC_TIEP;
        var row=rows.getFirst();
        boolean income=(boolean)row.get("is_income");
        if(edit.type().equals("khoan chi") && income || edit.type().equals("khoan thu") && !income)
            return ExpenseEntryMessages.LOAI_GIAO_DICH_KHONG_KHOP;
        long version=((Number)row.get("revision")).longValue();
        if(state.entry==id && state.revision!=version) return ExpenseEntryMessages.KHOAN_DA_THAY_DOI_HAY;
        if(db.update("update spending_entry set label_enc=?,revision=revision+1 where user_id=? and id=? and revision=?",
                crypto.encryptText(edit.title()),uid,id,version)!=1) return ExpenseEntryMessages.KHOAN_DA_THAY_DOI_CHUA;
        state.entry(id,version+1);
        return ExpenseEntryMessages.DA_SUA_TIEU_DE_KHOAN.formatted((income?"thu":"chi"), id, edit.title(), money(((Number)row.get("amount")).longValue()));
    }

    @Override
    @Transactional(readOnly=true)
    public List<EntryView> latest(long uid,int limit) {
        return db.query("select id,label_enc,amount,is_income,spent_on from spending_entry where user_id=? and refund_of is null order by id desc limit "+Math.min(limit,100),
                (rs,i)->new EntryView(rs.getLong(1),crypto.decryptText(rs.getString(2)),rs.getLong(3),rs.getBoolean(4),rs.getDate(5).toLocalDate()),uid);
    }

    private String change(long uid,long id,String sql,Object value,String done) {
        if(!policy.writable(uid)) return FinancePolicyConstants.PAUSED;
        db.queryForObject("select id from app_user where id=? for update",Long.class,uid);
        if(actions.linked(uid,id)) return ExpenseEntryMessages.KHOAN_NAY_DA_TACH_HOAN;
        return db.update("update spending_entry set revision=revision+1,"+sql+" where user_id=? and id=?",value,uid,id)==1?done:ExpenseEntryMessages.KHONG_TIM_THAY_KHOAN_NAY;
    }

    @Override
    @Transactional
    public String moveEntry(long uid,long id,LocalDate day) {
        return change(uid,id,"spent_on=?",java.sql.Date.valueOf(day),ExpenseEntryMessages.DA_SUA_KHOAN_SANG_NGAY.formatted(id, DAY.format(day)));
    }

    @Override
    @Transactional
    public String flipEntry(long uid,long id,boolean income) {
        return change(uid,id,"category_override=null,is_income=?",income,ExpenseEntryMessages.DA_SUA_KHOAN_THANH.formatted(id, (income?"thu":"chi")));
    }

    @Override
    @Transactional
    public String tagEntry(long uid,long id,String category) {
        return change(uid,id,"category_override=?",category,ExpenseEntryMessages.DA_SUA_KHOAN_SANG_NHOM.formatted(id, category));
    }

    @Override
    public List<SpendingTrip> trips(long user) {
        return db.query("select id,title_enc,active from spending_trip where user_id=? order by id desc",
                (rs, i) -> new SpendingTrip(rs.getLong(1), crypto.decryptText(rs.getString(2)), rs.getBoolean(3)), user);
    }

    @Override
    @Transactional
    public void moveUser(long from, long to) {
        db.update("delete from finance_proposal where user_id in (?,?)",from,to);
        db.update("update finance_wallet set user_id=?,is_default=false where user_id=?",to,from);
        db.update("delete from personal_context where user_id in (?,?)",from,to);
        db.update("delete from personal_receipt where account_id in (select id from channel_account where user_id in (?,?))",from,to);
        db.update("update personal_item set user_id=? where user_id=?",to,from);
        db.update("update spending_trip set user_id=?, active=false where user_id=?", to, from);
        db.update("update spending_entry set user_id=? where user_id=?", to, from);
        db.update("delete from conversation_focus where account_id in (select id from channel_account where user_id in (?,?))",from,to);
        db.update("delete from finance_session where user_id in (?,?)",from,to);
        for(String table:List.of("debt_event","finance_receipt","spending_part","finance_budget","finance_rule","conversation_feedback","wallet_transfer","shared_bill","shared_phrase"))
            db.update("update "+table+" set user_id=? where user_id=?",to,from);
        db.update("update personal_debt set user_id=? where user_id=?", to, from);
    }

    @Override
    public String correct(long uid, String f, LocalDate today) {
        var m = ExpenseEntryPatterns.SUA_KHOAN_CHI_THANH.matcher(f);
        if (!m.matches() || !MONEY.matcher(m.group(2)).matches()) return ExpenseEntryMessages.VI_DU_SUA_KHOAN_12;
        long id = Long.parseLong(m.group(1));
        Entry change = parse(m.group(2), today);
        if (change == null) return ExpenseEntryMessages.CHI_GUI_SO_TIEN_MOI;
        if(actions.linked(uid,id)) return ExpenseEntryMessages.KHONG_THE_SUA_TRUC_TIEP;
        int updated = db.update("update spending_entry set revision=revision+1,amount=? where user_id=? and id=?", change.amount(), uid, id);
        return updated == 1 ? ExpenseEntryMessages.DA_SUA_KHOAN_THANH_2.formatted(id, money(change.amount())) : ExpenseEntryMessages.KHONG_TIM_THAY_KHOAN_NAY;
    }
}
