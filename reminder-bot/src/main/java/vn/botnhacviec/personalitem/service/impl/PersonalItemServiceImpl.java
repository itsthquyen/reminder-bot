package vn.botnhacviec.personalitem.service.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.account.service.AccountGuardService;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.expense.service.FinancePolicyService;
import vn.botnhacviec.expense.utils.SpendingText;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.personalitem.constants.PersonalItemMessages;
import vn.botnhacviec.personalitem.constants.PersonalItemPatterns;
import vn.botnhacviec.personalitem.service.PersonalItemService;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.service.UserService;
import vn.botnhacviec.wallet.service.WalletService;

import java.time.*;
import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

@Service
public class PersonalItemServiceImpl implements PersonalItemService {
    private final JdbcTemplate db;
    private final CryptoService crypto;
    private final TimeProvider time;
    private final AccountGuardService guard;
    private final UserService users;
    private final ReminderService reminders;
    private final WalletService wallets;
    private final FinancePolicyService policy;
    private final BudgetService budgets;

    public PersonalItemServiceImpl(JdbcTemplate db,CryptoService crypto,TimeProvider time,AccountGuardService guard,UserService users,
              ReminderService reminders,WalletService wallets,FinancePolicyService policy,BudgetService budgets) {
        this.db=db;this.crypto=crypto;this.time=time;this.guard=guard;this.users=users;
        this.reminders=reminders;this.wallets=wallets;this.policy=policy;this.budgets=budgets;
    }

    @Override
    public String budgetAlerts(long uid, LocalDate date) {
        return budgets.outlook(uid,date,true);
    }

    @Override
    public String analysis(long uid) {
        var view = view(uid);
        var stats = view.stats();
        long delta = stats.expense() - stats.previousExpense();
        return PersonalItemMessages.THU_CHI_TRU_SO_VOI.formatted(SpendingText.money(stats.income()), SpendingText.money(stats.expense()), SpendingText.money(stats.income()-stats.expense()), (delta == 0 ? PersonalItemMessages.KHONG_DOI :
                    (delta > 0 ? PersonalItemMessages.TANG : PersonalItemMessages.GIAM) + SpendingText.money(Math.abs(delta))), SpendingText.money(stats.forecast()), SpendingText.money(stats.unpaid()), budgets.outlook(uid,view.today(),false));
    }

    @Override
    public LocalDateTime localTime(long uid) {
        return time.nowIn(users.find(uid).orElseThrow(()->ApiException.notFound(PersonalItemMessages.KHONG_CO_TAI_KHOAN)).zone());
    }

    @Override
    public LocalDate today(long uid) {
        return time.nowIn(users.find(uid).orElseThrow(()->ApiException.notFound(PersonalItemMessages.KHONG_CO_TAI_KHOAN)).zone()).toLocalDate();
    }

    private static void check(boolean ok,String message) {
        if(!ok) throw ApiException.badRequest(message);
    }

    private static final Set<String> KINDS=Set.of("MEMORY","CONTACT","PROJECT","TASK","BILL","GOAL","HABIT","DOCUMENT");
    private static final Set<String> FINANCE=Set.of("BILL","GOAL");

    private static LocalDate next(int day,YearMonth month) {
        return month.atDay(Math.min(day,month.lengthOfMonth()));
    }

    private static LocalDate birthday(LocalDate stored,LocalDate now) {
        var md=MonthDay.from(stored);
        var date=md.atYear(now.getYear());
        return date.isBefore(now)?md.atYear(now.getYear()+1):date;
    }

