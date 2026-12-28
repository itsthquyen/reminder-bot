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
import static vn.botnhacviec.planner.constants.TeamsText.*;

@Component
class Teams {
    @org.springframework.beans.factory.annotation.Autowired
    private vn.botnhacviec.team.repository.impl.TaskHistory history;
    private final PlannerStore store;
    private final vn.botnhacviec.team.service.TeamService team;
    private final vn.botnhacviec.user.repository.AppUserRepository users;
    private final vn.botnhacviec.teampoll.service.TeamPollService polls;
    private final vn.botnhacviec.teamfund.service.TeamFundService funds;
    private final vn.botnhacviec.calendarfeed.service.CalendarFeedService calendar;
    private final vn.botnhacviec.team.service.TeamNotificationService notifier;

    Teams(PlannerStore store,vn.botnhacviec.team.service.TeamService team,
          vn.botnhacviec.user.repository.AppUserRepository users,vn.botnhacviec.teampoll.service.TeamPollService polls,
          vn.botnhacviec.teamfund.service.TeamFundService funds,vn.botnhacviec.calendarfeed.service.CalendarFeedService calendar,
          vn.botnhacviec.team.service.TeamNotificationService notifier) {
        this.store=store;
        this.team=team;
        this.users=users;
        this.polls=polls;
        this.funds=funds;
        this.calendar=calendar;
        this.notifier=notifier;
    }

    String handle(Turn t) {
        return switch(t.id) {
            case 111 -> decision(t);
            case 112 -> tasks(t);
            case 113 -> payment(t);
            case 114 -> share(t);
            case 115 -> progress(t);
            case 116 -> {
                check(t.privateChannel && (!t.group || t.admin),CAN_QUAN_TRI_VIEN_VA_CHAT_RIENG);
                if(t.group && t.key(1).startsWith("#"))
                    yield lines(history.read(t.ws,Long.parseLong(t.key(1).substring(1)),t.zone));
                yield lines(t.board.history.getOrDefault(t.key(1),List.of()));
            }
            case 117 -> device(t);
            default -> throw new Rejected(KHONG_CO_LENH_NHOM_NAY);
        };
    }

    private String decision(Turn t) {
        if(!t.has(2)) return need(t.board.minutes.get(t.key(1)));
        check(t.admin,CHI_QUAN_TRI_VIEN_DUOC_CHOT);
        var poll=need(polls.latest(t.ws).orElse(null));
        var options=poll.options();
        int index=t.key(1).length()==1?t.key(1).charAt(0)-'a':-1;
        check(index>=0 && index<options.size(),CHON_A_B_C_THEO_THU_TU);
        String msg=BINH_CHON+poll.poll().getId()+" · "+options.get(index).getTitle()+" · #"+t.uid+" · "+t.arg(2)
                +"\n"+lines(options.stream().map(o->o.getTitle()+" "+poll.votes(o)).toList());
        t.board.minutes.put(t.key(1),msg);
        return t.write(msg);
    }

    private String tasks(Turn t) {
        check(t.admin,CHI_QUAN_TRI_VIEN_DUOC_GIAO_VIEC);
        String decision=need(t.board.minutes.get(t.key(1)));
        var selected=new LinkedHashSet<String>();
        for(String item:t.arg(2).split(",")) {
            String[] p=item.strip().split(":");
            check(p.length==3 && !p[0].isBlank() && selected.add(item),KIEM_TRA_TUNG_DAU_VIEC);
            long uid=Long.parseLong(p[1]);
            check(!store.role(t.ws,uid).isEmpty(),NGUOI_NHAN_CHUA_THUOC_NHOM);
            var user=need(users.findById(uid).orElse(null));
            var deadline=t.instant(t.date(p[2]).atTime(17,0));
            check(deadline.isAfter(t.now),HAN_DA_QUA);
            t.actions.add(()->team.assign(t.workspace,t.ctx.user(),user,p[0],deadline));
        }
        check(!selected.isEmpty(),THIEU_VIEC);
        return t.write(decision+"\n"+lines(selected)+HAN_17H);
    }

