package vn.botnhacviec.wallet.service.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.wallet.constants.WalletMessages;
import vn.botnhacviec.wallet.constants.WalletPatterns;
import vn.botnhacviec.wallet.service.WalletService;

import java.time.LocalDate;
import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

@Service
public class WalletServiceImpl implements WalletService {
    private final JdbcTemplate db;
    private final CryptoService crypto;

    public WalletServiceImpl(JdbcTemplate db,CryptoService crypto) {
        this.db=db;
        this.crypto=crypto;
    }

    @Override
    public List<Wallet> list(long uid) {
        return db.query("""
                select w.id,w.name_enc,w.opening,w.is_default,w.archived,coalesce(f.delta,0)
                from finance_wallet w left join
                 (select wallet_id,sum(delta) delta from wallet_flow where user_id=? group by wallet_id) f
                on w.id=f.wallet_id where w.user_id=? order by w.is_default desc,w.id
                """,(rs,i)->new Wallet(rs.getLong(1),crypto.decryptText(rs.getString(2)),rs.getLong(3),
                Math.addExact(rs.getLong(3),rs.getLong(6)),rs.getBoolean(4),rs.getBoolean(5)),uid,uid);
    }

    @Override
    public Long primary(long uid) {
        return db.queryForList("select id from finance_wallet where user_id=? and is_default=true and archived=false",
                Long.class,uid).stream().findFirst().orElse(null);
    }

    @Override
    public Wallet require(long uid,long id) {
        return list(uid).stream().filter(w->w.id()==id && !w.archived()).findFirst()
                .orElseThrow(()->new IllegalArgumentException(WalletMessages.VI_KHONG_TON_TAI_HOAC));
    }

    @Override
    public Wallet named(long uid,String input) {
        String name=ChatLanguage.fold(input).strip();
        var matches=list(uid).stream().filter(w->!w.archived() &&
                (name.equals("#"+w.id()) || ChatLanguage.fold(w.name()).equals(name))).toList();
        if(matches.size()!=1) throw new IllegalArgumentException(WalletMessages.CHUA_RO_VI_NHAN_DANH.formatted(input));
        return matches.getFirst();
    }

    @Override
    public String cleanName(long uid,String name,Long except) {
        String n=name.strip().replaceAll("\\s+"," ");
        if(!WalletPatterns.CLEAN_NAME_PATTERN_0_39.matcher(n).matches() || ChatLanguage.sensitive(n))
            throw new IllegalArgumentException(WalletMessages.TEN_VI_CAN_1_40);
        var all=list(uid);
        if(except==null && all.size()>=50) throw new IllegalArgumentException(WalletMessages.MOI_TAI_KHOAN_TOI_DA);
        if(all.stream().anyMatch(w->!Objects.equals(w.id(),except) && ChatLanguage.fold(w.name()).equals(ChatLanguage.fold(n))))
            throw new IllegalArgumentException(WalletMessages.DA_CO_VI_TRUNG_TEN);
        return n;
    }

    @Override
    public String show(long uid) {
        var rows=list(uid);
        if(rows.isEmpty()) return WalletMessages.CHUA_CO_VI_NHAN_TAO;
        StringBuilder out=new StringBuilder(WalletMessages.VI_CUA_BAN);
        long total=0;
        for(var row:rows) {
            out.append("\n#").append(row.id()).append(" · ").append(row.name())
                .append(row.primary()?WalletMessages.MAC_DINH:row.archived()?WalletMessages.LUU_TRU:"").append(" · ").append(money(row.balance()));
            total=Math.addExact(total,row.balance());
        }
        return WalletMessages.TONG_CAC_VI_CHUA_GOM.formatted(out, money(total));
    }

    @Override
    public Selection select(long uid,String text,Long fallback) {
        var m=WalletPatterns.SUFFIX.matcher(ChatLanguage.fold(text));
        if(!m.find()) return new Selection(text,fallback);
        return new Selection(text.substring(0,m.start()).strip(),named(uid,text.substring(m.start(1))).id());
    }

    @Override
    public void create(long uid,String name,long opening) {
        db.update("insert into finance_wallet(user_id,name_enc,opening,is_default) values(?,?,?,?)",
                uid,crypto.encryptText(cleanName(uid,name,null)),opening,primary(uid)==null);
    }

    @Override
    public void choose(long uid,long id) {
        require(uid,id);
        db.update("update finance_wallet set is_default=(id=?) where user_id=?",id,uid);
    }

    @Override
    public void rename(long uid,long id,String name) {
        require(uid,id);
        db.update("update finance_wallet set name_enc=? where id=? and user_id=?",
                crypto.encryptText(cleanName(uid,name,id)),id,uid);
    }

    @Override
    public void archive(long uid,long id) {
        var wallet=require(uid,id);
        if(wallet.balance()!=0 || wallet.primary()) throw new IllegalArgumentException(WalletMessages.CHI_LUU_TRU_VI_DA);
        db.update("update finance_wallet set archived=true where user_id=? and id=?",uid,id);
    }

    @Override
    public long transfer(long uid,long from,long to,long amount,long fee,LocalDate day) {
        db.update("insert into wallet_transfer(user_id,source_id,destination_id,amount,booked_on) values(?,?,?,?,?)",
                uid,from,to,amount,day);
        long id=db.queryForObject("select max(id) from wallet_transfer where user_id=?",Long.class,uid);
        if(fee>0) db.update("insert into spending_entry(user_id,wallet_id,transfer_id,amount,spent_on,is_income,label_enc) values(?,?,?,?,?,false,?)",
                uid,from,id,fee,day,crypto.encryptText(WalletMessages.PHI_CHUYEN_VI));
        return id;
    }

    @Override
    public long advanced(long uid,Long trip,LocalDate from,LocalDate until) {
        var args=new ArrayList<Object>();
        args.add(uid);
        String sql="select coalesce(sum(total-own_share),0) from shared_bill where user_id=? and reversed_at is null";
        if(trip!=null && trip==0) sql+=" and trip_id is null";
        else if(trip!=null) {sql+=" and trip_id=?";args.add(trip);}
        if(from!=null) {sql+=" and booked_on>=? and booked_on<?";args.add(from);args.add(until);}
        return db.queryForObject(sql,Long.class,args.toArray());
    }
}
