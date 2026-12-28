package vn.botnhacviec.planner.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.planner.constants.PlannerFeature;
import vn.botnhacviec.planner.constants.PlannerLimits;
import vn.botnhacviec.planner.constants.PlannerWords;
import vn.botnhacviec.planner.domain.AgendaSlot;
import vn.botnhacviec.planner.domain.Board.Job;
import vn.botnhacviec.planner.domain.PlannerRejectedException;
import vn.botnhacviec.planner.domain.Turn;
import vn.botnhacviec.planner.repository.PlannerBoardRepository;
import vn.botnhacviec.planner.service.AgendaPlannerService;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.repository.ReminderRepository;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import static vn.botnhacviec.language.utils.ChatLanguage.fold;
import static vn.botnhacviec.planner.constants.AgendaText.*;
import static vn.botnhacviec.planner.utils.PlannerInput.*;

@Service
public class AgendaPlannerServiceImpl implements AgendaPlannerService {
    private final ReminderRepository reminders;
    private final PlannerBoardRepository store;

    public AgendaPlannerServiceImpl(ReminderRepository reminders,PlannerBoardRepository store) {
        this.reminders=reminders;
        this.store=store;
    }

    private List<AgendaSlot> slots(Turn t,LocalDate from,LocalDate to) {
        check(!to.isBefore(from) && !to.isAfter(from.plusDays(PlannerLimits.MAX_AGENDA_DAYS_AHEAD)),CHI_XEM_TOI_DA_63_NGAY);
        var list=new ArrayList<AgendaSlot>();
        for(var status:List.of(Reminder.Status.PENDING,Reminder.Status.SENDING,Reminder.Status.SENT)) {
            for(var r:reminders.findPersonal(t.uid,status)) {
                var start=t.local(r.getEventAt());
                var rule=r.recurrenceRule();
                var floor=from.minusDays(1).atStartOfDay();
                if(start.isBefore(floor) && rule!=null) start=rule.nextAfter(floor.minusMinutes(1));
                while(start.isBefore(to.plusDays(2).atStartOfDay())) {
                    if(!start.isBefore(floor)) {
                        var duration=r.getDurationMinutes();
                        list.add(new AgendaSlot(start.minusMinutes(r.getBufferMinutes()),start.plusMinutes(duration==null?1:duration),
                                r.getContent()+(duration==null?CHUA_RO_THOI_LUONG:""),r.getId()));
                        check(list.size()<PlannerLimits.MAX_AGENDA_SLOTS,LICH_QUA_DAY_CHON_IT_NGAY_HON);
                    }
                    if(rule==null) break;
                    var next=rule.afterOccurrence(start);
                    check(next.isAfter(start),KIEM_TRA_LAI_LICH_LAP);
                    start=next;
                }
            }
        }
        list.sort(Comparator.comparing(AgendaSlot::start));
        return list;
    }

    @Override
    public List<AgendaSlot> gaps(Turn t,LocalDate from,LocalDate to) {
        var busy=slots(t,from,to);
        var gaps=new ArrayList<AgendaSlot>();
        for(var d=from;!d.isAfter(to);d=d.plusDays(1)) {
            var a=d.atTime(t.board.from);
            var b=d.atTime(t.board.until);
            var now=t.local(t.now).withSecond(0).withNano(0).plusMinutes(1);
            if(a.isBefore(now)) a=now;
            for(var s:busy) {
                if(!s.overlaps(a,b)) continue;
                if(a.isBefore(s.start())) gaps.add(new AgendaSlot(a,s.start(),"",0));
                if(s.end().isAfter(a)) a=s.end();
            }
            if(a.isBefore(b)) gaps.add(new AgendaSlot(a,b,"",0));
        }
        return gaps;
    }

    private String free(Turn t,LocalDate d,int minutes,int buffer) {
        var options=new ArrayList<String>();
        for(var gap:gaps(t,d,d)) {
            if(gap.start().plusMinutes(minutes+buffer).isAfter(gap.end())) continue;
            options.add(gap.start().plusMinutes(buffer).toLocalTime()+"–"+gap.start().plusMinutes(buffer+minutes).toLocalTime());
            if(options.size()==PlannerLimits.FREE_SLOTS_SHOWN) break;
        }
        return d+" · "+(options.isEmpty()?KHONG_DU_CHO:String.join(", ",options))
                +CHI_TINH_LICH_NHAC_CA_NHAN_TRONG;
    }

    private String conflicts(Turn t,LocalDateTime start,int duration,int buffer,long skip) {
        var hits=slots(t,start.toLocalDate(),start.toLocalDate()).stream()
                .filter(s->s.id()!=skip && s.overlaps(start.minusMinutes(buffer),start.plusMinutes(duration))).toList();
        return hits.isEmpty()?KHONG_TRUNG_LICH_TRONG_BOT:TRUNG_LICH+lines(hits)+"\n"+free(t,start.toLocalDate(),duration,buffer);
    }

