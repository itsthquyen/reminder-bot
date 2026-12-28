package vn.botnhacviec.planner.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.planner.domain.Board;
import vn.botnhacviec.planner.domain.PlannerSnapshot;
import vn.botnhacviec.planner.domain.PlannerUndo.Change;
import vn.botnhacviec.planner.domain.PlannerUndo.Mark;
import vn.botnhacviec.planner.domain.PlannerUndo;
import vn.botnhacviec.planner.domain.Turn;
import vn.botnhacviec.planner.repository.PlannerBoardRepository;
import vn.botnhacviec.planner.service.PlannerUndoService;
import vn.botnhacviec.planner.utils.PlannerInput;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.repository.ReminderRepository;

import java.time.Duration;
import java.util.ArrayList;

import static vn.botnhacviec.planner.constants.PlannerTalkText.*;
import static vn.botnhacviec.planner.utils.PlannerInput.check;

/** Nhớ và trả lại lần lưu gần nhất. Chỉ nhận lần lưu mà mọi thay đổi nằm trong bảng kế hoạch và lịch nhắc. */
@Service
public class PlannerUndoServiceImpl implements PlannerUndoService {
    private static final Duration TTL = Duration.ofMinutes(10);
    private static final String KIND = "undo";
    private final PlannerBoardRepository store;
    private final ReminderRepository reminders;

    public PlannerUndoServiceImpl(PlannerBoardRepository store, ReminderRepository reminders) {
        this.store = store;
        this.reminders = reminders;
    }

    @Override
    public String remember(Turn t, String chat, Board before, long revision, String label) {
        long account = t.ctx.account().getId();
        store.forget(account, t.ws, KIND);
        if (!t.reversible()) return null;
        var changes = new ArrayList<Change>();
        t.moved.forEach((reminder, mark) -> changes.add(new Change(mark, Mark.of(reminder))));
        t.created.forEach(reminder -> changes.add(new Change(null, Mark.of(reminder))));
        String code = PlannerInput.code();
        store.keep(account, t.ws, KIND, t.now.plus(TTL), new PlannerUndo(code, t.uid, chat, revision, label, before, changes));
        return code;
    }

    @Override
    public String apply(Turn t, String chat, String code, long revision) {
        long account = t.ctx.account().getId();
        var undo = store.kept(account, t.ws, KIND, t.now, PlannerUndo.class)
                .filter(u -> u.code().equals(code) && u.user() == t.uid && u.chat().equals(chat)).orElse(null);
        check(undo != null, UNDO_GONE);
        check(undo.revision() == revision, UNDO_CHANGED);
        for (Change change : undo.changes()) {
            Reminder r = reminders.lockPersonal(change.after().id(), t.uid).orElse(null);
            check(r != null && Mark.of(r).equals(change.after()), UNDO_CHANGED);
            if (change.before() == null) {
                r.setStatus(Reminder.Status.CANCELLED);
                continue;
            }
            check(change.before().status() != Reminder.Status.PENDING || change.before().fire().isAfter(t.now), UNDO_PAST);
            change.before().restore(r);
        }
        store.forget(account, t.ws, KIND);
        store.clear(account, t.ws);
        var old = new Turn(t.ctx, t.workspace, undo.before(), t.now, "");
        old.audit(undo.label(), UNDO_LOG);
        store.save(t.ws, new PlannerSnapshot(revision, undo.before()));
        return UNDONE;
    }
}
