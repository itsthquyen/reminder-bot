package vn.botnhacviec.planner.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.planner.constants.Commands;
import vn.botnhacviec.planner.constants.PlannerActions;
import vn.botnhacviec.planner.constants.PlannerAsk;
import vn.botnhacviec.planner.constants.PlannerFeature;
import vn.botnhacviec.planner.constants.PlannerLimits;
import vn.botnhacviec.planner.domain.PlannerForm;
import vn.botnhacviec.planner.domain.SpokenMemory;
import vn.botnhacviec.planner.domain.Turn;
import vn.botnhacviec.planner.dto.PlannerAction;
import vn.botnhacviec.planner.dto.PlannerField;
import vn.botnhacviec.planner.dto.PlannerOption;
import vn.botnhacviec.planner.dto.SpokenRequest;
import vn.botnhacviec.planner.dto.SpokenSession;
import vn.botnhacviec.planner.repository.PlannerBoardRepository;
import vn.botnhacviec.planner.service.PlannerAnswerService;
import vn.botnhacviec.planner.service.PlannerChoiceService;
import vn.botnhacviec.planner.service.SpokenCommandService;
import vn.botnhacviec.planner.service.SpokenTurnService;
import vn.botnhacviec.planner.utils.CommandReader;
import vn.botnhacviec.planner.utils.PlannerInput;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static vn.botnhacviec.language.utils.ChatLanguage.fold;
import static vn.botnhacviec.planner.constants.SpokenPatterns.*;

@Service
public class SpokenTurnServiceImpl implements SpokenTurnService {
    /** Thứ tự các ô của lệnh đặt hẹn trong {@link PlannerActions}. */
    private static final int TITLE=0,DAY=1,TIME=2,LENGTH=3,BUFFER=4;
    private static final Duration TTL=Duration.ofMinutes(10);
    private static final String KIND="spoken";
    private final SpokenCommandService model;
    private final PlannerBoardRepository store;
    private final TimeProvider clock;
    private final PlannerAnswerService answers;
    private final PlannerChoiceService choices;

    public SpokenTurnServiceImpl(SpokenCommandService model,PlannerBoardRepository store,TimeProvider clock,PlannerAnswerService answers,
            PlannerChoiceService choices) {
        this.model=model;
        this.store=store;
        this.clock=clock;
        this.answers=answers;
        this.choices=choices;
    }

    @Override
    public SpokenMemory previous(SpokenSession p) {
        return store.kept(p.account(),p.here(),KIND,clock.now(),SpokenMemory.class)
                .filter(m->m.user()==p.user().user().getId() && m.chat().equals(p.chat())).orElse(null);
    }

    @Override
    @Transactional
    public void remember(SpokenSession p,String key,long scope,Map<Integer,String> fields,String code,boolean askGroup) {
        store.keep(p.account(),p.here(),KIND,clock.now().plus(TTL),
                new SpokenMemory(p.user().user().getId(),p.chat(),key,scope,fields,code,askGroup));
    }

    @Override
    @Transactional
    public void clear(SpokenSession p) { store.forget(p.account(),p.here(),KIND); }

    @Override
    public SpokenRequest parse(SpokenSession p,String text,SpokenMemory previous) {
        String name=null;
        var addressed=ADDRESS.matcher(text);
        if(p.group()==null && addressed.matches()) {
            name=addressed.group(1).strip();
            text=addressed.group(2);
        }
        String prior=previous==null || name!=null || previous.askGroup()?null:previous.key();
        boolean appointment=PlannerActions.NEW_APPOINTMENT.equals(prior) || PlannerActions.APPOINTMENT_WITH_BUFFER.equals(prior);
        if(appointment) {
            var changed=followAppointment(previous,text);
            if(changed!=null) return changed;
        }
        var match=model.parse(text,appointment?PlannerActions.NEW_APPOINTMENT:prior);
        if(match==null) {
            if(previous!=null && previous.askGroup() && !CANCEL.matcher(fold(text)).matches() && text.length()<PlannerLimits.MAX_GROUP_NAME)
                return new SpokenRequest(PlannerActions.find(previous.key()).orElseThrow(),previous.fields(),0,text);
            return null;
        }
        var fields=new HashMap<Integer,String>();
        if(match.continuation()) fields.putAll(previous.fields());
        fields.putAll(match.values());
        var action=match.action();
        if(match.continuation() && appointment && fields.containsKey(BUFFER)) action=PlannerActions.find(PlannerActions.APPOINTMENT_WITH_BUFFER).orElseThrow();
        return new SpokenRequest(action,fields,match.continuation()?previous.scope():0,name);
    }

    private SpokenRequest followAppointment(SpokenMemory previous,String text) {
        var fields=new HashMap<>(previous.fields());
        String before=PlannerFeature.APPOINTMENT+Commands.SEPARATOR+fields.get(DAY)+" "+fields.get(TIME)+Commands.SEPARATOR+fields.get(
                LENGTH)+Commands.SEPARATOR+fields.get(TITLE);
        var changed=CommandReader.follow(before,fold(text));
        if(changed==null) return null;
        String[] parts=changed.split(Commands.SPLIT);
        fields.put(TIME,parts[1].substring(fields.get(DAY).length()+1));
        fields.put(LENGTH,parts[2]);
        if(parts.length>BUFFER) fields.put(BUFFER,parts[BUFFER]);
        return new SpokenRequest(PlannerActions.find(fields.containsKey(
                BUFFER)?PlannerActions.APPOINTMENT_WITH_BUFFER:PlannerActions.NEW_APPOINTMENT).orElseThrow(),fields,previous.scope(),null);
    }

    @Override
    public PlannerForm begin(SpokenSession p,SpokenRequest request,long scope) {
        return new PlannerForm(PlannerInput.code(),request.action().key(),scope,p.user().user().getId(),p.chat(),
                List.of(),List.of(),request.fields());
    }

    @Override
    public PlannerForm combined(PlannerForm form,PlannerAction action,String said) {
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
        return new PlannerForm(PlannerInput.code(),form.action(),form.scope(),form.user(),form.chat(),List.of(),List.of(),spans);
    }

    @Override
    public PlannerForm supply(Turn t,PlannerAction action,PlannerForm form) {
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

    @Override
    public String resolve(Turn t,PlannerField field,String raw,List<String> prior) {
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
}