    private List<Item> load(long uid,LocalDate now,Long only) {
        Map<Long,Map<LocalDate,Long>> history=new HashMap<>();
        String filter=only==null?"":" and p.id=?";
        Object[] args=only==null?new Object[]{uid}:new Object[]{uid,only};
        db.query("select e.item_id,e.event_day,e.amount from personal_event e join personal_item p on p.id=e.item_id where p.user_id=?"+filter,
                r->{history.computeIfAbsent(r.getLong(1),k->new HashMap<>()).merge(r.getObject(2,LocalDate.class),r.getLong(3),Math::addExact);},args);
        var paid=new HashSet<>(db.queryForList("select recurring_id from spending_entry where user_id=? and recurring_period=?",Long.class,uid,now.withDayOfMonth(1)));
        return db.query("select p.* from personal_item p where p.user_id=?"+filter+" order by p.id desc",(r,i)->{
            long id=r.getLong("id");
            String kind=r.getString("kind");
            var log=history.getOrDefault(id,Map.of());
            int streak=0;
            LocalDate cursor=log.containsKey(now)?now:now.minusDays(1);
            if(kind.equals("HABIT")) while(log.containsKey(cursor)) {streak++;cursor=cursor.minusDays(1);}
            int days=(int)log.keySet().stream().filter(d->YearMonth.from(d).equals(YearMonth.from(now))).count();
            var date=r.getObject("due_on",LocalDate.class);
            Integer cycle=r.getObject("cycle_day",Integer.class);
            if(kind.equals("CONTACT") && date!=null) date=birthday(date,now);
            if(kind.equals("BILL")) date=next(cycle,YearMonth.from(now));
            String detail=crypto.decryptText(r.getString("detail_enc"));
            if(kind.equals("DOCUMENT") && only==null && detail.length()>300) detail=detail.substring(0,300)+"…";
            return new Item(id,kind,crypto.decryptText(r.getString("title_enc")),detail,date,r.getObject("parent_id",Long.class),
                    r.getObject("blocked_by",Long.class),r.getString("stage"),r.getInt("priority"),r.getLong("amount"),cycle,
                    r.getLong("revision"),r.getObject("reminder_id",Long.class),log.values().stream().mapToLong(Long::longValue).sum(),
                    streak,days,kind.equals("BILL")?paid.contains(id):log.containsKey(now),r.getObject("created_on",LocalDate.class));
        },args);
    }

    @Override
    public Item get(long uid,long id) {
        return load(uid,today(uid),id).stream().findFirst().orElseThrow(()->ApiException.notFound(PersonalItemMessages.KHONG_TIM_THAY_MUC.formatted(id)));
    }

    @Override
    public List<Event> events(long uid,long id) {
        get(uid,id);
        return db.query("select id,event_day,kind,amount from personal_event where item_id=? order by id desc limit 100",
                (r,i)->new Event(r.getLong(1),r.getObject(2,LocalDate.class),r.getString(3),r.getLong(4)),id);
    }

    private long sum(long uid,LocalDate start,LocalDate end,boolean income) {
        return db.queryForObject("select coalesce(sum(case when refund_of is null then amount else -amount end),0) from spending_entry where user_id=? and spent_on between ? and ? and is_income=?",
                Long.class,uid,start,end,income);
    }

    @Override
    public View view(long uid) {
        LocalDate date=today(uid), first=date.withDayOfMonth(1);
        var items=load(uid,date,null);
        long income=sum(uid,first,date,true),expense=sum(uid,first,date,false);
        long previous=sum(uid,first.minusMonths(1),date.minusMonths(1),false);
        long fixed=0,unpaid=0,saved=0;
        for(var row:items) {
            if(row.kind().equals("BILL")) {
                fixed+=row.amount();
                if(!row.logged()) unpaid+=row.amount();
            }
            if(row.kind().equals("GOAL")) saved+=row.progress();
        }
        var max=db.queryForList("select amount,label_enc from spending_entry where user_id=? and is_income=false and refund_of is null and spent_on between ? and ? order by amount desc,id desc limit 1",uid,first,date);
        return new View(date,items,new Stats(income,expense,previous,Math.round((double)expense/date.getDayOfMonth()*date.lengthOfMonth()),fixed,unpaid,saved,
                max.isEmpty()?0:((Number)max.getFirst().get("amount")).longValue(),max.isEmpty()?"":crypto.decryptText((String)max.getFirst().get("label_enc"))));
    }

    private Long schedule(long uid,String kind,String title,LocalDate due,Integer cycle) {
        var ctx=users.contextOf(uid);
        var now=time.nowIn(ctx.user().zone());
        LocalDateTime at;
        Recurrence rule=null;
        String label;
        switch(kind) {
            case "BILL" -> {
                rule=Recurrence.monthly(cycle,LocalTime.of(8,0));
                at=rule.nextAfter(now);
                label=PersonalItemMessages.DEN_HAN_THANH_TOAN.formatted(title);
            }
            case "HABIT" -> {
                if(cycle==null) return null;
                rule=Recurrence.daily(LocalTime.of(cycle,0));
                at=rule.nextAfter(now);
                label=PersonalItemMessages.THOI_QUEN.formatted(title);
            }
            case "CONTACT" -> {
                if(due==null) return null;
                at=birthday(due,now.toLocalDate()).atTime(8,0);
                if(!at.isAfter(now)) at=MonthDay.from(due).atYear(at.getYear()+1).atTime(8,0);
                label=PersonalItemMessages.SINH_NHAT.formatted(title);
            }
            case "TASK","GOAL" -> {
                if(due==null) return null;
                at=due.atTime(9,0);
                if(!at.isAfter(now)) return null;
                label=(kind.equals("TASK")?PersonalItemMessages.HAN_CONG_VIEC:PersonalItemMessages.HAN_TIET_KIEM)+title;
            }
            default -> {return null;}
        }
        var result=reminders.create(ctx,new ParseResult(at,rule,null,label,false,null),label);
        if(result instanceof ReminderService.CreateOutcome.Created c) return c.reminder().getId();
        throw ApiException.badRequest(PersonalItemMessages.KHONG_TAO_DUOC_LICH_HAY);
    }

