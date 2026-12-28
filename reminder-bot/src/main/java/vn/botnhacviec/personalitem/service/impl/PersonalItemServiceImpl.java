package vn.botnhacviec.personalitem.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.MoneyLimits;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.SpendingText;
import vn.botnhacviec.ledger.repository.LedgerEntryRepository;
import vn.botnhacviec.ledger.service.FinancePolicyService;
import vn.botnhacviec.personalitem.constants.PersonalItemCodes;
import vn.botnhacviec.personalitem.constants.PersonalItemKind;
import vn.botnhacviec.personalitem.constants.PersonalItemLimits;
import vn.botnhacviec.personalitem.constants.PersonalItemMessages;
import vn.botnhacviec.personalitem.constants.PersonalItemPatterns;
import vn.botnhacviec.personalitem.dto.PersonalItemEvent;
import vn.botnhacviec.personalitem.dto.PersonalItemInput;
import vn.botnhacviec.personalitem.dto.PersonalItemOverview;
import vn.botnhacviec.personalitem.dto.PersonalItemStats;
import vn.botnhacviec.personalitem.dto.PersonalItemView;
import vn.botnhacviec.personalitem.repository.PersonalItemRepository;
import vn.botnhacviec.personalitem.service.PersonalItemService;
import vn.botnhacviec.reminder.dto.RepeatDecision;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.service.UserService;
import vn.botnhacviec.wallet.service.WalletService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.MonthDay;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class PersonalItemServiceImpl implements PersonalItemService {
    private final PersonalItemRepository repository;
    private final CryptoService crypto;
    private final TimeProvider time;
    private final AccountGuardService guard;
    private final UserService users;
    private final ReminderService reminders;
    private final LedgerEntryRepository ledger;
    private final WalletService wallets;
    private final FinancePolicyService policy;
    private final BudgetService budgets;

    public PersonalItemServiceImpl(PersonalItemRepository repository,CryptoService crypto,TimeProvider time,AccountGuardService guard,UserService users,
              ReminderService reminders,WalletService wallets,FinancePolicyService policy,BudgetService budgets, LedgerEntryRepository ledger) {
        this.ledger = ledger;
        this.repository = repository;this.crypto=crypto;this.time=time;this.guard=guard;this.users=users;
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

    private static final Set<String> KINDS=Set.of(PersonalItemKind.MEMORY,PersonalItemKind.CONTACT,PersonalItemKind.PROJECT,PersonalItemKind.TASK,PersonalItemKind.BILL,PersonalItemKind.GOAL,PersonalItemKind.HABIT,PersonalItemKind.DOCUMENT);
    private static final Set<String> FINANCE=Set.of(PersonalItemKind.BILL,PersonalItemKind.GOAL);

    private static LocalDate next(int day,YearMonth month) {
        return month.atDay(Math.min(day,month.lengthOfMonth()));
    }

    private static LocalDate birthday(LocalDate stored,LocalDate now) {
        var md=MonthDay.from(stored);
        var date=md.atYear(now.getYear());
        return date.isBefore(now)?md.atYear(now.getYear()+1):date;
    }

    private List<PersonalItemView> load(long uid,LocalDate now,Long only) {
        Map<Long,Map<LocalDate,Long>> history=new HashMap<>();
        repository.findPersonalEventByUserId(uid, only, history);
        var paid=new HashSet<>(repository.findRecurringIdOfSpendingEntryByUserIdAndRecurringPeriod(uid, now.withDayOfMonth(1)));
        return repository.findPersonalItems(uid, only).stream().map(row->{
            long id=row.id();
            String kind=row.kind();
            var log=history.getOrDefault(id,Map.of());
            int streak=0;
            LocalDate cursor=log.containsKey(now)?now:now.minusDays(1);
            if(kind.equals(PersonalItemKind.HABIT)) while(log.containsKey(cursor)) {streak++;cursor=cursor.minusDays(1);}
            int days=(int)log.keySet().stream().filter(d->YearMonth.from(d).equals(YearMonth.from(now))).count();
            var date=row.dueOn();
            Integer cycle=row.cycleDay();
            if(kind.equals(PersonalItemKind.CONTACT) && date!=null) date=birthday(date,now);
            if(kind.equals(PersonalItemKind.BILL)) date=next(cycle,YearMonth.from(now));
            String detail=row.detail();
            if(kind.equals(PersonalItemKind.DOCUMENT) && only==null && detail.length()>PersonalItemLimits.LIST_PREVIEW) detail=detail.substring(0,PersonalItemLimits.LIST_PREVIEW)+"…";
            return new PersonalItemView(id,kind,row.title(),detail,date,row.parentId(),
                    row.blockedBy(),row.stage(),row.priority(),row.amount(),cycle,
                    row.revision(),row.reminderId(),log.values().stream().mapToLong(Long::longValue).sum(),
                    streak,days,kind.equals(PersonalItemKind.BILL)?paid.contains(id):log.containsKey(now),row.createdOn());
        }).toList();
    }

    @Override
    public PersonalItemView get(long uid,long id) {
        return load(uid,today(uid),id).stream().findFirst().orElseThrow(()->ApiException.notFound(PersonalItemMessages.KHONG_TIM_THAY_MUC.formatted(id)));
    }

    @Override
    public List<PersonalItemEvent> events(long uid,long id) {
        get(uid,id);
        return repository.findPersonalEventByItemId(id);
    }

    private long sum(long uid,LocalDate start,LocalDate end,boolean income) {
        return repository.sumSpendingEntryByUserIdAndSpentOnAndIsIncome(uid, start, end, income);
    }

    @Override
    public PersonalItemOverview view(long uid) {
        LocalDate date=today(uid), first=date.withDayOfMonth(1);
        var items=load(uid,date,null);
        long income=sum(uid,first,date,true),expense=sum(uid,first,date,false);
        long previous=sum(uid,first.minusMonths(1),date.minusMonths(1),false);
        long fixed=0,unpaid=0,saved=0;
        for(var row:items) {
            if(row.kind().equals(PersonalItemKind.BILL)) {
                fixed+=row.amount();
                if(!row.logged()) unpaid+=row.amount();
            }
            if(row.kind().equals(PersonalItemKind.GOAL)) saved+=row.progress();
        }
        var max=repository.findSpendingEntryByUserIdAndIsIncomeAndRefundOf(uid, first, date);
        return new PersonalItemOverview(date,items,new PersonalItemStats(income,expense,previous,Math.round((double)expense/date.getDayOfMonth()*date.lengthOfMonth()),fixed,unpaid,saved,
                max.isEmpty()?0:((Number)max.getFirst().get("amount")).longValue(),max.isEmpty()?"":crypto.decryptText((String)max.getFirst().get("label_enc"))));
    }

    private Long schedule(long uid,String kind,String title,LocalDate due,Integer cycle) {
        var ctx=users.contextOf(uid);
        var now=time.nowIn(ctx.user().zone());
        LocalDateTime at;
        Recurrence rule=null;
        String label;
        switch(kind) {
            case PersonalItemKind.BILL -> {
                rule=Recurrence.monthly(cycle,PersonalItemLimits.MORNING);
                at=rule.nextAfter(now);
                label=PersonalItemMessages.DEN_HAN_THANH_TOAN.formatted(title);
            }
            case PersonalItemKind.HABIT -> {
                if(cycle==null) return null;
                rule=Recurrence.daily(LocalTime.of(cycle,0));
                at=rule.nextAfter(now);
                label=PersonalItemMessages.THOI_QUEN.formatted(title);
            }
            case PersonalItemKind.CONTACT -> {
                if(due==null) return null;
                at=birthday(due,now.toLocalDate()).atTime(PersonalItemLimits.MORNING);
                if(!at.isAfter(now)) at=MonthDay.from(due).atYear(at.getYear()+1).atTime(PersonalItemLimits.MORNING);
                label=PersonalItemMessages.SINH_NHAT.formatted(title);
            }
            case PersonalItemKind.TASK,PersonalItemKind.GOAL -> {
                if(due==null) return null;
                at=due.atTime(PersonalItemLimits.TASK_TIME);
                if(!at.isAfter(now)) return null;
                label=(kind.equals(PersonalItemKind.TASK)?PersonalItemMessages.HAN_CONG_VIEC:PersonalItemMessages.HAN_TIET_KIEM)+title;
            }
            default -> {return null;}
        }
        var result=reminders.create(ctx,new ParseResult(at,rule,null,label,false,null),label);
        if(result instanceof ReminderService.CreateOutcome.Created c) return c.reminder().getId();
        throw ApiException.badRequest(PersonalItemMessages.KHONG_TAO_DUOC_LICH_HAY);
    }

    private void cancel(long uid,Long id) {
        if(id!=null) repository.updateReminderStatusByIdAndUserIdAndStatus(id, uid);
    }

    @Override
    @Transactional
    public PersonalItemView save(long uid,Long id,PersonalItemInput body) {
        return Decision.firstOf(new ItemDraft(uid, id, body), null,
                this::checkKind, this::checkNumbers, this::checkDates, this::checkTask, this::store);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class ItemDraft {
        private final long uid;
        private Long id;
        private PersonalItemInput body;
        private LocalDate now;
        private PersonalItemView old;
        private String kind;
        private String title;
        private String detail;
        private long amount;
        private int priority;

        private ItemDraft(long uid, Long id, PersonalItemInput body) {
            this.uid = uid;
            this.id = id;
            this.body = body;
        }
    }

    /** Loại mục, phiên bản, tiêu đề và nội dung. */
    private Decision<PersonalItemView> checkKind(ItemDraft turn) {
        guard.lockRow(turn.uid);
        turn.now=today(turn.uid);
        turn.old=turn.id==null?null:get(turn.uid,turn.id);
        turn.kind=turn.body.kind();
        turn.title=Objects.toString(turn.body.title(),"").strip();
        turn.detail=Objects.toString(turn.body.detail(),"").strip();
        check(turn.kind!=null && KINDS.contains(turn.kind),PersonalItemMessages.LOAI_MUC_KHONG_HOP_LE);
        if(FINANCE.contains(turn.kind)) policy.check(turn.uid);
        if(turn.old!=null) check(turn.old.kind().equals(turn.kind) && Objects.equals(turn.body.revision(),turn.old.revision()),PersonalItemPatterns.STALE);
        if(turn.kind.equals(PersonalItemKind.CONTACT) && turn.body.due()!=null && turn.body.due().getYear()!=PersonalItemLimits.ANY_YEAR)
            turn.body=new PersonalItemInput(turn.kind,turn.title,turn.detail,MonthDay.from(turn.body.due()).atYear(PersonalItemLimits.ANY_YEAR),turn.body.parent(),turn.body.blockedBy(),turn.body.priority(),turn.body.amount(),turn.body.cycleDay(),turn.body.revision());
        check(!turn.title.isEmpty() && turn.title.length()<=PersonalItemLimits.MAX_TITLE && turn.detail.length()<=(turn.kind.equals(PersonalItemKind.DOCUMENT)?PersonalItemLimits.MAX_DOCUMENT:PersonalItemLimits.MAX_DETAIL),PersonalItemMessages.KIEM_TRA_TEN_VA_DO);
        check(!ChatLanguage.sensitive(turn.title),PersonalItemMessages.KHONG_DUA_MA_BAO_MAT);
        return Decision.next();
    }

    /** Số tiền, mức ưu tiên. */
    private Decision<PersonalItemView> checkNumbers(ItemDraft turn) {
        turn.amount=turn.body.amount()==null?0:turn.body.amount();
        turn.priority=turn.body.priority()==null?2:turn.body.priority();
        check(turn.priority>=1 && turn.priority<=PersonalItemLimits.LOWEST_PRIORITY,PersonalItemMessages.UU_TIEN_TU_1_DEN);
        if(FINANCE.contains(turn.kind)) check(turn.amount>0 && turn.amount<=MoneyLimits.MAX_AMOUNT,PersonalItemMessages.NHAP_SO_TIEN_DUONG_TOI);
        if(turn.kind.equals(PersonalItemKind.GOAL) && turn.old!=null) check(turn.amount>=turn.old.progress(),PersonalItemMessages.MUC_TIEU_THAP_HON_SO);
        return Decision.next();
    }

    /** Ngày thanh toán, giờ nhắc, hạn. */
    private Decision<PersonalItemView> checkDates(ItemDraft turn) {
        if(turn.kind.equals(PersonalItemKind.BILL) && turn.old!=null && turn.old.logged())
            check(turn.amount==turn.old.amount(),PersonalItemMessages.HOAN_TAC_THANH_TOAN_THANG);
        if(turn.kind.equals(PersonalItemKind.BILL)) check(turn.body.cycleDay()!=null && turn.body.cycleDay()>=1 && turn.body.cycleDay()<=31,PersonalItemMessages.NGAY_THANH_TOAN_TU_1);
        if(turn.kind.equals(PersonalItemKind.HABIT) && turn.body.cycleDay()!=null) check(turn.body.cycleDay()>=0 && turn.body.cycleDay()<=23,PersonalItemMessages.GIO_NHAC_TU_0_DEN);
        if(turn.body.due()!=null) check(turn.body.due().getYear()>=1 && turn.body.due().getYear()<=9999,PersonalItemMessages.NGAY_KHONG_HOP_LE);
        return Decision.next();
    }

    /** Việc thuộc dự án nào, chờ việc nào. */
    private Decision<PersonalItemView> checkTask(ItemDraft turn) {
        if(turn.kind.equals(PersonalItemKind.TASK)) {
            check(turn.body.parent()!=null && get(turn.uid,turn.body.parent()).kind().equals(PersonalItemKind.PROJECT),PersonalItemMessages.CHON_DU_AN_HOP_LE);
            if(turn.old!=null && turn.old.stage().equals(PersonalItemCodes.DONE)) check(turn.detail.lines().noneMatch(line->line.startsWith("[ ] ")),PersonalItemMessages.HAY_MO_LAI_VIEC_TRUOC);
            if(turn.old!=null) check(Objects.equals(turn.old.parent(),turn.body.parent()),PersonalItemMessages.KHONG_DOI_DU_AN_CUA);
            Long dep=turn.body.blockedBy();
            Set<Long> visited=new HashSet<>();
            while(dep!=null) {
                check(!dep.equals(turn.id) && visited.add(dep),PersonalItemMessages.KHONG_THE_TAO_VONG_PHU);
                var task=get(turn.uid,dep);
                check(task.kind().equals(PersonalItemKind.TASK) && Objects.equals(task.parent(),turn.body.parent()),PersonalItemMessages.VIEC_PHU_THUOC_PHAI_CUNG);
                dep=task.blockedBy();
            }
        } else check(turn.body.parent()==null && turn.body.blockedBy()==null,PersonalItemMessages.CHI_CONG_VIEC_DUOC_GAN);
        if(!turn.kind.equals(PersonalItemKind.DOCUMENT)) {
            var others=repository.findTitleEncOfPersonalItemByUserIdAndKindAndId(turn.uid, turn.kind, Objects.requireNonNullElse(turn.body.parent(),0L), Objects.requireNonNullElse(turn.id,0L));
            check(others.stream().map(crypto::decryptText).noneMatch(turn.title::equalsIgnoreCase),PersonalItemMessages.TEN_DA_TON_TAI_CHON);
        }
        return Decision.next();
    }

    /** Đặt lại lời nhắc rồi lưu. */
    private Decision<PersonalItemView> store(ItemDraft turn) {
        if(turn.old!=null) cancel(turn.uid,turn.old.reminder()); 
        Long reminder=turn.old!=null && turn.old.stage().equals(PersonalItemCodes.DONE)?null:schedule(turn.uid,turn.kind,turn.title,turn.body.due(),turn.body.cycleDay());
        String enc=crypto.encryptText(turn.title);
        String desc=crypto.encryptText(turn.detail);
        if(turn.id==null) {
            repository.insertPersonalItem(turn.uid, turn.kind, enc, desc, turn.body.due(), turn.body.parent(), turn.body.blockedBy(), turn.priority, turn.amount, turn.body.cycleDay(), reminder, turn.now);
            turn.id=repository.findPersonalItemByUserId(turn.uid);
        } else repository.updatePersonalItemTitleEncDetailEncByUserIdAndId(enc, desc, turn.body.due(), turn.body.blockedBy(), turn.priority, turn.amount, turn.body.cycleDay(), reminder, turn.uid, turn.id);
        return Decision.of(get(turn.uid,turn.id));
    }

    @Override
    @Transactional
    public PersonalItemView change(long uid,long id,long revision,String action,long amount) {
        guard.lockRow(uid);
        var item=get(uid,id);
        check(revision==item.revision(),PersonalItemPatterns.STALE);
        if(FINANCE.contains(item.kind())) policy.check(uid);
        LocalDate now=today(uid);
        switch(action) {
            case PersonalItemCodes.TODO,PersonalItemCodes.DOING,PersonalItemCodes.DONE -> {
                check(item.kind().equals(PersonalItemKind.TASK),PersonalItemMessages.DAY_KHONG_PHAI_CONG_VIEC);
                if(action.equals(PersonalItemCodes.DONE)) check(item.detail().lines().noneMatch(line->line.startsWith("[ ] ")),PersonalItemMessages.VAN_CON_MUC_KIEM_TRA);
                if(!action.equals(PersonalItemCodes.TODO) && item.blockedBy()!=null)
                    check(get(uid,item.blockedBy()).stage().equals(PersonalItemCodes.DONE),PersonalItemMessages.HAY_HOAN_THANH_VIEC_PHU);
                if(!action.equals(PersonalItemCodes.DONE)) check(repository.countPersonalItemByBlockedByAndStage(id)==0,
                        PersonalItemMessages.CO_VIEC_PHU_THUOC_DA);
                Long reminder=item.reminder();
                if(action.equals(PersonalItemCodes.DONE)) { cancel(uid,reminder);reminder=null; }
                else if(item.stage().equals(PersonalItemCodes.DONE)) reminder=schedule(uid,item.kind(),item.title(),item.due(),null);
                repository.updatePersonalItemStageReminderIdByIdAndUserId(action, reminder, id, uid);
            }
            case PersonalItemCodes.PAY -> {
                check(item.kind().equals(PersonalItemKind.BILL) && !item.logged(),PersonalItemMessages.HOA_DON_DA_THANH_TOAN);
                var period=now.withDayOfMonth(1);
                ledger.insertRecurring(uid, now, item.amount(), crypto.encryptText(item.title()), budgets.category(uid,item.title()), wallets.primary(uid), id, period);
                repository.insertPersonalEvent(id, now, item.amount(), period.toString());
            }
            case PersonalItemCodes.LOG,PersonalItemCodes.UNLOG -> {
                check(item.kind().equals(PersonalItemKind.HABIT),PersonalItemMessages.CHON_THOI_QUEN);
                if(action.equals(PersonalItemCodes.LOG) && !item.logged())
                    repository.insertPersonalEvent2(id, now, now.toString());
                else if(action.equals(PersonalItemCodes.UNLOG)) repository.deletePersonalEventByItemIdAndPeriodKey(id, now.toString());
            }
            case PersonalItemCodes.ADD,PersonalItemCodes.WITHDRAW -> {
                check(item.kind().equals(PersonalItemKind.GOAL) && amount>0 && amount<=MoneyLimits.MAX_AMOUNT,PersonalItemMessages.KIEM_TRA_SO_TIEN_TIET);
                long delta=action.equals(PersonalItemCodes.ADD)?amount:-amount;
                check(item.progress()+delta>=0 && item.progress()+delta<=item.amount(),PersonalItemMessages.SO_DU_QUY_PHAI_NAM);
                repository.insertPersonalEvent3(id, now, action, delta);
            }
            default -> throw ApiException.badRequest(PersonalItemMessages.THAO_TAC_KHONG_HOP_LE);
        }
        repository.updatePersonalItemRevisionByIdAndUserId(id, uid);
        return get(uid,id);
    }

    @Override
    public RepeatDecision repeat(long uid,long reminderId,LocalDate date) {
        var attached=repository.findPersonalItemByUserIdAndReminderId(uid, reminderId);
        if(attached.isEmpty()) return new RepeatDecision(null,false);
        var row=attached.getFirst();
        long id=((Number)row.get("id")).longValue();
        return switch(row.get("kind").toString()) {
            case PersonalItemKind.BILL -> new RepeatDecision(null,repository.countSpendingEntryByUserIdAndRecurringIdAndRecurringPeriod(uid, id, date.withDayOfMonth(1))>0);
            case PersonalItemKind.HABIT -> new RepeatDecision(null,repository.countPersonalEventByItemIdAndEventDay(id, date)>0);
            case PersonalItemKind.CONTACT -> new RepeatDecision(repository.findDueOnOfPersonalItemByIdAndUserId(id, uid),false);
            default -> new RepeatDecision(null,false);
        };
    }

    @Override
    @Transactional
    public void undoPayment(long uid,long id,long revision) {
        guard.lockRow(uid);
        policy.check(uid);
        var bill=get(uid,id);
        check(bill.kind().equals(PersonalItemKind.BILL) && bill.revision()==revision && bill.logged(),PersonalItemPatterns.STALE);
        var period=today(uid).withDayOfMonth(1);
        check(ledger.deleteRecurring(uid, id, period)==1,PersonalItemPatterns.STALE);
        repository.deletePersonalEventByItemIdAndPeriodKey(id, period.toString());
        repository.updatePersonalItemRevisionByIdAndUserId(id, uid);
    }

    @Override
    @Transactional
    public PersonalItemView toggle(long uid,long id,long revision,int line) {
        guard.lockRow(uid);
        var item=get(uid,id);
        check(item.kind().equals(PersonalItemKind.TASK) && item.revision()==revision,PersonalItemPatterns.STALE);
        check(!item.stage().equals(PersonalItemCodes.DONE),PersonalItemMessages.HAY_MO_LAI_VIEC_TRUOC_2);
        String[] parts=item.detail().split("\\R",-1);
        check(line>=0 && line<parts.length,PersonalItemMessages.DONG_KHONG_HOP_LE);
        String value=parts[line];
        check(value.startsWith("[ ] ") || value.startsWith("[x] "),PersonalItemMessages.DAY_KHONG_PHAI_MUC_KIEM);
        parts[line]=(value.startsWith("[ ] ")?"[x] ":"[ ] ")+value.substring(4);
        repository.updatePersonalItemDetailEncByUserIdAndId(crypto.encryptText(String.join("\n",parts)), uid, id);
        return get(uid,id);
    }

    @Override
    @Transactional
    public void remove(long uid,long id,long revision) {
        guard.lockRow(uid);
        var item=get(uid,id);
        check(item.revision()==revision,PersonalItemPatterns.STALE);
        if(FINANCE.contains(item.kind())) policy.check(uid);
        check(repository.countPersonalItemByParentIdAndBlockedBy(id)==0,
                PersonalItemMessages.CON_CONG_VIEC_HOAC_PHU);
        cancel(uid,item.reminder());
        repository.deletePersonalContextByUserIdAndItemId(uid, id);
        repository.deletePersonalItemByUserIdAndId(uid, id);
    }
}
