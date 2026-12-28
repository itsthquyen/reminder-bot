package vn.botnhacviec.planner.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.constants.TimeUnits;
import vn.botnhacviec.planner.constants.PlannerFeature;
import vn.botnhacviec.planner.constants.PlannerLimits;
import vn.botnhacviec.planner.constants.PlannerWords;
import vn.botnhacviec.planner.domain.Board.Job;
import vn.botnhacviec.planner.domain.Board;
import vn.botnhacviec.planner.domain.PlannerRejectedException;
import vn.botnhacviec.planner.domain.Turn;
import vn.botnhacviec.planner.service.AgendaPlannerService;
import vn.botnhacviec.planner.service.ProjectPlannerService;

import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import static vn.botnhacviec.language.utils.ChatLanguage.fold;
import static vn.botnhacviec.planner.constants.ProjectsText.*;
import static vn.botnhacviec.planner.utils.PlannerInput.*;

@Service
public class ProjectPlannerServiceImpl implements ProjectPlannerService {
    private final AgendaPlannerService agenda;
    public ProjectPlannerServiceImpl(AgendaPlannerService agenda) { this.agenda=agenda; }

    @Override
    public String handle(Turn t) {
        var jobs=t.board.jobs;
        return switch(t.id) {
            case PlannerFeature.JOBS -> inbox(t);
            case PlannerFeature.SPARE_TIME -> {
                int max=t.num(1);
                yield lines(jobs.values().stream().filter(j->available(t,j) && j.estimate<=max)
                        .sorted(Comparator.comparingInt((Job j)->j.estimate==0?PlannerLimits.NO_ESTIMATE_RANK:j.priority).thenComparingInt(j->j.estimate))
                        .map(this::show).toList());
            }
            case PlannerFeature.SPLIT_SESSIONS -> split(t);
            case PlannerFeature.DEPENDENCY -> {
                Job job=need(jobs.get(t.key(1)));
                for(Job parent=need(jobs.get(t.key(2)));parent!=null;parent=jobs.get(parent.after))
                    check(parent!=job,KHONG_THE_TAO_VONG_PHU_THUOC);
                job.after=t.key(2);
                yield t.write(job.name+" sau "+job.after);
            }
            case PlannerFeature.TEMPLATE -> template(t);
            case PlannerFeature.BACKWARD_PLAN -> backwards(t);
            case PlannerFeature.WAIT_FOR -> waitFor(t);
            case PlannerFeature.FOCUS_TIMER -> timer(t);
            case PlannerFeature.OVERRUN -> {
                int factor=t.has(1)?t.num(1):2;
                yield lines(jobs.values().stream().filter(j->j.estimate>0 && j.seconds>=j.estimate*TimeUnits.SECONDS_PER_MINUTE*factor)
                        .map(this::show).toList());
            }
            case PlannerFeature.WORKLOAD -> load(t);
            default -> throw new PlannerRejectedException(KHONG_CO_THAO_TAC_NAY);
        };
    }

    private boolean available(Turn t,Job j) {
        return !j.done && j.waiting.isEmpty() && (j.after.isEmpty() || need(t.board.jobs.get(j.after)).done);
    }

    private String show(Job j) {
        return j.name+" · "+(j.estimate==0?CHUA_UOC_LUONG:j.estimate+PHUT)+THUC_TE+j.seconds/TimeUnits.SECONDS_PER_MINUTE+PHUT
                +(j.due==null?"":" · "+j.due)+(j.done?" ✓":"")+(j.waiting.isEmpty()?"":CHO+j.waiting)
                +(j.after.isEmpty()?"":" · sau "+j.after);
    }

    private Job add(Turn t,String label) {
        var j=new Job();
        j.name=label.strip();
        check(!j.name.isEmpty() && t.board.jobs.putIfAbsent(fold(label),j)==null,TEN_VIEC_TRONG_HOAC_TRUNG);
        return j;
    }

    private String inbox(Turn t) {
        if(!t.has(1)) return lines(t.board.jobs.values().stream().map(this::show).toList());
        if(t.key(1).equals(PlannerWords.XONG)) {
            Job j=need(t.board.jobs.get(t.key(2)));
            check(available(t,j),VIEC_CHUA_MO_HOAC_DA_XONG);
            j.done=true;
            return t.write(HOAN_THANH+j.name);
        }
        var j=add(t,t.arg(1));
        if(t.has(2)) j.estimate=t.num(2);
        if(t.has(3)) j.priority=t.num(3);
        check(j.priority<=PlannerLimits.LOWEST_PRIORITY,UU_TIEN_TU_1_DEN_3);
        if(t.has(4)) j.due=t.date(t.arg(4));
        if(t.has(5)) j.project=t.key(5);
        return t.write(show(j)+UU_TIEN+j.priority+" "+j.project);
    }

    private String split(Turn t) {
        int total=t.num(2),count=t.num(3);
        check(count<=PlannerLimits.MAX_SESSIONS && total>=count,CHON_TOI_DA_30_BUOI_MOI_BUOI);
        var plan=new ArrayList<String>();
        for(var gap:agenda.gaps(t,t.today,t.date(t.arg(4)))) {
            var a=gap.start();
            while(plan.size()<count) {
                int n=total/count+(plan.size()<total%count?1:0);
                if(a.plusMinutes(n).isAfter(gap.end())) break;
                agenda.create(t,t.arg(1)+" "+(plan.size()+1),a,n,0,null);
                plan.add(a+" · "+n+PHUT);
                a=a.plusMinutes(n);
            }
        }
        String result=t.arg(1)+"\n"+lines(plan)+NCHUA_XEP+(count-plan.size())+BUOI;
        return plan.isEmpty()?result:t.write(result);
    }