    private void cancel(long uid,Long id) {
        if(id!=null) db.update("update reminder set status='CANCELLED' where id=? and user_id=? and status='PENDING'",id,uid);
    }

    @Override
    @Transactional
    public Item save(long uid,Long id,Input body) {
        guard.lockRow(uid);
        var now=today(uid);
        Item old=id==null?null:get(uid,id);
        String kind=body.kind(), title=Objects.toString(body.title(),"").strip(), detail=Objects.toString(body.detail(),"").strip();
        check(kind!=null && KINDS.contains(kind),PersonalItemMessages.LOAI_MUC_KHONG_HOP_LE);
        if(FINANCE.contains(kind)) policy.check(uid);
        if(old!=null) check(old.kind().equals(kind) && Objects.equals(body.revision(),old.revision()),PersonalItemPatterns.STALE);
        if(kind.equals("CONTACT") && body.due()!=null && body.due().getYear()!=2000)
            body=new Input(kind,title,detail,MonthDay.from(body.due()).atYear(2000),body.parent(),body.blockedBy(),body.priority(),body.amount(),body.cycleDay(),body.revision());
        check(!title.isEmpty() && title.length()<=160 && detail.length()<=(kind.equals("DOCUMENT")?30000:3000),PersonalItemMessages.KIEM_TRA_TEN_VA_DO);
        check(!ChatLanguage.sensitive(title),PersonalItemMessages.KHONG_DUA_MA_BAO_MAT);
        long amount=body.amount()==null?0:body.amount();
        int priority=body.priority()==null?2:body.priority();
        check(priority>=1 && priority<=3,PersonalItemMessages.UU_TIEN_TU_1_DEN);
        if(FINANCE.contains(kind)) check(amount>0 && amount<=999999999999L,PersonalItemMessages.NHAP_SO_TIEN_DUONG_TOI);
        if(kind.equals("GOAL") && old!=null) check(amount>=old.progress(),PersonalItemMessages.MUC_TIEU_THAP_HON_SO);
        if(kind.equals("BILL") && old!=null && old.logged())
            check(amount==old.amount(),PersonalItemMessages.HOAN_TAC_THANH_TOAN_THANG);
        if(kind.equals("BILL")) check(body.cycleDay()!=null && body.cycleDay()>=1 && body.cycleDay()<=31,PersonalItemMessages.NGAY_THANH_TOAN_TU_1);
        if(kind.equals("HABIT") && body.cycleDay()!=null) check(body.cycleDay()>=0 && body.cycleDay()<=23,PersonalItemMessages.GIO_NHAC_TU_0_DEN);
        if(body.due()!=null) check(body.due().getYear()>=1 && body.due().getYear()<=9999,PersonalItemMessages.NGAY_KHONG_HOP_LE);
        if(kind.equals("TASK")) {
            check(body.parent()!=null && get(uid,body.parent()).kind().equals("PROJECT"),PersonalItemMessages.CHON_DU_AN_HOP_LE);
            if(old!=null && old.stage().equals("DONE")) check(detail.lines().noneMatch(line->line.startsWith("[ ] ")),PersonalItemMessages.HAY_MO_LAI_VIEC_TRUOC);
            if(old!=null) check(Objects.equals(old.parent(),body.parent()),PersonalItemMessages.KHONG_DOI_DU_AN_CUA);
            Long dep=body.blockedBy();
            Set<Long> visited=new HashSet<>();
            while(dep!=null) {
                check(!dep.equals(id) && visited.add(dep),PersonalItemMessages.KHONG_THE_TAO_VONG_PHU);
                var task=get(uid,dep);
                check(task.kind().equals("TASK") && Objects.equals(task.parent(),body.parent()),PersonalItemMessages.VIEC_PHU_THUOC_PHAI_CUNG);
                dep=task.blockedBy();
            }
        } else check(body.parent()==null && body.blockedBy()==null,PersonalItemMessages.CHI_CONG_VIEC_DUOC_GAN);
        if(!kind.equals("DOCUMENT")) {
            var others=db.queryForList("select title_enc from personal_item where user_id=? and kind=? and coalesce(parent_id,0)=? and id<>?",
                    String.class,uid,kind,Objects.requireNonNullElse(body.parent(),0L),Objects.requireNonNullElse(id,0L));
            check(others.stream().map(crypto::decryptText).noneMatch(title::equalsIgnoreCase),PersonalItemMessages.TEN_DA_TON_TAI_CHON);
        }
        if(old!=null) cancel(uid,old.reminder()); 
        Long reminder=old!=null && old.stage().equals("DONE")?null:schedule(uid,kind,title,body.due(),body.cycleDay());
        String enc=crypto.encryptText(title),desc=crypto.encryptText(detail);
        if(id==null) {
            db.update("insert into personal_item(user_id,kind,title_enc,detail_enc,due_on,parent_id,blocked_by,priority,amount,cycle_day,reminder_id,created_on) values(?,?,?,?,?,?,?,?,?,?,?,?)",
                uid,kind,enc,desc,body.due(),body.parent(),body.blockedBy(),priority,amount,body.cycleDay(),reminder,now);
            id=db.queryForObject("select max(id) from personal_item where user_id=?",Long.class,uid);
        } else db.update("update personal_item set title_enc=?,detail_enc=?,due_on=?,blocked_by=?,priority=?,amount=?,cycle_day=?,reminder_id=?,revision=revision+1 where user_id=? and id=?",
                enc,desc,body.due(),body.blockedBy(),priority,amount,body.cycleDay(),reminder,uid,id);
        return get(uid,id);
    }

