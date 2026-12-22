package vn.botnhacviec.debt.service.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.debt.constants.DebtLedgerMessages;
import vn.botnhacviec.debt.constants.DebtLedgerPatterns;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.expense.service.FinancePolicyService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.wallet.service.WalletService;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class DebtLedgerServiceImpl implements DebtLedgerService {
    private final JdbcTemplate db;
    private final CryptoService crypto;
    private final TimeProvider time;
    private final FinancePolicyService policy;
    private final WalletService wallets;

    public DebtLedgerServiceImpl(JdbcTemplate db,CryptoService crypto,TimeProvider time,FinancePolicyService policy, WalletService wallets) {
        this.wallets=wallets;
        this.policy=policy;
        this.db=db;
        this.crypto=crypto;
        this.time=time;
    }

    @Override
    public List<Debt> all(long uid) {
        return db.query("select id,creditor_enc,amount,revision,closed,receivable from personal_debt where user_id=? order by id",
                (rs,i)->new Debt(rs.getLong(1),crypto.decryptText(rs.getString(2)),rs.getBoolean(5)?0:rs.getLong(3),rs.getLong(4),rs.getBoolean(6)),uid);
    }

    @Override
    public List<Debt> side(long uid,boolean receivable) {
        return all(uid).stream().filter(d->d.receivable()==receivable).toList();
    }

    private List<Event> events(long uid,String clause,Object... values) {
        var args=new java.util.ArrayList<Object>();
        args.add(uid);
        java.util.Collections.addAll(args,values);
        return db.query("select id,debt_id,kind,before_vnd,after_vnd,paid,occurred_on,created_at,reversal_of,wallet_id,bill_id from debt_event where user_id=? "
                        +clause+" order by id desc limit 50",
                (rs,i)->new Event(rs.getLong(1),rs.getLong(2),rs.getString(3),rs.getLong(4),rs.getLong(5),rs.getLong(6),
                        rs.getObject(7,LocalDate.class),rs.getLong(8),rs.getObject(9,Long.class),rs.getObject(10,Long.class),rs.getObject(11,Long.class)),args.toArray());
    }

    @Override
    public List<Event> history(long uid,long id) {
        return events(uid,"and debt_id=?",id);
    }

    @Override
    @Transactional
    public Debt create(long uid,String name,long value,LocalDate date,boolean receivable) {
        policy.check(uid);
        db.queryForObject("select id from app_user where id=? for update",Long.class,uid);
        if(value<=0 || value>999999999999L || name==null || name.length()>100 ||
                !DebtLedgerPatterns.CREATE_PATTERN.matcher(name).matches()) throw new ApiException(422,DebtLedgerMessages.KIEM_TRA_TEN_VA_SO);
        if(side(uid,receivable).stream().anyMatch(d->ChatLanguage.fold(d.name()).equals(ChatLanguage.fold(name))))
            throw new ApiException(409,DebtLedgerMessages.TEN_DA_CO_TRONG_SO);
        return new Debt(open(uid,name,value,date,receivable),name,value,0,receivable);
    }

    @Override
    public long open(long uid,String name,long value,LocalDate date,boolean receivable) {
        db.update("insert into personal_debt(user_id,creditor_enc,amount,receivable) values(?,?,?,?)",uid,crypto.encryptText(name),value,receivable);
        long id=db.queryForObject("select max(id) from personal_debt where user_id=?",Long.class,uid);
        db.update("insert into debt_event(user_id,debt_id,kind,before_vnd,after_vnd,created_at,occurred_on) values(?,?,'OPENING',0,?,?,?)",
                uid,id,value,time.now().getEpochSecond(),date);
        return id;
    }

    @Override
    public long repayments(long uid, LocalDate from, LocalDate until) {
        return principal(uid,from,until,false);
    }


    @Override
    public List<PaymentTotal> payments(long uid, boolean receivable, LocalDate from, LocalDate until) {
        String sql = """
                select d.creditor_enc, p.total from personal_debt d join
                  (select debt_id,sum(paid) total from debt_event where user_id=?
                """ + (from == null ? "" : " and occurred_on>=? and occurred_on<? ") + """
                   group by debt_id having sum(paid)>0) p on p.debt_id=d.id
                 where d.user_id=? and d.receivable=? order by p.total desc,d.id
                """;
        return db.query(sql,(rs,i)->new PaymentTotal(crypto.decryptText(rs.getString(1)),rs.getLong(2)),
                from==null ? new Object[]{uid,uid,receivable} : new Object[]{uid,from,until,uid,receivable});
    }

    @Override
    public long principal(long uid,LocalDate from,LocalDate until,boolean receivable) {
        return db.queryForObject("select coalesce(sum(e.paid),0) from debt_event e join personal_debt d on d.id=e.debt_id and d.user_id=e.user_id where e.user_id=? and d.receivable=?"
                +(from==null?"":" and occurred_on>=? and occurred_on<?"),Long.class,
                from==null?new Object[]{uid,receivable}:new Object[]{uid,receivable,from,until});
    }

    @Override
    @Transactional
    public Event reverse(long uid,long eventId,long revision,UUID key) {
        policy.check(uid);
        db.queryForObject("select id from app_user where id=? for update",Long.class,uid);
        var previous=events(uid,"and request_key=?",key.toString());
        if(!previous.isEmpty()) {
            var old=previous.getFirst();
            if(!"UNDO".equals(old.kind()) || !Long.valueOf(eventId).equals(old.reversalOf()))
                throw new ApiException(409,DebtLedgerMessages.MA_YEU_CAU_DA_DUNG);
            return old;
        }
        var rows=events(uid,"and id=?",eventId);
        if(rows.isEmpty()) throw ApiException.notFound(DebtLedgerMessages.KHONG_CO_GIAO_DICH_NAY);
        var event=rows.getFirst();
        if(!event.kind().equals("PAY") || history(uid,event.debtId()).getFirst().id()!=eventId)
            throw new ApiException(409,DebtLedgerMessages.CHI_HOAN_TAC_KHOAN_TRA);
        return change(uid,event.debtId(),revision,"UNDO",0,event.day(),key);
    }

    @Override
    @Transactional
    public Event change(long uid,long id,long revision,String kind,long value,LocalDate date,UUID request) {
        return change(uid,id,revision,kind,value,date,request,null);
    }

    @Override
    @Transactional
    public Event change(long uid,long id,long revision,String kind,long value,LocalDate date,UUID request,Long wallet) {
        policy.check(uid);
        db.queryForObject("select id from app_user where id=? for update",Long.class,uid);
        if(request!=null) {
            var previous=events(uid,"and request_key=?",request.toString());
            if(!previous.isEmpty()) {
                Event e=previous.getFirst();
                if(e.debtId()!=id || !e.kind().equals(kind) || e.paid()!=value || wallet!=null && !wallet.equals(e.walletId()))
                    throw new ApiException(409,DebtLedgerMessages.MA_YEU_CAU_DA_DUNG_2);
                return e;
            }
        }
        var row=all(uid).stream().filter(d->d.id()==id).findFirst().orElseThrow(()->ApiException.notFound(DebtLedgerMessages.KHONG_CO_KHOAN_NO_NAY));
        if(row.revision()!=revision) throw new ApiException(409,DebtLedgerMessages.SO_DU_DA_THAY_DOI);
        long before=row.amount(), after, paid=0;
        Long reversal=null;
        if(value<0 || value>999999999999L) throw new ApiException(422,DebtLedgerMessages.SO_TIEN_KHONG_HOP_LE);
        switch(kind) {
            case "PAY" -> {
                if(value==0 || value>before) throw new ApiException(422,DebtLedgerMessages.KIEM_TRA_SO_TIEN);
                if(wallet==null) wallet=wallets.primary(uid);
                if(wallet!=null) {
                    try { wallets.require(uid,wallet); }
                    catch(IllegalArgumentException e) { throw ApiException.notFound(DebtLedgerMessages.KHONG_CO_VI_NAY); }
                }
                paid=value;
                after=before-paid;
            }
            case "SET" -> after=value;
            case "BORROW" -> after=before+value;
            case "UNDO","CORRECT" -> {
                var last=history(uid,id).getFirst();
                if(!last.kind().equals("PAY") || value>last.beforeVnd())
                    throw new ApiException(409,DebtLedgerMessages.CHI_SUA_HOAC_HOAN_TAC);
                wallet=last.walletId();
                reversal=last.id();
                paid=value-last.paid();
                after=last.beforeVnd()-value;
                date=last.day();
            }
            default -> throw new IllegalArgumentException(DebtLedgerMessages.KHONG_RO_LOAI_THAY_DOI);
        }
        if(after>999999999999L) throw new ApiException(422,DebtLedgerMessages.SO_DU_VUOT_GIOI_HAN);
        // V10 requires a positive amount. A closed debt keeps its last positive value internally.
        db.update("update personal_debt set closed=?,amount=?,revision=revision+1 where user_id=? and id=?",
                after==0,after==0?before:after,uid,id);
        if(after==0) db.update("update reminder set status='CANCELLED' where user_id=? and debt_id=? and status='PENDING'",uid,id);
        db.update("insert into debt_event(user_id,debt_id,kind,before_vnd,after_vnd,paid,occurred_on,created_at,reversal_of,request_key,wallet_id) values(?,?,?,?,?,?,?,?,?,?,?)",
                uid,id,kind,before,after,paid,date,time.now().getEpochSecond(),reversal,request==null?null:request.toString(),wallet);
        return history(uid,id).getFirst();
    }
}
