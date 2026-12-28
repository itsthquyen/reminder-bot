package vn.botnhacviec.planner.service.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.planner.constants.Commands;
import vn.botnhacviec.planner.constants.PlannerActions;
import vn.botnhacviec.planner.constants.PlannerArea;
import vn.botnhacviec.planner.constants.PlannerAsk;
import vn.botnhacviec.planner.constants.PlannerButton;
import vn.botnhacviec.planner.constants.PlannerWords;
import vn.botnhacviec.planner.constants.SpokenPatterns;
import vn.botnhacviec.planner.domain.PlannerForm;
import vn.botnhacviec.planner.domain.PlannerRejectedException;
import vn.botnhacviec.planner.dto.PlannerAction;
import vn.botnhacviec.planner.dto.PlannerField;
import vn.botnhacviec.planner.dto.PlannerOption;
import vn.botnhacviec.planner.dto.PlannerOutcome.State;
import vn.botnhacviec.planner.dto.PlannerOutcome;
import vn.botnhacviec.planner.dto.PlannerScreen;
import vn.botnhacviec.planner.dto.SpokenRequest;
import vn.botnhacviec.planner.dto.SpokenSession;
import vn.botnhacviec.planner.repository.PlannerBoardRepository;
import vn.botnhacviec.planner.service.PlannerAnswerService;
import vn.botnhacviec.planner.service.PlannerChoiceService;
import vn.botnhacviec.planner.service.PlannerService;
import vn.botnhacviec.planner.service.PlannerSessionService;
import vn.botnhacviec.planner.service.PlannerTalkService;
import vn.botnhacviec.planner.service.SpokenTurnService;
import vn.botnhacviec.planner.utils.CommandReader;
import vn.botnhacviec.planner.utils.PlannerInput;
import vn.botnhacviec.planner.utils.PlannerScreens;
import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.dto.UserContext;

import java.time.Duration;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.regex.Matcher;

import static vn.botnhacviec.language.utils.ChatLanguage.fold;
import static vn.botnhacviec.planner.constants.PlannerServiceImplText.KHONG_CO_QUYEN_NHOM;
import static vn.botnhacviec.planner.constants.PlannerServiceImplText.LENH;
import static vn.botnhacviec.planner.constants.PlannerServiceImplText.LUU;
import static vn.botnhacviec.planner.constants.PlannerTalkPatterns.*;
import static vn.botnhacviec.planner.constants.PlannerTalkText.*;
import static vn.botnhacviec.planner.utils.PlannerInput.check;

@Service
public class PlannerTalkServiceImpl implements PlannerTalkService {

    private static final Duration TTL = Duration.ofMinutes(10);
    private static final String KIND = "form";
    private static final int SHOWN = 6;
    private final PlannerSessionService sessions;

    private final SpokenTurnService spoken;
    @Value("${app.planner.enabled:true}")
    private boolean enabled;
    private final PlannerService planner;
    private final PlannerBoardRepository store;
    private final PlannerAnswerService answers;
    private final PlannerChoiceService choices;
    private final TimeProvider clock;
    private final TransactionTemplate tx;

    public PlannerTalkServiceImpl(PlannerService planner, PlannerBoardRepository store, PlannerAnswerService answers, PlannerChoiceService choices,
            TimeProvider clock, TransactionTemplate tx, SpokenTurnService spoken, PlannerSessionService sessions) {
        this.sessions = sessions;
        this.spoken = spoken;
        this.planner = planner;
        this.store = store;
        this.answers = answers;
        this.choices = choices;
        this.clock = clock;
        this.tx = tx;
    }

    /** Bước tiếp theo: hoặc một màn hình, hoặc một lệnh đã đủ thông tin để chạy. */
    private record Next(OutgoingMessage screen, String command, PlannerAction action, long scope) {
        static Next show(OutgoingMessage screen) { return new Next(screen, null, null, 0); }
    }