    @Override
    @Transactional
    public Item change(long uid,long id,long revision,String action,long amount) {
        guard.lockRow(uid);
        var item=get(uid,id);
        check(revision==item.revision(),PersonalItemPatterns.STALE);
        if(FINANCE.contains(item.kind())) policy.check(uid);
        LocalDate now=today(uid);
        switch(action) {
            case "TODO","DOING","DONE" -> {
                check(item.kind().equals("TASK"),PersonalItemMessages.DAY_KHONG_PHAI_CONG_VIEC);
                if(action.equals("DONE")) check(item.detail().lines().noneMatch(line->line.startsWith("[ ] ")),PersonalItemMessages.VAN_CON_MUC_KIEM_TRA);
                if(!action.equals("TODO") && item.blockedBy()!=null)
                    check(get(uid,item.blockedBy()).stage().equals("DONE"),PersonalItemMessages.HAY_HOAN_THANH_VIEC_PHU);
                if(!action.equals("DONE")) check(db.queryForObject("select count(*) from personal_item where blocked_by=? and stage<>'TODO'",Long.class,id)==0,
                        PersonalItemMessages.CO_VIEC_PHU_THUOC_DA);
                Long reminder=item.reminder();
                if(action.equals("DONE")) { cancel(uid,reminder);reminder=null; }
                else if(item.stage().equals("DONE")) reminder=schedule(uid,item.kind(),item.title(),item.due(),null);
                db.update("update personal_item set stage=?,reminder_id=? where id=? and user_id=?",action,reminder,id,uid);
            }
            case "PAY" -> {
                check(item.kind().equals("BILL") && !item.logged(),PersonalItemMessages.HOA_DON_DA_THANH_TOAN);
                var period=now.withDayOfMonth(1);
                db.update("insert into spending_entry(user_id,spent_on,amount,label_enc,is_income,category_override,wallet_id,recurring_id,recurring_period) values(?,?,?,?,false,?,?,?,?)",
                        uid,now,item.amount(),crypto.encryptText(item.title()),budgets.category(uid,item.title()),wallets.primary(uid),id,period);
                db.update("insert into personal_event(item_id,event_day,kind,amount,period_key) values(?,?,'PAY',?,?)",id,now,item.amount(),period.toString());
            }
            case "LOG","UNLOG" -> {
                check(item.kind().equals("HABIT"),PersonalItemMessages.CHON_THOI_QUEN);
                if(action.equals("LOG") && !item.logged())
                    db.update("insert into personal_event(item_id,event_day,kind,amount,period_key) values(?,?,'LOG',1,?)",id,now,now.toString());
                else if(action.equals("UNLOG")) db.update("delete from personal_event where item_id=? and period_key=?",id,now.toString());
            }
            case "ADD","WITHDRAW" -> {
                check(item.kind().equals("GOAL") && amount>0 && amount<=999999999999L,PersonalItemMessages.KIEM_TRA_SO_TIEN_TIET);
                long delta=action.equals("ADD")?amount:-amount;
                check(item.progress()+delta>=0 && item.progress()+delta<=item.amount(),PersonalItemMessages.SO_DU_QUY_PHAI_NAM);
                db.update("insert into personal_event(item_id,event_day,kind,amount) values(?,?,?,?)",id,now,action,delta);
            }
            default -> throw ApiException.badRequest(PersonalItemMessages.THAO_TAC_KHONG_HOP_LE);
        }
        db.update("update personal_item set revision=revision+1 where id=? and user_id=?",id,uid);
        return get(uid,id);
    }