    @Override
    public void clearWaiting(Turn t,Job j) {
        if(j.waitingReminder==null) return;
        reminders.lockPersonal(j.waitingReminder,t.uid).filter(r->r.getStatus()==Reminder.Status.PENDING)
                .ifPresent(r->t.change(r,()->r.setStatus(Reminder.Status.CANCELLED)));
        j.waitingReminder=null;
    }

    @Override
    public void create(Turn t,String label,LocalDateTime start,int minutes,int buffer,Job waiting) {
        check(t.instant(start.minusMinutes(buffer)).isAfter(t.now) && minutes<=PlannerLimits.MAX_DURATION_MINUTES
                && buffer<=PlannerLimits.MAX_BUFFER_MINUTES,KIEM_TRA_GIO_THOI_LUONG_HOAC_KHOANG);
        t.reversible(()->{
            var r=new Reminder(t.ws,t.uid,t.ctx.account().getId(),label,null,t.instant(start),
                    t.instant(start.minusMinutes(buffer)),null,buffer==0?null:buffer,t.now);
            r.setWindow(minutes,buffer);
            reminders.save(r);
            t.created.add(r);
            if(waiting!=null) waiting.waitingReminder=r.getId();
            t.result+=" #"+r.getId();
        });
    }

    @Override
    public String handle(Turn t) {
        return switch(t.id) {
            case PlannerFeature.APPOINTMENT -> {
                var start=t.at(1);
                int min=t.num(2), buffer=t.has(4)?t.num(4):0;
                create(t,t.arg(3),start,min,buffer,null);
                yield t.write(t.arg(3)+" · "+start+" → "+start.plusMinutes(min)+DEM+buffer+PHUT_N
                        +conflicts(t,start,min,buffer,0));
            }
            case PlannerFeature.CHECK_CLASH -> conflicts(t,t.at(1),t.num(2),0,0);
            case PlannerFeature.FREE_TIME -> {
                if(t.key(1).equals(PlannerWords.KHUNG)) {
                    t.board.from=t.clock(t.arg(2));
                    t.board.until=t.clock(t.arg(3));
                    check(t.board.until.isAfter(t.board.from),KHUNG_GIO_KHONG_HOP_LE);
                    yield t.write(GIO_LAM_VIEC+t.board.from+" → "+t.board.until);
                }
                yield free(t,t.date(t.arg(1)),t.num(2),t.has(3)?t.num(3):0);
            }
            case PlannerFeature.BUFFER, PlannerFeature.MOVE, PlannerFeature.MOVE_OCCURRENCE -> edit(t);
            case PlannerFeature.MOVE_DAY -> batch(t);
            case PlannerFeature.WORK_CYCLE -> cycle(t);
            case PlannerFeature.HOLIDAY -> holiday(t);
            case PlannerFeature.OVERDUE -> overdue(t);
            default -> lines(reminders.findPersonal(t.uid,Reminder.Status.PENDING).stream()
                    .map(r->"#"+r.getId()+" "+t.local(r.getEventAt())+" "+r.getContent()).toList());
        };
    }

    private Reminder get(Turn t,long id,Reminder.Status status) {
        var r=reminders.lockPersonal(id,t.uid).orElseThrow(()->new PlannerRejectedException(KHONG_CO_LICH_CA_NHAN_NAY));
        check(r.getStatus()==status && r.getDebtId()==null && r.getGroupTaskId()==null,KHONG_THE_SUA_LICH_NAY);
        t.proof+=r.getId()+":"+r.getUpdatedAt();
        return r;
    }

    private String edit(Turn t) {
        var r=get(t,Long.parseLong(t.arg(1)),Reminder.Status.PENDING);
        var old=t.local(r.getEventAt());
        check(t.id==PlannerFeature.BUFFER || r.isRecurring()==(t.id==PlannerFeature.MOVE_OCCURRENCE),VOI_LICH_LAP_DUNG_RIENG_DE_DOI);
        var start=t.id==PlannerFeature.BUFFER?old:t.id==PlannerFeature.MOVE_OCCURRENCE?old.toLocalDate().atTime(t.clock(t.key(2))):t.at(2);
        int buffer=t.id==PlannerFeature.BUFFER?t.num(2):r.getBufferMinutes();
        int minutes=Objects.requireNonNullElse(r.getDurationMinutes(),1);
        int before=t.id==PlannerFeature.BUFFER?buffer:Objects.requireNonNullElse(r.getRemindBeforeMinutes(),0);
        var fire=t.instant(start.minusMinutes(before));
        check(buffer<=PlannerLimits.MAX_BUFFER_MINUTES && fire.isAfter(t.now),GIO_GUI_PHAI_O_TUONG_LAI);
        String info="#"+r.getId()+" "+r.getContent()+" "+old+" → "+start+DEM+buffer+PHUT_N
                +conflicts(t,start,minutes,buffer,r.getId());
        t.change(r,()->{
            r.schedule(t.instant(start),fire);
            if(t.id==PlannerFeature.BUFFER) {
                r.setWindow(r.getDurationMinutes(),buffer);
                r.setRemindBeforeMinutes(buffer);
            }
        });
        return t.write(info);
    }

