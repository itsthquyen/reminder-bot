package vn.botnhacviec.planner.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.planner.dto.PlannerNext;
import vn.botnhacviec.planner.service.PlannerFormService;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.planner.constants.PlannerActions;
import vn.botnhacviec.planner.constants.PlannerAsk;
import vn.botnhacviec.planner.constants.SpokenPatterns;
import vn.botnhacviec.planner.domain.PlannerForm;
import vn.botnhacviec.planner.dto.PlannerField;
import vn.botnhacviec.planner.dto.PlannerOption;
import vn.botnhacviec.planner.dto.PlannerOutcome.State;
import vn.botnhacviec.planner.dto.PlannerOutcome;
import vn.botnhacviec.planner.dto.SpokenSession;
import vn.botnhacviec.planner.repository.PlannerBoardRepository;
import vn.botnhacviec.planner.service.PlannerAnswerService;
import vn.botnhacviec.planner.service.PlannerChoiceService;
import vn.botnhacviec.planner.service.PlannerService;
import vn.botnhacviec.planner.service.PlannerSessionService;
import vn.botnhacviec.planner.service.SpokenTurnService;
import vn.botnhacviec.planner.utils.PlannerScreens;
import java.time.Duration;
import java.util.List;
import java.util.regex.Matcher;
import static vn.botnhacviec.language.utils.ChatLanguage.fold;
import static vn.botnhacviec.planner.constants.PlannerServiceImplText.KHONG_CO_QUYEN_NHOM;
import static vn.botnhacviec.planner.constants.PlannerServiceImplText.LENH;
import static vn.botnhacviec.planner.constants.PlannerTalkPatterns.*;
import static vn.botnhacviec.planner.constants.PlannerTalkText.*;
import static vn.botnhacviec.planner.utils.PlannerInput.check;

@Service
public class PlannerFormServiceImpl implements PlannerFormService {

    private final PlannerSessionService sessions;
    private final SpokenTurnService spoken;
    private final PlannerService planner;
    private final PlannerBoardRepository store;
    private final PlannerAnswerService answers;
    private final PlannerChoiceService choices;
    private final TimeProvider clock;
    private final TransactionTemplate tx;

    public PlannerFormServiceImpl(PlannerSessionService sessions, SpokenTurnService spoken, PlannerService planner,
            PlannerBoardRepository store, PlannerAnswerService answers, PlannerChoiceService choices, TimeProvider clock,
            TransactionTemplate tx) {
        this.sessions = sessions;
        this.spoken = spoken;
        this.planner = planner;
        this.store = store;
        this.answers = answers;
        this.choices = choices;
        this.clock = clock;
        this.tx = tx;
    }

    private static final Duration TTL = Duration.ofMinutes(10);

    private static final String KIND = "form";

    private static final int SHOWN = 6;

    @Override
    public PlannerOutcome run(SpokenSession place, long scope, String command) {
        String scoped = scope == 0 ? command : "@" + scope + " " + command;
        return planner.run(place.user(), place.group(), place.chat(), place.group() == null ? LENH + scoped : scoped);
    }

    @Override
    public PlannerNext answer(SpokenSession place, PlannerForm form, String said) {
        var field = PlannerActions.find(form.action()).orElseThrow().fields().get(form.values().size());
        String folded = fold(said);
        if (STOP_WORDS.matcher(folded).matches() || SpokenPatterns.CANCEL.matcher(folded).matches() || SpokenPatterns.STOP.matcher(folded).matches()) {
            sessions.leave(place.user(), place.group());
            return PlannerNext.show(PlannerScreens.note(STOPPED));
        }
        var combined=spoken.combined(form,PlannerActions.find(form.action()).orElseThrow(),folded);
        if(combined!=null) return advance(place,combined);
        if (field.optional() && SKIP_WORDS.matcher(folded).matches()) return advance(place, form.answered(""));
        int index=SpokenPatterns.ordinal(folded,form.options().size());
        if(index>=0 && index<form.options().size()) {
            String value=form.options().get(index).value();
            if(field.ask().pick) return pick(place,form,field,fold(value));
            return advance(place,form.answered(value));
        }
        if (field.ask().pick) return pick(place, form, field, folded);
        if(form.seeds()!=null && field.ask()==PlannerAsk.CHOICE) {
            var selected=tx.execute(status->spoken.resolve(sessions.turn(place,form.scope()),field,said,form.values()));
            return selected==null?again(place,form,field):advance(place,form.answered(selected));
        }
        var tapped = form.options().stream().filter(o -> fold(o.label()).equals(folded)).findFirst();
        String value = tapped.map(PlannerOption::value)
                .orElseGet(() -> tx.execute(status -> answers.read(field.ask(), said, sessions.turn(place, form.scope()))));
        return value == null ? again(place, form, field) : advance(place, form.answered(value));
    }

