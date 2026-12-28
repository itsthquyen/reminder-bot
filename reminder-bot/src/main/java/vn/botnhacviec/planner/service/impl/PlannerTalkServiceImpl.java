package vn.botnhacviec.planner.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.planner.constants.Commands;
import vn.botnhacviec.planner.constants.SpokenPatterns;
import vn.botnhacviec.planner.service.impl.SpokenTurns.Session;
import vn.botnhacviec.planner.constants.PlannerActions;
import vn.botnhacviec.planner.constants.PlannerArea;
import vn.botnhacviec.planner.domain.PlannerForm;
import vn.botnhacviec.planner.dto.PlannerAction;
import vn.botnhacviec.planner.dto.PlannerField;
import vn.botnhacviec.planner.dto.PlannerOption;
import vn.botnhacviec.planner.dto.PlannerOutcome;
import vn.botnhacviec.planner.dto.PlannerOutcome.State;
import vn.botnhacviec.planner.dto.PlannerScreen;
import vn.botnhacviec.planner.repository.impl.PlannerStore;
import vn.botnhacviec.planner.service.PlannerService;
import vn.botnhacviec.planner.service.PlannerTalkService;
import vn.botnhacviec.planner.utils.PlannerScreens;
import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.repository.WorkspaceMemberRepository;
import vn.botnhacviec.user.repository.WorkspaceRepository;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;

import static vn.botnhacviec.language.utils.ChatLanguage.fold;
import static vn.botnhacviec.planner.constants.PlannerServiceImplText.KHONG_CO_QUYEN_NHOM;
import static vn.botnhacviec.planner.constants.PlannerServiceImplText.LENH;
import static vn.botnhacviec.planner.constants.PlannerServiceImplText.LUU;
import static vn.botnhacviec.planner.constants.PlannerTalkPatterns.*;
import static vn.botnhacviec.planner.constants.PlannerTalkText.*;
import static vn.botnhacviec.planner.service.impl.Turn.check;

@Service
public class PlannerTalkServiceImpl implements PlannerTalkService {

    private static final Duration TTL = Duration.ofMinutes(10);
    private static final String KIND = "form";
    private static final int SHOWN = 6;
    private static final int MAX_GROUPS = 8;

    @org.springframework.beans.factory.annotation.Autowired
    private SpokenTurns spoken;
    @org.springframework.beans.factory.annotation.Value("${app.planner.enabled:true}")
    private boolean enabled;
    private final PlannerService planner;
    private final PlannerStore store;
    private final Answers answers;
    private final Choices choices;
    private final WorkspaceRepository workspaces;
    private final WorkspaceMemberRepository members;
    private final TimeProvider clock;
    private final TransactionTemplate tx;

    public PlannerTalkServiceImpl(PlannerService planner, PlannerStore store, Answers answers, Choices choices, WorkspaceRepository workspaces,
                                  WorkspaceMemberRepository members, TimeProvider clock, TransactionTemplate tx) {
        this.planner = planner;
        this.store = store;
        this.answers = answers;
        this.choices = choices;
        this.workspaces = workspaces;
        this.members = members;
        this.clock = clock;
        this.tx = tx;
    }

    /** Ai đang nói, ở đâu. */
    private record Place(UserContext user, Workspace group, String chat) {
        long account() { return user.account().getId(); }
        long here() { return group == null ? user.personal().getId() : group.getId(); }
    }

    /** Bước tiếp theo: hoặc một màn hình, hoặc một lệnh đã đủ thông tin để chạy. */
    private record Next(OutgoingMessage screen, String command, PlannerAction action, long scope) {
        static Next show(OutgoingMessage screen) { return new Next(screen, null, null, 0); }
    }