    private String batch(Turn t) {
        var from=t.date(t.arg(1));
        var to=t.date(t.arg(2));
        check(!from.equals(to),HAI_NGAY_GIONG_NHAU);
        var moved=new ArrayList<String>();
        for(var item:reminders.findPersonal(t.uid,Reminder.Status.PENDING)) {
            var old=t.local(item.getEventAt());
            if(!old.toLocalDate().equals(from) || item.isRecurring() || item.getDebtId()!=null) continue;
            if(t.has(3) && Arrays.stream(t.key(3).split(",")).anyMatch(x->fold(item.getContent()).contains(x.strip())
                    || x.strip().equals("#"+item.getId()))) continue;
            var r=get(t,item.getId(),Reminder.Status.PENDING);
            var start=to.atTime(old.toLocalTime());
            var fire=t.instant(start.minusMinutes(Objects.requireNonNullElse(r.getRemindBeforeMinutes(),0)));
            check(fire.isAfter(t.now),GIO_GUI_DA_QUA);
            moved.add("#"+r.getId()+" "+r.getContent()+" "+old+" → "+start+" "
                    +conflicts(t,start,Objects.requireNonNullElse(r.getDurationMinutes(),1),r.getBufferMinutes(),r.getId()));
            t.change(r,()->r.schedule(t.instant(start),fire));
        }
        check(!moved.isEmpty(),KHONG_CO_LICH_DON_PHU_HOP);
        return t.write(lines(moved));
    }

    private String cycle(Turn t) {
        var day=t.date(t.arg(1));
        String[] pattern=t.key(2).split(",");
        int repeat=t.num(3);
        check(pattern.length*repeat<=PlannerLimits.MAX_CYCLE_DAYS,TOI_DA_60_NGAY_MOI_LUOT);
        var preview=new ArrayList<String>();
        for(int i=0;i<repeat*pattern.length;i++) {
            var part=pattern[i%pattern.length].strip();
            if(part.equals("-")) continue;
            String[] pair=part.split("-");
            check(pair.length==2,DUNG_08_00_16_00_HOAC_DAU);
            var a=day.plusDays(i).atTime(t.clock(pair[0]));
            var b=a.toLocalDate().atTime(t.clock(pair[1]));
            if(!b.isAfter(a)) b=b.plusDays(1);
            create(t,CA_LAM,a,(int)Duration.between(a,b).toMinutes(),0,null);
            preview.add(a+" → "+b);
        }
        check(!preview.isEmpty(),CHUA_CO_CA);
        return t.write(lines(preview));
    }

    private String holiday(Turn t) {
        var start=t.date(t.arg(1));
        var end=t.key(2).equals(PlannerWords.HUY)?null:t.date(t.arg(2)).plusDays(1);
        check(end==null || end.isAfter(start),NGAY_KET_THUC_KHONG_HOP_LE);
        String except=t.has(3)?t.key(3):"-";
        return t.write(end==null?HUY_NGHI_TU+start:BO_LUOT_NHAC_CA_NHAN_TU+start+DEN_HET+end.minusDays(1)
                +TRU+except,()->store.holiday(t.uid,t.instant(start.atStartOfDay()),
                end==null?null:t.instant(end.atStartOfDay()),except.equals("-")?"":except));
    }

    private String overdue(Turn t) {
        if(!t.has(1)) return lines(reminders.findPersonal(t.uid,Reminder.Status.SENT).stream()
                .filter(r->r.getEventAt().isBefore(t.now) && !r.isRecurring())
                .map(r->Duration.between(r.getEventAt(),t.now).toDays()+NGAY+r.getId()+" "+r.getContent()).toList());
        var r=get(t,Long.parseLong(t.arg(1)),Reminder.Status.SENT);
        check(!r.isRecurring() && r.getEventAt().isBefore(t.now),VIEC_CHUA_QUA_HAN);
        if(Set.of(PlannerWords.XONG,PlannerWords.BO).contains(t.key(2))) {
            t.change(r,()->r.setStatus(t.key(2).equals(PlannerWords.XONG)?Reminder.Status.DONE:Reminder.Status.CANCELLED));
            return t.write(t.arg(2)+" "+r.getContent());
        }
        var at=t.instant(t.at(2));
        check(at.isAfter(t.now),GIO_DA_QUA);
        t.change(r,()->r.schedule(at,at));
        return t.write(r.getContent()+" → "+t.at(2));
    }
}