    /** Gõ vài chữ trong tên: trúng một mục thì chọn luôn, trúng nhiều thì chỉ hiện các mục đó. */
    private PlannerNext pick(SpokenSession place, PlannerForm form, PlannerField field, String folded) {
        List<PlannerOption> all = tx.execute(status -> choices.list(field.ask(), sessions.turn(place, form.scope()), form.values()));
        var exact = all.stream().filter(o -> fold(o.value()).equals(folded)).toList();
        var hits = exact.size() == 1 ? exact : all.stream().filter(o -> fold(o.label()).contains(folded)).toList();
        if (hits.isEmpty()) return again(place, form, field);
        return hits.size() == 1 ? advance(place, form.answered(hits.getFirst().value())) : show(place, form.showing(hits.stream().limit(SHOWN).toList()));
    }

    private PlannerNext again(SpokenSession place, PlannerForm form, PlannerField field) {
        var step = show(place, form).screen();
        return PlannerNext.show(new OutgoingMessage(field.ask().problem + "\n\n" + step.text(), step.buttons()));
    }

    @Override
    public PlannerNext advance(SpokenSession place, PlannerForm original) {
        var action = PlannerActions.find(original.action()).orElseThrow();
        var form=original.seeds()==null?original:tx.execute(status->{
            var t=sessions.turn(place,original.scope());
            check(action.access().allows(t.group,t.privateChannel,t.admin),KHONG_CO_QUYEN_NHOM);
            return spoken.supply(t,action,original);
        });
        if (form.values().size() == action.fields().size()) {
            sessions.leave(place.user(), place.group());
            String command=fill(action.command(),form.values());
            if(form.seeds()==null) return new PlannerNext(null, command, action, form.scope());
            var outcome=run(place,form.scope(),command);
            var response=PlannerScreens.outcome(outcome,action,form.scope());
            if(outcome.state()==State.PREVIEW || outcome.state()==State.SHOWN) {
                spoken.remember(place,action.key(),form.scope(),form.reusable(),outcome.code(),false);
                if(outcome.state()==State.PREVIEW)
                    response=new OutgoingMessage(response.text()+SpokenPatterns.CONFIRM_HINT,response.buttons());
            }
            return PlannerNext.show(response);
        }
        var field = action.fields().get(form.values().size());
        List<PlannerOption> options = tx.execute(status -> {
            var t = sessions.turn(place, form.scope());
            check(action.access().allows(t.group, t.privateChannel, t.admin), KHONG_CO_QUYEN_NHOM);
            return field.ask().pick ? choices.list(field.ask(), t, form.values()) : answers.quick(field, t);
        });
        check(!field.ask().pick || !options.isEmpty(), NOTHING_TO_PICK.formatted(field.question()));
        return show(place, form.showing(options.stream().limit(SHOWN).toList()));
    }

    @Override
    public PlannerNext show(SpokenSession place, PlannerForm form) {
        tx.executeWithoutResult(status -> store.keep(place.account(), place.here(), KIND, clock.now().plus(TTL), form));
        return PlannerNext.show(PlannerScreens.step(PlannerActions.find(form.action()).orElseThrow(), form, place.group() != null));
    }

    private static String fill(String command, List<String> values) {
        return PLACEHOLDER.matcher(command).replaceAll(m -> Matcher.quoteReplacement(values.get(Integer.parseInt(m.group(1)))));
    }
}
