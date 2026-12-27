package vn.botnhacviec.planner.service.impl;

import java.time.*;
import java.util.*;
import java.util.stream.*;
import org.springframework.stereotype.Component;
import vn.botnhacviec.planner.domain.Board;
import vn.botnhacviec.planner.domain.Board.*;
import vn.botnhacviec.planner.repository.impl.*;
import vn.botnhacviec.planner.constants.Commands;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.repository.ReminderRepository;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.domain.Workspace;
import static vn.botnhacviec.language.utils.ChatLanguage.fold;
import static vn.botnhacviec.planner.service.impl.Turn.*;
import static vn.botnhacviec.planner.constants.RostersText.*;

@Component
class Rosters {
    private static final Duration OFFER=Duration.ofMinutes(30);
    private final PlannerStore store;

    Rosters(PlannerStore store) { this.store=store; }

    String handle(Turn t) {
        return switch(t.id) {
            case 106,107 -> care(t);
            case 108 -> shift(t);
            case 109 -> swap(t);
            case 110 -> queue(t);
            default -> throw new Rejected(KHONG_CO_LENH_CA);
        };
    }

    private String care(Turn t) {
        check(t.privateChannel,DUNG_CHAT_RIENG_VOI_MA_NHOM);
        String subject=t.id+"-"+t.key(1);
        var data=t.board.volunteers;
        if(t.key(2).equals("moi")) {
            check(t.admin,CHI_QUAN_TRI_VIEN_DUOC_MOI);
            long user=Long.parseLong(t.arg(3));
            check(!store.role(t.ws,user).isEmpty(),CHUA_THUOC_NHOM);
            data.put(subject+"-invite-"+user,user);
            return t.write(MOI+user+" · "+t.arg(1));
        }
        String consent=subject+"-ok-"+t.uid;
        if(t.key(2).equals("dong y")) {
            need(data.remove(subject+"-invite-"+t.uid));
            data.put(consent,t.uid);
            return t.write(DONG_Y_CHAM_SOC+t.arg(1));
        }
        check(data.containsKey(consent),CAN_LOI_MOI_VA_DONG_Y_TRUOC);
        String key=subject+"-"+(t.id==106?t.today+"-"+t.key(2):t.date(t.arg(2)));
        Long person=data.get(key);
        if(t.id==106) {
            if(person!=null) return DA_CHO_AN+person+" "+t.arg(2);
            data.put(key,t.uid);
            return t.write(t.arg(1)+DA_CHO_AN_2+t.arg(2)+" #"+t.uid);
        }
        String fallback=subject+"-backup";
        if(t.has(3) && t.key(3).equals("du phong")) {
            data.put(fallback,t.uid);
            return t.write(DONG_Y_DU_PHONG+t.arg(1));
        }
        if(person!=null && !store.role(t.ws,person).isEmpty()) return DA_NHAN_DON+person;
        if(t.has(3) && t.key(3).equals("nhan")) {
            data.put(key,t.uid);
            return t.write(NHAN_DON+t.arg(1)+" "+t.date(t.arg(2)));
        }
        var backup=data.get(fallback);
        return CHUA_CO_NGUOI_NHAN+(backup!=null && !store.role(t.ws,backup).isEmpty()?DE_NGHI+backup:"");
    }

    private void available(Turn t,long who,Shift next,Shift skip) {
        check(!store.role(t.ws,who).isEmpty(),CHUA_THUOC_NHOM);
        for(Shift shift:t.board.shifts.values()) if(shift!=skip && shift.assigned.contains(who))
            check(!shift.start.isBefore(next.end) || !next.start.isBefore(shift.end),TRUNG_CA);
    }