    @Override
    public Optional<OutgoingMessage> said(UserContext user, Workspace group, String chat, String text, boolean buttons) {
        var place = new Place(user, group, chat);
        String typed = group == null ? typed(text) : text.strip();
        if(enabled && group==null && typed==null && !text.startsWith("/") && !text.contains("|")) {
            var natural=natural(place,text.strip(),buttons);
            if(natural.isPresent()) return natural;
        } else if(enabled) spoken.clear(session(place));
        if (typed == null && text.startsWith("/")) {
            leave(user, group);
            return Optional.empty();
        }
        if (typed != null && typed.isEmpty()) {
            leave(user, group);
            return Optional.of(PlannerScreens.menu(group != null));
        }
        var form = form(place);
        if (form.isPresent()) {
            // Không có nút thì một chữ số là chọn nút, để bên ngoài đổi thành lượt bấm
            if (typed == null && !buttons && ONE_DIGIT.matcher(text.strip()).matches()) return Optional.empty();
            if (typed == null || group != null && answersForm(typed)) return Optional.of(answered(place, form.get(), typed == null ? text.strip() : typed));
            leave(user, group);
        }
        var outcome = planner.run(user, group, chat, typed == null ? text.strip() : group == null ? LENH + typed : typed);
        return Optional.ofNullable(outcome).map(o -> PlannerScreens.outcome(o, null, 0));
    }

    private Session session(Place p) { return new Session(p.user(),p.group(),p.chat()); }

    @Override
    public Optional<OutgoingMessage> spokenGroup(UserContext user,Workspace group,String chat,String text) {
        if(!enabled || group==null || text.isBlank()) return Optional.empty();
        var p=new Place(user,group,chat);
        var found=natural(p,text.strip(),true);
        if(found.isPresent()) return found;
        return form(p).map(f->answered(p,f,text.strip()));
    }

    private Optional<OutgoingMessage> natural(Place p,String text,boolean buttons) {
        if(!buttons && ONE_DIGIT.matcher(text).matches()) return Optional.empty();
        var state=session(p);
        var previous=spoken.previous(state);
        var said=SpokenPatterns.PUNCT.matcher(fold(text)).replaceFirst("").strip();
        if(SpokenPatterns.STOP.matcher(said).matches()) said="huy";
        try {
            if(previous!=null && previous.code()!=null && (SpokenPatterns.CONFIRM.matcher(said).matches()
                    || SpokenPatterns.CANCEL.matcher(said).matches())) {
                spoken.clear(state);
                String button=SpokenPatterns.CONFIRM.matcher(said).matches()?"s":"d";
                return Optional.of(draft(p,button,previous.scope(),previous.code()).message());
            }
            var request=spoken.parse(state,text,previous);
            if(previous!=null) spoken.clear(state);
            if(request==null) {
                if(previous!=null && previous.askGroup() && SpokenPatterns.CANCEL.matcher(said).matches())
                    return Optional.of(PlannerScreens.note(STOPPED));
                return Optional.empty();
            }
            // Without a tracked deposit, keep the existing income flow.
            if(p.group()==null && request.action().key().equals("nhancoc") && said.startsWith("nhan lai tien coc ")
                    && Boolean.TRUE.equals(tx.execute(status->turn(p,0).board.claims.values().stream().noneMatch(c->!c.company()))))
                return Optional.empty();
            leave(p.user(),p.group());
            return Optional.of(launch(p,request));
        } catch(Turn.Rejected e) {
            leave(p.user(),p.group());
            return Optional.of(PlannerScreens.note(e.getMessage()));
        }
    }

