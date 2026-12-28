package vn.botnhacviec.planner.service.impl;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.planner.constants.PlannerActions;
import vn.botnhacviec.planner.constants.PlannerAsk;
import vn.botnhacviec.planner.domain.PlannerForm;
import vn.botnhacviec.planner.dto.*;
import vn.botnhacviec.planner.repository.impl.PlannerStore;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.domain.Workspace;

import java.time.Duration;
import java.util.*;
import static vn.botnhacviec.language.utils.ChatLanguage.fold;
import static vn.botnhacviec.planner.constants.SpokenPatterns.*;

@Component
class SpokenTurns {
    private static final Duration TTL=Duration.ofMinutes(10);
    private static final String KIND="spoken";
    private final SpokenModel model;
    private final PlannerStore store;
    private final TimeProvider clock;
    private final Answers answers;
    private final Choices choices;

    SpokenTurns(SpokenModel model,PlannerStore store,TimeProvider clock,Answers answers,Choices choices) {
        this.model=model;
        this.store=store;
        this.clock=clock;
        this.answers=answers;
        this.choices=choices;
    }

    record Session(UserContext user,Workspace group,String chat) {
        long account() {return user.account().getId();}
        long here() {return group==null?user.personal().getId():group.getId();}
    }
    record Memory(long user,String chat,String key,long scope,Map<Integer,String> fields,String code,boolean askGroup) {}
    record Request(PlannerAction action,Map<Integer,String> fields,long scope,String namedGroup) {}

    Memory previous(Session p) {
        return store.kept(p.account(),p.here(),KIND,clock.now(),Memory.class)
                .filter(m->m.user()==p.user().user().getId() && m.chat().equals(p.chat())).orElse(null);
    }

    @Transactional
    public void remember(Session p,String key,long scope,Map<Integer,String> fields,String code,boolean askGroup) {
        store.keep(p.account(),p.here(),KIND,clock.now().plus(TTL),
                new Memory(p.user().user().getId(),p.chat(),key,scope,fields,code,askGroup));
    }

    @Transactional
    public void clear(Session p) { store.forget(p.account(),p.here(),KIND); }

    Request parse(Session p,String text,Memory previous) {
        String name=null;
        var addressed=ADDRESS.matcher(text);
        if(p.group()==null && addressed.matches()) {
            name=addressed.group(1).strip();
            text=addressed.group(2);
        }
        String prior=previous==null || name!=null || previous.askGroup()?null:previous.key();
        boolean appointment="hen".equals(prior) || "henDem".equals(prior);
        if(appointment) {
            var changed=followAppointment(previous,text);
            if(changed!=null) return changed;
        }
        var match=model.parse(text,appointment?"hen":prior);
        if(match==null) {
            if(previous!=null && previous.askGroup() && !CANCEL.matcher(fold(text)).matches() && text.length()<100)
                return new Request(PlannerActions.find(previous.key()).orElseThrow(),previous.fields(),0,text);
            return null;
        }
        var fields=new HashMap<Integer,String>();
        if(match.continuation()) fields.putAll(previous.fields());
        fields.putAll(match.values());
        var action=match.action();
        if(match.continuation() && appointment && fields.containsKey(4)) action=PlannerActions.find("henDem").orElseThrow();
        return new Request(action,fields,match.continuation()?previous.scope():0,name);
    }

    private Request followAppointment(Memory previous,String text) {
        var fields=new HashMap<>(previous.fields());
        String before="68|"+fields.get(1)+" "+fields.get(2)+"|"+fields.get(3)+"|"+fields.get(0);
        var changed=vn.botnhacviec.planner.constants.Commands.follow(before,fold(text));
        if(changed==null) return null;
        String[] parts=changed.split(vn.botnhacviec.planner.constants.Commands.SPLIT);
        fields.put(2,parts[1].substring(fields.get(1).length()+1));
        fields.put(3,parts[2]);
        if(parts.length==5) fields.put(4,parts[4]);
        return new Request(PlannerActions.find(fields.containsKey(4)?"henDem":"hen").orElseThrow(),fields,previous.scope(),null);
    }

    /** Keep raw spans for later validation against the current user's actual choices. */
    PlannerForm begin(Session p,Request request,long scope) {
        return new PlannerForm(Turn.code(),request.action().key(),scope,p.user().user().getId(),p.chat(),
                List.of(),List.of(),request.fields());
    }

    PlannerForm combined(PlannerForm form,PlannerAction action,String said) {
        if(form.seeds()==null) return null;
        var fields=action.fields();
        var ask=fields.get(form.values().size()).ask();
        if(ask!=PlannerAsk.DAY && ask!=PlannerAsk.TIME) return null;
        var when=WHEN.matcher(said);
        boolean reverse=!when.matches();
        if(reverse) when=WHEN_REVERSED.matcher(said);
        if(!when.matches()) return null;
        var spans=new HashMap<>(form.seeds());
        for(int i=0;i<form.values().size();i++) spans.put(i,form.values().get(i));
        int day=-1,hour=-1;
        for(int i=0;i<fields.size();i++) switch(fields.get(i).ask()) {
            case DAY -> day=i;
            case TIME -> hour=i;
            case MINUTES -> { if(when.group(3)!=null) spans.put(i,when.group(3)); }
            default -> { }
        }
        if(day<0 || hour<0) return null;
        spans.put(day,when.group(reverse?2:1));
        spans.put(hour,when.group(reverse?1:2));
        return new PlannerForm(Turn.code(),form.action(),form.scope(),form.user(),form.chat(),List.of(),List.of(),spans);
    }

    PlannerForm supply(Turn t,PlannerAction action,PlannerForm form) {
        while(form.values().size()<action.fields().size()) {
            int i=form.values().size();
            var field=action.fields().get(i);
            String raw=form.seeds().get(i);
            if(raw==null && !field.optional()) break;
            String value=raw==null?"":resolve(t,field,raw,form.values());
            if(value==null) break;
            form=form.answered(value);
        }
        return form;
    }

    String resolve(Turn t,PlannerField field,String raw,List<String> prior) {
        var input=fold(raw);
        if(field.ask().pick) {
            var options=choices.list(field.ask(),t,prior);
            var exact=options.stream().filter(o->fold(o.value()).equals(input) || fold(o.label()).equals(input)).toList();
            if(exact.size()==1) return exact.getFirst().value();
            var hits=options.stream().filter(o->fold(o.label()).contains(input)).toList();
            return hits.size()==1?hits.getFirst().value():null;
        }
        if(field.ask()==PlannerAsk.CHOICE) return field.quick().stream()
                .filter(o->fold(o.label()).equals(input) || fold(o.value()).equals(input))
                .map(PlannerOption::value).findFirst().orElse(null);
        return answers.read(field.ask(),raw,t);
    }

    static Map<Integer,String> reusable(PlannerForm form) {
        var raw=new HashMap<Integer,String>();
        for(int i=0;i<form.values().size();i++) {
            var value=form.values().get(i);
            if(!value.isEmpty()) raw.put(i,value);
        }
        return raw;
    }
}
