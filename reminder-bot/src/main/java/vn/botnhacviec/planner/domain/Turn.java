package vn.botnhacviec.planner.domain;

import vn.botnhacviec.planner.constants.Commands;
import vn.botnhacviec.planner.constants.PlannerLimits;
import vn.botnhacviec.planner.utils.CommandReader;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.domain.WorkspaceMember;
import vn.botnhacviec.user.dto.UserContext;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static vn.botnhacviec.language.utils.ChatLanguage.fold;
import static vn.botnhacviec.planner.constants.TurnText.*;
import static vn.botnhacviec.planner.utils.PlannerInput.*;

/** Một lượt chạy lệnh /plan: ai, ở đâu, lệnh gì, và các thay đổi chờ được lưu. */
public final class Turn {
    public static final Set<String> MANAGERS=Set.of(WorkspaceMember.Role.OWNER.name(),WorkspaceMember.Role.ADMIN.name());
    public final UserContext ctx;
    public final Workspace workspace;
    public final Board board;
    public final long uid,ws;
    public final Instant now;
    public final ZoneId zone;
    public final LocalDate today;
    public final String[] args;
    public final int id;
    public final boolean group;
    public final List<Runnable> actions=new ArrayList<>();
    /** Lịch sắp bị sửa kèm trạng thái cũ, và lịch vừa tạo. Dùng để hoàn tác. */
    public final Map<Reminder,PlannerUndo.Mark> moved=new IdentityHashMap<>();
    public final List<Reminder> created=new ArrayList<>();
    private int undoable;
    public String result="";
    public String proof="";
    public boolean changed;
    public boolean admin;
    public boolean privateChannel;

    public Turn(UserContext ctx,Workspace workspace,Board board,Instant now,String command) {
        this.ctx=ctx;
        this.workspace=workspace;
        this.board=board;
        uid=ctx.user().getId();
        ws=workspace.getId();
        group=!workspace.getId().equals(ctx.personal().getId());
        zone=group?workspace.zone():ctx.user().zone();
        this.now=now;
        today=now.atZone(zone).toLocalDate();
        args=command.strip().split(Commands.SPLIT,-1);
        id=CommandReader.number(args[0]);
    }

    public String arg(int i) {
        check(has(i) && args[i].length()<=PlannerLimits.MAX_FIELD,THIEU_HOAC_QUA_DAI);
        return args[i].strip();
    }

    public boolean has(int i) { return i<args.length && !args[i].isBlank(); }
    public String key(int i) { return fold(arg(i)); }
    public int num(int i) { return positive(arg(i)); }
    public LocalDate date(String value) {
        String d=fold(value);
        if(d.equals("mai")) return today.plusDays(1);
        if(d.equals("hom nay")) return today;
        return d.startsWith("+")?today.plusDays(positive(d.substring(1))):LocalDate.parse(d);
    }

    public LocalTime clock(String s) {
        var m=Commands.TIME.matcher(s.strip());
        check(m.matches(),CAN_GIO_DANG_08_30);
        return LocalTime.of(Integer.parseInt(m.group(1)),m.group(2)==null?0:Integer.parseInt(m.group(2)));
    }

    public LocalDateTime at(int i) {
        String s=key(i);
        int cut=s.lastIndexOf(' ');
        check(cut>0,CAN_CA_NGAY_VA_GIO);
        return date(s.substring(0,cut)).atTime(clock(s.substring(cut+1)));
    }

    public Instant instant(LocalDateTime t) { return t.atZone(zone).toInstant(); }
    public LocalDateTime local(Instant t) { return LocalDateTime.ofInstant(t,zone); }

    /** Ghi nhận vai trò trong nhóm. Chủ nhóm và quản trị viên có thêm quyền. */
    public void join(String role) {
        admin=MANAGERS.contains(role);
    }

    public String write(String message) {
        changed=true;
        return message;
    }

    public String write(String message,Runnable action) {
        actions.add(action);
        return write(message);
    }

    /** Việc chỉ đụng tới lịch nhắc nên trả lại được. */
    public void reversible(Runnable action) {
        actions.add(action);
        undoable++;
    }

    public void change(Reminder reminder,Runnable action) {
        moved.putIfAbsent(reminder,PlannerUndo.Mark.of(reminder));
        reversible(action);
    }

    public boolean reversible() { return actions.size()==undoable; }

    public void audit(String key,String detail) {
        var log=board.history.computeIfAbsent(fold(key),k->new ArrayList<>());
        log.add(local(now).withNano(0)+" #"+uid+" "+detail);
    }
}