    private String shift(Turn t) {
        var shifts=t.board.shifts;
        if(!t.has(1)) return lines(shifts.entrySet().stream().map(e->e.getKey()+" "+e.getValue().start
                +" → "+e.getValue().end+" "+e.getValue().assigned+"/"+e.getValue().capacity+CHO+e.getValue().queue).toList());
        if(t.has(3)) {
            check(t.admin,CAN_QUAN_TRI_VIEN_MO_CA);
            var shift=new Shift();
            shift.start=t.at(2);
            shift.end=shift.start.plusMinutes(t.num(3));
            shift.capacity=t.num(4);
            check(shift.start.isAfter(t.local(t.now)) && shifts.putIfAbsent(t.key(1),shift)==null,CA_TRUNG_TEN_HOAC_DA_QUA);
            return t.write(t.arg(1)+" "+shift.start+" → "+shift.end+" · "+shift.capacity+CHO_2);
        }
        var shift=need(shifts.get(t.key(1)));
        check(shift.start.isAfter(t.local(t.now)),CA_DA_BAT_DAU);
        advance(shift,t.now);
        if(t.key(2).equals("bo")) {
            check(shift.assigned.remove(t.uid) || shift.queue.remove(t.uid),CHUA_DANG_KY);
            shift.offerUntil=null;
            advance(shift,t.now);
            return t.write(BO_CA+t.arg(1)+offer(shift));
        }
        check(t.key(2).equals("nhan") && shift.assigned.size()<shift.capacity,CA_DA_DU_HOAC_LENH_KHONG_DUNG);
        check(shift.queue.isEmpty() || shift.queue.getFirst()==t.uid,DANG_GIU_CHO_CHO_HANG_CHO);
        available(t,t.uid,shift,null);
        shift.assigned.add(t.uid);
        shift.queue.remove(t.uid);
        shift.offerUntil=null;
        advance(shift,t.now);
        return t.write(NHAN_CA+t.arg(1)+" "+shift.assigned+offer(shift));
    }

    static void advance(Shift shift,Instant now) {
        if(shift.offerUntil!=null && !now.isBefore(shift.offerUntil)) {
            if(!shift.queue.isEmpty()) shift.queue.removeFirst();
            shift.offerUntil=null;
        }
        if(shift.offerUntil==null && !shift.queue.isEmpty() && shift.assigned.size()<shift.capacity)
            shift.offerUntil=now.plus(OFFER);
    }

    private String offer(Shift s) {
        return s.offerUntil==null?"":MOI_2+s.queue.getFirst()+TRONG_30_PHUT;
    }

    private String queue(Turn t) {
        var s=need(t.board.shifts.get(t.key(1)));
        check(s.start.isAfter(t.local(t.now)) && !s.assigned.contains(t.uid),CA_DA_QUA_HOAC_DA_NHAN);
        advance(s,t.now);
        if(s.queue.contains(t.uid)) return VI_TRI+(s.queue.indexOf(t.uid)+1)+offer(s);
        check(s.assigned.size()>=s.capacity || !s.queue.isEmpty(),CON_CHO_DUNG_MO_CA_TEN_NHAN);
        s.queue.add(t.uid);
        return t.write(XEP_HANG+t.arg(1)+VI_TRI_2+s.queue.size()+offer(s));
    }

    private String swap(Turn t) {
        boolean accept=t.key(1).equals("nhan");
        var item=accept?need(t.board.swaps.get(t.key(2))):new Swap(t.key(1),t.key(2),t.uid,Long.parseLong(t.arg(3)));
        var a=need(t.board.shifts.get(item.first()));
        var b=need(t.board.shifts.get(item.second()));
        check(item.actor()!=item.other() && a.assigned.contains(item.actor()) && b.assigned.contains(item.other())
                && a.start.isAfter(t.local(t.now)) && b.start.isAfter(t.local(t.now)),CA_KHONG_CON_HOP_LE);
        available(t,item.actor(),b,a);
        available(t,item.other(),a,b);
        if(accept) {
            check(item.other()==t.uid,CHI_NGUOI_DUOC_DE_NGHI_MOI_DONG);
            a.assigned.remove(item.actor());
            b.assigned.remove(item.other());
            a.assigned.add(item.other());
            b.assigned.add(item.actor());
            t.board.swaps.remove(item.first());
        } else t.board.swaps.put(item.first(),item);
        return t.write((accept?DONG_Y:DE_NGHI_2)+item.first()+" "+a.start+" #"+item.actor()
                +" ↔ "+item.second()+" "+b.start+" #"+item.other());
    }
}