    @Override
    public Optional<OutgoingMessage> said(UserContext user, Workspace group, String chat, String text, boolean buttons) {
        return Decision.firstOf(new SaidTurn(user, group, chat, text, buttons), null,
                this::spoken, this::menuOrForm, this::runCommand);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class SaidTurn {
        private final UserContext user;
        private final Workspace group;
        private final String chat;
        private final String text;
        private final boolean buttons;
        private SpokenSession place;
        private String typed;

        private SaidTurn(UserContext user, Workspace group, String chat, String text, boolean buttons) {
            this.user = user;
            this.group = group;
            this.chat = chat;
            this.text = text;
            this.buttons = buttons;
        }
    }

    /** Nói tự nhiên với /plan, không gõ lệnh. */
    private Decision<Optional<OutgoingMessage>> spoken(SaidTurn turn) {
        turn.place = new SpokenSession(turn.user, turn.group, turn.chat);
        turn.typed = turn.group == null ? typed(turn.text) : turn.text.strip();
        if(enabled && turn.group==null && turn.typed==null && !turn.text.startsWith("/") && !turn.text.contains("|")) {
            var natural=natural(turn.place,turn.text.strip(),turn.buttons);
            if(natural.isPresent()) return Decision.of(natural);
        } else if(enabled) spoken.clear(turn.place);
        return Decision.next();
    }

    /** Mở menu, hoặc trả lời câu hỏi từng bước. */
    private Decision<Optional<OutgoingMessage>> menuOrForm(SaidTurn turn) {
        if (turn.typed == null && turn.text.startsWith("/")) {
            sessions.leave(turn.user, turn.group);
            return Decision.of(Optional.empty());
        }
        if (turn.typed != null && turn.typed.isEmpty()) {
            sessions.leave(turn.user, turn.group);
            return Decision.of(Optional.of(PlannerScreens.menu(turn.group != null)));
        }
        var form = sessions.form(turn.place);
        if (form.isPresent()) {
            // Không có nút thì một chữ số là chọn nút, để bên ngoài đổi thành lượt bấm
            if (turn.typed == null && !turn.buttons && ONE_DIGIT.matcher(turn.text.strip()).matches()) return Decision.of(Optional.empty());
            if (turn.typed == null || turn.group != null && answersForm(turn.typed)) return Decision.of(Optional.of(answered(turn.place, form.get(), turn.typed == null ? turn.text.strip() : turn.typed)));
            sessions.leave(turn.user, turn.group);
        }
        return Decision.next();
    }

    /** Chạy lệnh gõ tay. */
    private Decision<Optional<OutgoingMessage>> runCommand(SaidTurn turn) {
        var outcome = planner.run(turn.user, turn.group, turn.chat, turn.typed == null ? turn.text.strip() : turn.group == null ? LENH + turn.typed : turn.typed);
        return Decision.of(Optional.ofNullable(outcome).map(o -> PlannerScreens.outcome(o, null, 0)));
    }

    @Override
    public Optional<OutgoingMessage> spokenGroup(UserContext user,Workspace group,String chat,String text) {
        if(!enabled || group==null || text.isBlank()) return Optional.empty();
        var p=new SpokenSession(user,group,chat);
        var found=natural(p,text.strip(),true);
        if(found.isPresent()) return found;
        return sessions.form(p).map(f->answered(p,f,text.strip()));
    }

    private Optional<OutgoingMessage> natural(SpokenSession p,String text,boolean buttons) {
        if(!buttons && ONE_DIGIT.matcher(text).matches()) return Optional.empty();
                var previous=spoken.previous(p);
        var said=SpokenPatterns.PUNCT.matcher(fold(text)).replaceFirst("").strip();
        if(SpokenPatterns.STOP.matcher(said).matches()) said="huy";
        try {
            if(previous!=null && previous.code()!=null && (SpokenPatterns.CONFIRM.matcher(said).matches()
                    || SpokenPatterns.CANCEL.matcher(said).matches())) {
                spoken.clear(p);
                String button=SpokenPatterns.CONFIRM.matcher(said).matches()?PlannerButton.SAVE:PlannerButton.DISCARD;
                return Optional.of(draft(p,button,previous.scope(),previous.code()).message());
            }
            var request=spoken.parse(p,text,previous);
            if(previous!=null) spoken.clear(p);
            if(request==null) {
                if(previous!=null && previous.askGroup() && SpokenPatterns.CANCEL.matcher(said).matches())
                    return Optional.of(PlannerScreens.note(STOPPED));
                return Optional.empty();
            }
            // Without a tracked deposit, keep the existing income flow.
            if(p.group()==null && request.action().key().equals(PlannerActions.TAKE_DEPOSIT_BACK) && said.startsWith("nhan lai tien coc ")
                    && Boolean.TRUE.equals(tx.execute(status->sessions.turn(p,0).board.claims.values().stream().noneMatch(c->!c.company()))))
                return Optional.empty();
            sessions.leave(p.user(),p.group());
            return Optional.of(launch(p,request));
        } catch(PlannerRejectedException e) {
            sessions.leave(p.user(),p.group());
            return Optional.of(PlannerScreens.note(e.getMessage()));
        }
    }

    private OutgoingMessage launch(SpokenSession p,SpokenRequest request) {
        var action=request.action();
        var access=action.access();
        long scope=request.scope();
        if(p.group()!=null && (access==PlannerAction.Access.MINE || access==PlannerAction.Access.MEMBER_PRIVATE
                || access==PlannerAction.Access.ADMIN_PRIVATE)) return PlannerScreens.note(SpokenPatterns.PRIVATE);
        if(p.group()==null && scope==0 && (request.namedGroup()!=null ||
                access!=PlannerAction.Access.MINE && access!=PlannerAction.Access.SHARED)) {
            var available=sessions.groups(p);
            if(available.isEmpty()) return PlannerScreens.note(SpokenPatterns.NO_GROUP);
            var matches=available.stream().filter(o->request.namedGroup()==null
                    || fold(o.label()).equals(fold(request.namedGroup()))).toList();
            if(matches.size()!=1) {
                spoken.remember(p,action.key(),0,request.fields(),null,true);
                return PlannerScreens.note(SpokenPatterns.GROUP_PROMPT+"\n"+PlannerInput.lines(available.stream().map(PlannerOption::label).toList()));
            }
            scope=Long.parseLong(matches.getFirst().value());
        }
        return finish(p,advance(p,spoken.begin(p,request,scope)));
    }

    private OutgoingMessage answered(SpokenSession place, PlannerForm form, String said) {
        try {
            return finish(place, answer(place, form, said));
        } catch (PlannerRejectedException e) {
            sessions.leave(place.user(), place.group());
            return PlannerScreens.note(e.getMessage());
        }
    }

    private static String typed(String text) {
        var plan = PLAN.matcher(text.strip());
        return !plan.matches() ? null : plan.group(1) == null ? "" : plan.group(1).strip();
    }

    /** Trong nhóm mọi câu trả lời đều đi sau /plan, nên phải phân biệt với một lệnh mới. */
    private static boolean answersForm(String typed) {
        if (typed.contains("|") || typed.equals("?")) return false;
        return Commands.INDEX.matcher(typed).matches() || CommandReader.number(typed) < 0;
    }

    @Override
    public PlannerScreen pressed(UserContext user, Workspace group, String chat, String data) {
        var place = new SpokenSession(user, group, chat);
        if(enabled) spoken.clear(place);
        String[] parts = data.substring(BUTTON_PREFIX.length()).split(":", -1);
        try {
            return switch (parts[0]) {
                case PlannerButton.MENU -> {
                    sessions.leave(user, group);
                    yield screen(PlannerScreens.menu(group != null));
                }
                case PlannerButton.HELP -> screen(PlannerScreens.outcome(planner.run(user, group, chat, group == null ? LENH + "?" : "?"), null, 0));
                case PlannerButton.GROUPS -> screen(PlannerScreens.groups(sessions.groups(place)));
                case PlannerButton.AREA -> screen(area(place, PlannerArea.valueOf(parts[1]), Long.parseLong(parts[2]), Integer.parseInt(parts[3])));
                case PlannerButton.ACTION -> screen(finish(place, start(place, PlannerActions.find(parts[1]).orElseThrow(), Long.parseLong(parts[2]))));
                case PlannerButton.OPTION, PlannerButton.SKIP, PlannerButton.ENOUGH, PlannerButton.STOP -> step(place, parts);
                case PlannerButton.SAVE, PlannerButton.DISCARD, PlannerButton.RETIME, PlannerButton.REVIEW -> draft(place, parts[0], Long.parseLong(parts[1]), parts[2]);
                case PlannerButton.UNDO -> undo(place, Long.parseLong(parts[1]), parts[2]);
                default -> stale();
            };
        } catch (PlannerRejectedException e) {
            return screen(PlannerScreens.note(e.getMessage()));
        } catch (IllegalArgumentException | IndexOutOfBoundsException | NoSuchElementException e) {
            return stale();
        }
    }

    private static PlannerScreen screen(OutgoingMessage message) {
        return new PlannerScreen(message, false);
    }

    private static PlannerScreen stale() {
        return new PlannerScreen(PlannerScreens.note(STALE), true);
    }

    private OutgoingMessage area(SpokenSession place, PlannerArea area, long scope, int page) {
        return tx.execute(status -> {
            var t = sessions.turn(place, scope);
            var actions = PlannerActions.in(area).stream().filter(a -> a.access().allows(t.group, t.privateChannel, t.admin)).toList();
            return PlannerScreens.area(area, actions, scope, page, scope == 0 ? null : t.workspace.getName());
        });
    }

    private PlannerScreen step(SpokenSession place, String[] parts) {
        var form = sessions.form(place).filter(f -> f.code().equals(parts[1])).orElse(null);
        if (form == null) return stale();
        if (parts[0].equals(PlannerButton.STOP)) {
            sessions.leave(place.user(), place.group());
            return screen(PlannerScreens.note(STOPPED));
        }
        if (form.values().size() != Integer.parseInt(parts[2])) return stale();
        var fields = PlannerActions.find(form.action()).orElseThrow().fields();
        if (parts[0].equals(PlannerButton.OPTION)) return screen(finish(place, advance(place, form.answered(form.options().get(Integer.parseInt(parts[3])).value()))));
        if (!fields.get(form.values().size()).optional()) return stale();
        var next = form.answered("");
        while (parts[0].equals(PlannerButton.ENOUGH) && next.values().size() < fields.size()) next = next.answered("");
        return screen(finish(place, advance(place, next)));
    }

    /** Các nút dưới bản xem trước. Mã trong nút phải khớp bản nháp hiện tại, nút của bản cũ không có tác dụng. */
    private PlannerScreen draft(SpokenSession place, String button, long scope, String code) {
        long target = scope == 0 ? place.here() : scope;
        var draft = store.draft(place.account(), target, clock.now())
                .filter(d -> d.code().equals(code) && d.user() == place.user().user().getId() && d.chat().equals(place.chat())).orElse(null);
        if (draft == null) return stale();
        if (button.equals(PlannerButton.RETIME)) {
            int feature = CommandReader.number(draft.command().strip().split(Commands.SPLIT)[0]);
            return screen(finish(place, start(place, PlannerActions.retime(feature).orElseThrow(), scope)));
        }
        String command = button.equals(PlannerButton.SAVE) ? LUU + code : button.equals(PlannerButton.DISCARD) ? Commands.CANCEL : PlannerWords.XEM_LAI;
        var outcome = run(place, scope, command);
        if (button.equals(PlannerButton.SAVE) && outcome.state() == State.REJECTED) return screen(PlannerScreens.outdated(outcome.text(), scope, code));
        return screen(PlannerScreens.outcome(outcome, null, scope));
    }

    private PlannerScreen undo(SpokenSession place, long scope, String code) {
        var outcome = planner.undo(place.user(), place.group(), place.chat(), scope, code);
        return new PlannerScreen(PlannerScreens.outcome(outcome, null, scope), outcome.state() == State.REJECTED);
    }

    private PlannerOutcome run(SpokenSession place, long scope, String command) {
        String scoped = scope == 0 ? command : "@" + scope + " " + command;
        return planner.run(place.user(), place.group(), place.chat(), place.group() == null ? LENH + scoped : scoped);
    }

    private OutgoingMessage finish(SpokenSession place, Next next) {
        if (next.command() == null) return next.screen();
        return PlannerScreens.outcome(run(place, next.scope(), next.command()), next.action(), next.scope());
    }

    private Next start(SpokenSession place, PlannerAction action, long scope) {
        return advance(place, new PlannerForm(PlannerInput.code(), action.key(), scope, place.user().user().getId(), place.chat(), List.of(), List.of()));
    }

    private Next answer(SpokenSession place, PlannerForm form, String said) {
        var field = PlannerActions.find(form.action()).orElseThrow().fields().get(form.values().size());
        String folded = fold(said);
        if (STOP_WORDS.matcher(folded).matches() || SpokenPatterns.CANCEL.matcher(folded).matches() || SpokenPatterns.STOP.matcher(folded).matches()) {
            sessions.leave(place.user(), place.group());
            return Next.show(PlannerScreens.note(STOPPED));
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
        String value = tapped.map(PlannerOption::value).orElseGet(() -> tx.execute(status -> answers.read(field.ask(), said, sessions.turn(place, form.scope()))));
        return value == null ? again(place, form, field) : advance(place, form.answered(value));
    }

    /** Gõ vài chữ trong tên: trúng một mục thì chọn luôn, trúng nhiều thì chỉ hiện các mục đó. */
    private Next pick(SpokenSession place, PlannerForm form, PlannerField field, String folded) {
        List<PlannerOption> all = tx.execute(status -> choices.list(field.ask(), sessions.turn(place, form.scope()), form.values()));
        var exact = all.stream().filter(o -> fold(o.value()).equals(folded)).toList();
        var hits = exact.size() == 1 ? exact : all.stream().filter(o -> fold(o.label()).contains(folded)).toList();
        if (hits.isEmpty()) return again(place, form, field);
        return hits.size() == 1 ? advance(place, form.answered(hits.getFirst().value())) : show(place, form.showing(hits.stream().limit(SHOWN).toList()));
    }

    private Next again(SpokenSession place, PlannerForm form, PlannerField field) {
        var step = show(place, form).screen();
        return Next.show(new OutgoingMessage(field.ask().problem + "\n\n" + step.text(), step.buttons()));
    }

    private Next advance(SpokenSession place, PlannerForm original) {
        var action = PlannerActions.find(original.action()).orElseThrow();
        var form=original.seeds()==null?original:tx.execute(status->{
            var t=sessions.turn(place,original.scope());
            check(action.access().allows(t.group,t.privateChannel,t.admin),KHONG_CO_QUYEN_NHOM);
            return spoken.supply(t,action,original);
        });
        if (form.values().size() == action.fields().size()) {
            sessions.leave(place.user(), place.group());
            String command=fill(action.command(),form.values());
            if(form.seeds()==null) return new Next(null, command, action, form.scope());
            var outcome=run(place,form.scope(),command);
            var response=PlannerScreens.outcome(outcome,action,form.scope());
            if(outcome.state()==State.PREVIEW || outcome.state()==State.SHOWN) {
                spoken.remember(place,action.key(),form.scope(),form.reusable(),outcome.code(),false);
                if(outcome.state()==State.PREVIEW)
                    response=new OutgoingMessage(response.text()+SpokenPatterns.CONFIRM_HINT,response.buttons());
            }
            return Next.show(response);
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

    private Next show(SpokenSession place, PlannerForm form) {
        tx.executeWithoutResult(status -> store.keep(place.account(), place.here(), KIND, clock.now().plus(TTL), form));
        return Next.show(PlannerScreens.step(PlannerActions.find(form.action()).orElseThrow(), form, place.group() != null));
    }

    private static String fill(String command, List<String> values) {
        return PLACEHOLDER.matcher(command).replaceAll(m -> Matcher.quoteReplacement(values.get(Integer.parseInt(m.group(1)))));
    }

    @Override
    public void leave(UserContext user, Workspace group) {
        sessions.leave(user, group);
    }
}