    @Override
    public Repeat repeat(long uid,long reminderId,LocalDate date) {
        var attached=db.queryForList("select id,kind,due_on from personal_item where user_id=? and reminder_id=?",uid,reminderId);
        if(attached.isEmpty()) return new Repeat(null,false);
        var row=attached.getFirst();
        long id=((Number)row.get("id")).longValue();
        return switch(row.get("kind").toString()) {
            case "BILL" -> new Repeat(null,db.queryForObject("select count(*) from spending_entry where user_id=? and recurring_id=? and recurring_period=?",
                    Long.class,uid,id,date.withDayOfMonth(1))>0);
            case "HABIT" -> new Repeat(null,db.queryForObject("select count(*) from personal_event where item_id=? and event_day=?",
                    Long.class,id,date)>0);
            case "CONTACT" -> new Repeat(db.queryForObject("select due_on from personal_item where id=? and user_id=?",LocalDate.class,id,uid),false);
            default -> new Repeat(null,false);
        };
    }

    @Override
    @Transactional
    public void undoPayment(long uid,long id,long revision) {
        guard.lockRow(uid);
        policy.check(uid);
        var bill=get(uid,id);
        check(bill.kind().equals("BILL") && bill.revision()==revision && bill.logged(),PersonalItemPatterns.STALE);
        var period=today(uid).withDayOfMonth(1);
        check(db.update("delete from spending_entry where user_id=? and recurring_id=? and recurring_period=?",uid,id,period)==1,PersonalItemPatterns.STALE);
        db.update("delete from personal_event where item_id=? and period_key=?",id,period.toString());
        db.update("update personal_item set revision=revision+1 where id=? and user_id=?",id,uid);
    }

    @Override
    @Transactional
    public Item toggle(long uid,long id,long revision,int line) {
        guard.lockRow(uid);
        var item=get(uid,id);
        check(item.kind().equals("TASK") && item.revision()==revision,PersonalItemPatterns.STALE);
        check(!item.stage().equals("DONE"),PersonalItemMessages.HAY_MO_LAI_VIEC_TRUOC_2);
        String[] parts=item.detail().split("\\R",-1);
        check(line>=0 && line<parts.length,PersonalItemMessages.DONG_KHONG_HOP_LE);
        String value=parts[line];
        check(value.startsWith("[ ] ") || value.startsWith("[x] "),PersonalItemMessages.DAY_KHONG_PHAI_MUC_KIEM);
        parts[line]=(value.startsWith("[ ] ")?"[x] ":"[ ] ")+value.substring(4);
        db.update("update personal_item set detail_enc=?,revision=revision+1 where user_id=? and id=?",crypto.encryptText(String.join("\n",parts)),uid,id);
        return get(uid,id);
    }

    @Override
    @Transactional
    public void remove(long uid,long id,long revision) {
        guard.lockRow(uid);
        var item=get(uid,id);
        check(item.revision()==revision,PersonalItemPatterns.STALE);
        if(FINANCE.contains(item.kind())) policy.check(uid);
        check(db.queryForObject("select count(*) from personal_item where parent_id=? or blocked_by=?",Long.class,id,id)==0,
                PersonalItemMessages.CON_CONG_VIEC_HOAC_PHU);
        cancel(uid,item.reminder());
        db.update("delete from personal_context where user_id=? and item_id=?",uid,id);
        db.update("delete from personal_item where user_id=? and id=?",uid,id);
    }
}