    private OutgoingMessage launch(Place p,SpokenTurns.Request request) {
        var action=request.action();
        var access=action.access();
        long scope=request.scope();
        if(p.group()!=null && (access==PlannerAction.Access.MINE || access==PlannerAction.Access.MEMBER_PRIVATE
                || access==PlannerAction.Access.ADMIN_PRIVATE)) return PlannerScreens.note(SpokenPatterns.PRIVATE);
        if(p.group()==null && scope==0 && (request.namedGroup()!=null ||
                access!=PlannerAction.Access.MINE && access!=PlannerAction.Access.SHARED)) {
            var available=groups(p);
            if(available.isEmpty()) return PlannerScreens.note(SpokenPatterns.NO_GROUP);
            var matches=available.stream().filter(o->request.namedGroup()==null
                    || fold(o.label()).equals(fold(request.namedGroup()))).toList();
            if(matches.size()!=1) {
                spoken.remember(session(p),action.key(),0,request.fields(),null,true);
                return PlannerScreens.note(SpokenPatterns.GROUP_PROMPT+"\n"+Turn.lines(available.stream().map(PlannerOption::label).toList()));
            }
            scope=Long.parseLong(matches.getFirst().value());
        }
        return finish(p,advance(p,spoken.begin(session(p),request,scope)));
    }

