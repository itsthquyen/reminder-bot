package vn.botnhacviec.planner.repository.impl;

import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.common.service.CryptoService;

@Repository
public class PlannerLedger {
    private final JdbcTemplate db;
    private final CryptoService crypto;
    public PlannerLedger(JdbcTemplate db,CryptoService crypto) {
        this.db=db;
        this.crypto=crypto;
    }

    public record Entry(long id,LocalDate day,long amount,String title,long refunded,Long wallet,String source,boolean linked) {}
    public record Cash(Long id,long balance) {}

    public void lock(long uid) {
        db.queryForObject("select id from app_user where id=? for update",Long.class,uid);
    }

    public boolean closed(long uid,LocalDate day) {
        return db.queryForObject("select count(*) from planner_closed_month where user_id=? and first_day=?",
                Integer.class,uid,day.withDayOfMonth(1))!=0;
    }

    public void close(long uid,LocalDate day,boolean close) {
        db.update(close?"insert into planner_closed_month(user_id,first_day) values(?,?)":
                "delete from planner_closed_month where user_id=? and first_day=?",uid,day.withDayOfMonth(1));
    }

    public Cash cash(long uid,LocalDate day) {
        var ids=db.queryForList("select id from finance_wallet where user_id=? and is_default=true and archived=false",Long.class,uid);
        Long id=ids.isEmpty()?null:ids.getFirst();
        long opening=id==null?0:db.queryForObject("select opening from finance_wallet where user_id=? and id=?",Long.class,uid,id);
        long net=db.queryForObject("select coalesce(sum(delta),0) from wallet_flow where user_id=? and booked_on<=? and "
                +(id==null?"wallet_id is null":"wallet_id="+id),Long.class,uid,day);
        return new Cash(id,Math.addExact(opening,net));
    }

    public void adjust(long uid,Long wallet,LocalDate day,long delta,String reason) {
        db.update("insert into planner_cash(user_id,wallet_id,booked_on,delta,reason_enc) values(?,?,?,?,?)",
                uid,wallet,day,delta,crypto.encryptText(reason));
    }

    public List<Entry> entries(long uid,LocalDate day,Long id) {
        String sql="""
            select e.id,e.spent_on,e.amount,e.label_enc,
            (select coalesce(sum(amount),0) from spending_entry where refund_of=e.id), e.wallet_id,
            case when exists(select 1 from statement_row where entry_id=e.id) then 'statement'
                 when exists(select 1 from bank_feed_event where entry_id=e.id) then 'bank' else 'manual' end,
            (e.trip_id is not null or e.recurring_id is not null or exists(select 1 from spending_part where entry_id=e.id))
            from spending_entry e where e.user_id=? and e.refund_of is null and not e.is_income
            and e.transfer_id is null and e.bill_id is null and
            """;
        return db.query(sql+(id==null?"e.spent_on=? order by e.id":"e.id=?"),
                (r,i)->new Entry(r.getLong(1),r.getObject(2,LocalDate.class),r.getLong(3),crypto.decryptText(r.getString(4)),
                        r.getLong(5),r.getObject(6,Long.class),r.getString(7),r.getBoolean(8)),uid,id==null?day:id);
    }

    public void refund(long uid,long id,long amount,LocalDate day) {
        int count=db.update("insert into spending_entry(user_id,trip_id,spent_on,amount,label_enc,is_income,category_override,wallet_id,refund_of) "
                +"select user_id,trip_id,?,?,label_enc,false,category_override,wallet_id,id from spending_entry where user_id=? and id=?",
                day,amount,uid,id);
        if(count!=1) throw new IllegalStateException();
    }

    public long split(long uid,Long wallet,LocalDate day,String label,long amount,Map<String,Long> parts) {
        var key=new GeneratedKeyHolder();
        db.update(c->{
            var stmt=c.prepareStatement("insert into spending_entry(user_id,wallet_id,spent_on,label_enc,amount) values(?,?,?,?,?)",new String[]{"id"});
            stmt.setLong(1,uid);
            stmt.setObject(2,wallet);
            stmt.setObject(3,day);
            stmt.setString(4,crypto.encryptText(label));
            stmt.setLong(5,amount);
            return stmt;
        },key);
        long id=Objects.requireNonNull(key.getKey()).longValue();
        parts.forEach((name,value)->db.update("insert into spending_part(user_id,entry_id,label_enc,amount,remainder) values(?,?,?,?,false)",
                uid,id,crypto.encryptText(name),value));
        return id;
    }

    public void merge(long uid,long keep,long duplicate) {
        db.update("update statement_row set entry_id=? where entry_id=?",keep,duplicate);
        db.update("update bank_feed_event set entry_id=? where entry_id=?",keep,duplicate);
        if(db.update("delete from spending_entry where id=? and user_id=?",duplicate,uid)!=1) throw new IllegalStateException();
    }

    public boolean photo(long uid,long id) {
        return db.queryForObject("select count(*) from note where user_id=? and id=? and kind='PHOTO'",Integer.class,uid,id)>0;
    }

    public List<String> trip(long uid,String name) {
        var trips=db.query("select id,title_enc from spending_trip where user_id=?",
                (r,i)->Map.entry(r.getLong(1),crypto.decryptText(r.getString(2))),uid);
        List<String> out=new ArrayList<>();
        for(var trip:trips) if(trip.getValue().equalsIgnoreCase(name)) {
            out.addAll(db.query("select id,spent_on,label_enc,amount,refund_of from spending_entry where user_id=? and trip_id=? and not is_income order by spent_on",
                    (r,i)->r.getLong(1)+" | "+r.getDate(2)+" | "+crypto.decryptText(r.getString(3))+" | "
                            +(r.getObject(5)==null?1:-1)*r.getLong(4),uid,trip.getKey()));
        }
        return out;
    }
}