    private String payment(Turn t) {
        var board=need(funds.open(t.ws).orElse(null));
        var fund=board.fund();
        boolean treasurer=Objects.equals(fund.getTreasurerId(),t.uid);
        if(t.key(1).equals("cap") || t.key(1).equals("thu")) {
            check(treasurer,CHI_THU_QUY_DUOC_DOI_NGUONG);
            long reviewer=Long.parseLong(t.arg(2));
            check(!store.role(t.ws,reviewer).isEmpty(),KHONG_CO_QUYEN_DUYET_QUY_NAY);
            if(t.key(1).equals("cap")) t.board.reviewers.add(reviewer);
            else t.board.reviewers.remove(reviewer);
            return t.write(t.arg(1)+" #"+reviewer);
        }
        if(t.key(1).equals("nguong")) {
            check(treasurer,CHI_THU_QUY_DUOC_DOI_NGUONG);
            t.board.threshold=money(t.arg(2));
            return t.write(NGUONG_HAI_NGUOI_DUYET+t.board.threshold,()->funds.change(fund,f->f.setApprovalLimit(t.board.threshold)));
        }
        var payments=t.board.payouts;
        var old=payments.get(t.key(1));
        check(old==null || !old.paid(),KHOAN_DA_CHI);
        if(!t.key(2).equals("duyet")) {
            check(t.admin || treasurer,CAN_QUAN_TRI_VIEN_HOAC_THU_QUY);
            var item=new Payment(fund.getId(),money(t.arg(2)),t.uid,new LinkedHashSet<>(),false);
            payments.put(t.key(1),item);
            return t.write(DE_NGHI_CHI+t.arg(1)+" "+item.amount()+DAT_LAI_LUOT_DUYET);
        }
        need(old);
        check((treasurer || t.admin || t.board.reviewers.contains(t.uid)) && old.fund()==fund.getId(),KHONG_CO_QUYEN_DUYET_QUY_NAY);
        old.votes().removeIf(uid->{
            var role=store.role(t.ws,uid);
            return role.isEmpty() || !(Set.of("OWNER","ADMIN").contains(role)
                    || t.board.reviewers.contains(uid) || Objects.equals(fund.getTreasurerId(),uid));
        });
        check(old.votes().add(t.uid),BAN_DA_DUYET);
        boolean paid=old.votes().size()>=(old.amount()>t.board.threshold?2:1);
        check(board.balance()>=old.amount(),KHONG_DU_QUY);
        if(paid) {
            payments.put(t.key(1),new Payment(old.fund(),old.amount(),old.author(),old.votes(),true));
            t.actions.add(()->funds.add(fund,vn.botnhacviec.teamfund.constants.FundEntryKind.EXPENSE,
                    vn.botnhacviec.teamfund.constants.FundEntryStatus.DONE,null,old.amount(),t.arg(1),t.today,t.uid));
        }
        return t.write(t.arg(1)+" "+old.amount()+DUYET+old.votes()+(paid?TRU_QUY:CHO_THEM));
    }

    private String share(Turn t) {
        check(t.privateChannel,CHIA_SE_TRONG_CHAT_RIENG);
        var lists=t.board.lists;
        String key=t.key(1);
        if(!t.has(2)) {
            var list=need(lists.get(key));
            var expiry=list.readers().get(t.uid);
            check(t.admin || expiry!=null && !expiry.isBefore(t.today),CHUA_DUOC_CHIA_SE_HOAC_DA_HET);
            return list.content();
        }
        check(t.admin,CHI_QUAN_TRI_VIEN_DUOC_CAP_QUYEN);
        long uid=Long.parseLong(t.arg(2));
        var list=lists.get(key);
        if(t.key(3).equals("huy")) {
            need(need(list).readers().remove(uid));
            return t.write(THU_QUYEN+uid+" "+key);
        }
        check(!store.role(t.ws,uid).isEmpty(),CHUA_THUOC_NHOM);
        var expiry=t.date(t.arg(3));
        check(!expiry.isBefore(t.today),HAN_DA_QUA);
        if(list==null) {
            list=new Share(t.arg(4),new LinkedHashMap<>());
            lists.put(key,list);
        }
        list.readers().put(uid,expiry);
        return t.write("Cho #"+uid+" xem "+key+DEN_HET+expiry+" · "+list.content());
    }

    private String progress(Turn t) {
        check(t.privateChannel && t.admin,XEM_TRUOC_TRONG_CHAT_RIENG_CUA_QUAN);
        var p=team.progress(t.ws);
        String text=TIEN_DO_DANG_LAM+p.open().size()+QUA_HAN+p.overdue()+VUA_XONG+p.recentlyDone().size();
        if(t.has(1) && t.key(1).equals("gui")) return t.write(text,()->{
            check(notifier.sendToGroup(t.ws,vn.botnhacviec.channel.OutgoingMessage.of(text)),GUI_KHONG_THANH_CONG);
        });
        return text;
    }

    private String device(Turn t) {
        if(!t.has(1)) return lines(t.board.links);
        String name=t.key(2);
        if(t.key(1).equals("ngat")) {
            check(t.board.links.remove(name),KHONG_CO_THIET_BI_NAY);
            return t.write(NGAT+t.arg(2)+BAN_DA_TAI_CO_THE_VAN_CON,()->store.device(t.uid,name,null));
        }
        check(t.key(1).equals("them") && t.board.links.add(name),TEN_THIET_BI_TRUNG_HOAC_LENH_SAI);
        return t.write(TAO_LIEN_KET+t.arg(2)+AI_CO_LIEN_KET_DEU_CO_THE,()->{
            var feed=calendar.open(t.uid);
            byte[] bytes=new byte[vn.botnhacviec.calendarfeed.constants.CalendarFeedConstants.TOKEN_BYTES];
            new java.security.SecureRandom().nextBytes(bytes);
            var token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            store.device(t.uid,name,token);
            t.result="\n"+calendar.link(feed).replace(feed.getToken(),token);
        });
    }
}