    private OutgoingMessage answered(Place place, PlannerForm form, String said) {
        try {
            return finish(place, answer(place, form, said));
        } catch (Turn.Rejected e) {
            leave(place.user(), place.group());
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
        return Commands.INDEX.matcher(typed).matches() || Commands.number(typed) < 0;
    }

    @Override
    public void leave(UserContext user, Workspace group) {
        store.forget(user.account().getId(), new Place(user, group, "").here(), KIND);
    }

    @Override
    public PlannerScreen pressed(UserContext user, Workspace group, String chat, String data) {
        var place = new Place(user, group, chat);
        if(enabled) spoken.clear(session(place));
        String[] parts = data.substring(BUTTON_PREFIX.length()).split(":", -1);
        try {
            return switch (parts[0]) {
                case "m" -> {
                    leave(user, group);
                    yield screen(PlannerScreens.menu(group != null));
                }
                case "h" -> screen(PlannerScreens.outcome(planner.run(user, group, chat, group == null ? LENH + "?" : "?"), null, 0));
                case "g" -> screen(PlannerScreens.groups(groups(place)));
                case "c" -> screen(area(place, PlannerArea.valueOf(parts[1]), Long.parseLong(parts[2]), Integer.parseInt(parts[3])));
                case "a" -> screen(finish(place, start(place, PlannerActions.find(parts[1]).orElseThrow(), Long.parseLong(parts[2]))));
                case "o", "k", "e", "x" -> step(place, parts);
                case "s", "d", "t", "r" -> draft(place, parts[0], Long.parseLong(parts[1]), parts[2]);
                case "u" -> undo(place, Long.parseLong(parts[1]), parts[2]);
                default -> stale();
            };
        } catch (Turn.Rejected e) {
            return screen(PlannerScreens.note(e.getMessage()));
        } catch (IllegalArgumentException | IndexOutOfBoundsException | java.util.NoSuchElementException e) {
            return stale();
        }
    }

    private static PlannerScreen screen(OutgoingMessage message) {
        return new PlannerScreen(message, false);
    }

    private static PlannerScreen stale() {
        return new PlannerScreen(PlannerScreens.note(STALE), true);
    }

    private List<PlannerOption> groups(Place place) {
        return members.findByUserId(place.user().user().getId()).stream().map(m -> m.getWorkspaceId())
                .filter(id -> !store.role(id, place.user().user().getId()).isEmpty()).sorted(java.util.Comparator.reverseOrder()).limit(MAX_GROUPS)
                .map(id -> new PlannerOption(workspaces.findById(id).map(Workspace::getName).orElse(GROUP), String.valueOf(id))).toList();
    }

    private OutgoingMessage area(Place place, PlannerArea area, long scope, int page) {
        return tx.execute(status -> {
            var t = turn(place, scope);
            var actions = PlannerActions.in(area).stream().filter(a -> a.access().allows(t.group, t.privateChannel, t.admin)).toList();
            return PlannerScreens.area(area, actions, scope, page, scope == 0 ? null : t.workspace.getName());
        });
    }

    private PlannerScreen step(Place place, String[] parts) {
        var form = form(place).filter(f -> f.code().equals(parts[1])).orElse(null);
        if (form == null) return stale();
        if (parts[0].equals("x")) {
            leave(place.user(), place.group());
            return screen(PlannerScreens.note(STOPPED));
        }
        if (form.values().size() != Integer.parseInt(parts[2])) return stale();
        var fields = PlannerActions.find(form.action()).orElseThrow().fields();
        if (parts[0].equals("o")) return screen(finish(place, advance(place, form.answered(form.options().get(Integer.parseInt(parts[3])).value()))));
        if (!fields.get(form.values().size()).optional()) return stale();
        var next = form.answered("");
        while (parts[0].equals("e") && next.values().size() < fields.size()) next = next.answered("");
        return screen(finish(place, advance(place, next)));
    }

    /** Các nút dưới bản xem trước. Mã trong nút phải khớp bản nháp hiện tại, nút của bản cũ không có tác dụng. */
    private PlannerScreen draft(Place place, String button, long scope, String code) {
        long target = scope == 0 ? place.here() : scope;
        var draft = store.draft(place.account(), target, clock.now())
                .filter(d -> d.code().equals(code) && d.user() == place.user().user().getId() && d.chat().equals(place.chat())).orElse(null);
        if (draft == null) return stale();
        if (button.equals("t")) {
            int feature = Commands.number(draft.command().strip().split(Commands.SPLIT)[0]);
            return screen(finish(place, start(place, PlannerActions.retime(feature).orElseThrow(), scope)));
        }
        String command = button.equals("s") ? LUU + code : button.equals("d") ? "huy" : "xem lai";
        var outcome = run(place, scope, command);
        if (button.equals("s") && outcome.state() == State.REJECTED) return screen(PlannerScreens.outdated(outcome.text(), scope, code));
        return screen(PlannerScreens.outcome(outcome, null, scope));
    }

    private PlannerScreen undo(Place place, long scope, String code) {
        var outcome = planner.undo(place.user(), place.group(), place.chat(), scope, code);
        return new PlannerScreen(PlannerScreens.outcome(outcome, null, scope), outcome.state() == State.REJECTED);
    }

    private PlannerOutcome run(Place place, long scope, String command) {
        String scoped = scope == 0 ? command : "@" + scope + " " + command;
        return planner.run(place.user(), place.group(), place.chat(), place.group() == null ? LENH + scoped : scoped);
    }

    private OutgoingMessage finish(Place place, Next next) {
        if (next.command() == null) return next.screen();
        return PlannerScreens.outcome(run(place, next.scope(), next.command()), next.action(), next.scope());
    }

    private Optional<PlannerForm> form(Place place) {
        return store.kept(place.account(), place.here(), KIND, clock.now(), PlannerForm.class)
                .filter(f -> f.user() == place.user().user().getId() && f.chat().equals(place.chat()));
    }

    private Next start(Place place, PlannerAction action, long scope) {
        return advance(place, new PlannerForm(Turn.code(), action.key(), scope, place.user().user().getId(), place.chat(), List.of(), List.of()));
    }

    private Next answer(Place place, PlannerForm form, String said) {
        var field = PlannerActions.find(form.action()).orElseThrow().fields().get(form.values().size());
        String folded = fold(said);
        if (STOP_WORDS.matcher(folded).matches() || SpokenPatterns.CANCEL.matcher(folded).matches() || SpokenPatterns.STOP.matcher(folded).matches()) {
            leave(place.user(), place.group());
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
        if(form.seeds()!=null && field.ask()==vn.botnhacviec.planner.constants.PlannerAsk.CHOICE) {
            var selected=tx.execute(status->spoken.resolve(turn(place,form.scope()),field,said,form.values()));
            return selected==null?again(place,form,field):advance(place,form.answered(selected));
        }
        var tapped = form.options().stream().filter(o -> fold(o.label()).equals(folded)).findFirst();
        String value = tapped.map(PlannerOption::value).orElseGet(() -> tx.execute(status -> answers.read(field.ask(), said, turn(place, form.scope()))));
        return value == null ? again(place, form, field) : advance(place, form.answered(value));
    }

    /** Gõ vài chữ trong tên: trúng một mục thì chọn luôn, trúng nhiều thì chỉ hiện các mục đó. */
    private Next pick(Place place, PlannerForm form, PlannerField field, String folded) {
        List<PlannerOption> all = tx.execute(status -> choices.list(field.ask(), turn(place, form.scope()), form.values()));
        var exact = all.stream().filter(o -> fold(o.value()).equals(folded)).toList();
        var hits = exact.size() == 1 ? exact : all.stream().filter(o -> fold(o.label()).contains(folded)).toList();
        if (hits.isEmpty()) return again(place, form, field);
        return hits.size() == 1 ? advance(place, form.answered(hits.getFirst().value())) : show(place, form.showing(hits.stream().limit(SHOWN).toList()));
    }

    private Next again(Place place, PlannerForm form, PlannerField field) {
        var step = show(place, form).screen();
        return Next.show(new OutgoingMessage(field.ask().problem + "\n\n" + step.text(), step.buttons()));
    }

    private Next advance(Place place, PlannerForm original) {
        var action = PlannerActions.find(original.action()).orElseThrow();
        var form=original.seeds()==null?original:tx.execute(status->{
            var t=turn(place,original.scope());
            check(action.access().allows(t.group,t.privateChannel,t.admin),KHONG_CO_QUYEN_NHOM);
            return spoken.supply(t,action,original);
        });
        if (form.values().size() == action.fields().size()) {
            leave(place.user(), place.group());
            String command=fill(action.command(),form.values());
            if(form.seeds()==null) return new Next(null, command, action, form.scope());
            var outcome=run(place,form.scope(),command);
            var response=PlannerScreens.outcome(outcome,action,form.scope());
            if(outcome.state()==State.PREVIEW || outcome.state()==State.SHOWN) {
                spoken.remember(session(place),action.key(),form.scope(),SpokenTurns.reusable(form),outcome.code(),false);
                if(outcome.state()==State.PREVIEW)
                    response=new OutgoingMessage(response.text()+SpokenPatterns.CONFIRM_HINT,response.buttons());
            }
            return Next.show(response);
        }
        var field = action.fields().get(form.values().size());
        List<PlannerOption> options = tx.execute(status -> {
            var t = turn(place, form.scope());
            check(action.access().allows(t.group, t.privateChannel, t.admin), KHONG_CO_QUYEN_NHOM);
            return field.ask().pick ? choices.list(field.ask(), t, form.values()) : answers.quick(field, t);
        });
        check(!field.ask().pick || !options.isEmpty(), NOTHING_TO_PICK.formatted(field.question()));
        return show(place, form.showing(options.stream().limit(SHOWN).toList()));
    }

    private Next show(Place place, PlannerForm form) {
        tx.executeWithoutResult(status -> store.keep(place.account(), place.here(), KIND, clock.now().plus(TTL), form));
        return Next.show(PlannerScreens.step(PlannerActions.find(form.action()).orElseThrow(), form, place.group() != null));
    }

    private static String fill(String command, List<String> values) {
        return PLACEHOLDER.matcher(command).replaceAll(m -> Matcher.quoteReplacement(values.get(Integer.parseInt(m.group(1)))));
    }

    private Turn turn(Place place, long scope) {
        Workspace ws = scope == 0 ? place.group() == null ? place.user().personal() : place.group() : workspaces.findById(scope).orElseThrow();
        var t = new Turn(place.user(), ws, store.lock(ws.getId()).board(), clock.now(), "");
        t.privateChannel = place.group() == null;
        if (t.group) {
            String role = store.role(t.ws, t.uid);
            check(!role.isEmpty(), KHONG_CO_QUYEN_NHOM);
            t.admin = Set.of("OWNER", "ADMIN").contains(role);
        }
        return t;
    }
}