    private String template(Turn t) {
        if(t.key(1).equals(PlannerWords.LUU)) {
            List<Job> items=t.board.jobs.values().stream().filter(j->j.project.equals(t.key(2))).toList();
            check(!items.isEmpty(),DU_AN_TRONG);
            t.board.templates.put(t.key(2),items);
            return t.write(LUU_MAU+t.key(2)+" · "+items.size()+BUOC);
        }
        check(t.key(1).equals(PlannerWords.TAO),DUNG_LUU_HOAC_TAO);
        var items=need(t.board.templates.get(t.key(2)));
        var first=items.stream().map(j->j.due).filter(Objects::nonNull).min(LocalDate::compareTo).orElse(t.today);
        var start=t.date(t.arg(4));
        var result=new ArrayList<String>();
        for(Job old:items) {
            Job j=add(t,t.arg(3)+" "+old.name);
            j.project=t.key(3);
            j.estimate=old.estimate;
            j.priority=old.priority;
            if(old.due!=null) j.due=start.plusDays(old.due.toEpochDay()-first.toEpochDay());
            if(items.stream().anyMatch(k->fold(k.name).equals(old.after))) j.after=j.project+" "+old.after;
            result.add(show(j));
        }
        return t.write(lines(result));
    }

    private String backwards(Turn t) {
        Job end=add(t,t.arg(1));
        end.due=t.date(t.arg(2));
        end.project=t.key(1);
        var list=new ArrayList<Job>();
        list.add(end);
        for(String step:t.arg(3).split(",")) {
            String[] parts=step.split(":");
            check(parts.length==2,CAN_TEN_BUOC_VA_SO_NGAY);
            Job j=add(t,parts[0]);
            j.project=end.project;
            j.due=end.due.minusDays(positive(parts[1]));
            list.add(j);
        }
        list.sort(Comparator.comparing(j->j.due));
        return t.write(lines(list.stream().map(j->show(j)+(j.due.isBefore(t.today)?DA_QUA:"")).toList()));
    }

    private String waitFor(Turn t) {
        var j=need(t.board.jobs.get(t.key(1)));
        check(!j.done,VIEC_DA_XONG);
        agenda.clearWaiting(t,j);
        if(t.key(2).equals(PlannerWords.XONG)) {
            j.waiting="";
            return t.write(DA_NHAN_PHAN_HOI+j.name);
        }
        j.waiting=t.arg(2);
        j.due=t.date(t.arg(3));
        agenda.create(t,CHO_PHAN_HOI+j.name,j.due.atTime(PlannerLimits.FOLLOW_UP_TIME),1,0,j);
        return t.write(show(j));
    }

    private String timer(Turn t) {
        var timer=t.board.timer;
        if(timer==null) {
            var j=need(t.board.jobs.get(t.key(1)));
            check(available(t,j) && t.num(2)<=PlannerLimits.MAX_FOCUS_MINUTES,VIEC_CHUA_MO_HOAC_THOI_LUONG_QUA);
            t.board.timer=new Board.Timer(t.key(1),t.now,0,t.num(2));
            return t.write(BAT_DAU+j.name+" · "+t.num(2)+PHUT);
        }
        long elapsed=timer.elapsed()+(timer.start()==null?0:Duration.between(timer.start(),t.now).getSeconds());
        long actual=Math.clamp(elapsed,0L,timer.minutes()*TimeUnits.SECONDS_PER_MINUTE);
        switch(t.key(1)) {
            case PlannerWords.DUNG -> t.board.timer=new Board.Timer(timer.job(),null,actual,timer.minutes());
            case PlannerWords.TIEP -> t.board.timer=new Board.Timer(timer.job(),t.now,actual,timer.minutes());
            case PlannerWords.XONG -> {
                need(t.board.jobs.get(timer.job())).seconds+=actual;
                t.board.timer=null;
            }
            default -> { return timer.job()+" · "+actual+GIAY; }
        }
        return t.write(timer.job()+" · "+t.arg(1));
    }

    private String load(Turn t) {
        var end=t.date(t.arg(1));
        var gaps=agenda.gaps(t,t.today,end);
        var out=new ArrayList<String>();
        long minutes=0;
        for(Job j:t.board.jobs.values().stream().filter(j->!j.done && j.due!=null && !j.due.isAfter(end))
                .sorted(Comparator.comparing(j->j.due)).toList()) {
            if(!available(t,j) || j.estimate==0) out.add(j.name+BI_CHAN_HOAC_CHUA_UOC_LUONG);
            if(!available(t,j)) continue;
            minutes+=Math.max(0,j.estimate-j.seconds/TimeUnits.SECONDS_PER_MINUTE);
            long free=gaps.stream().filter(g->!g.start().toLocalDate().isAfter(j.due))
                    .mapToLong(g->Duration.between(g.start(),g.end()).toMinutes()).sum();
            out.add(j.due+CAN+minutes+TRONG+free+THIEU+Math.max(0,minutes-free)+PHUT);
        }
        return lines(out);
    }
}
