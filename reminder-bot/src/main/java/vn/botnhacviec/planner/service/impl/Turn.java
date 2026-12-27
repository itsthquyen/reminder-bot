package vn.botnhacviec.planner.service.impl;

import java.time.*;
import java.util.*;
import java.util.stream.*;
import org.springframework.stereotype.Component;
import vn.botnhacviec.planner.domain.Board;
import vn.botnhacviec.planner.domain.PlannerUndo;
import vn.botnhacviec.planner.domain.Board.*;
import vn.botnhacviec.planner.repository.impl.*;
import vn.botnhacviec.planner.constants.Commands;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.repository.ReminderRepository;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.domain.Workspace;
import static vn.botnhacviec.language.utils.ChatLanguage.fold;
import static vn.botnhacviec.planner.service.impl.Turn.*;
import static vn.botnhacviec.planner.constants.TurnText.*;

final class Turn {
    final UserContext ctx;
    final Workspace workspace;
    final Board board;
    final long uid,ws;
    final Instant now;
    final ZoneId zone;
    final LocalDate today;
    final String[] args;
    final int id;
    final boolean group;
    final List<Runnable> actions=new ArrayList<>();
    /** Lịch sắp bị sửa kèm trạng thái cũ, và lịch vừa tạo. Dùng để hoàn tác. */
    final Map<Reminder,PlannerUndo.Mark> moved=new IdentityHashMap<>();
    final List<Reminder> created=new ArrayList<>();
    private int undoable;
    String result="";
    String proof="";
    boolean changed;
    boolean admin;
    boolean privateChannel;

    Turn(UserContext ctx,Workspace workspace,Board board,Instant now,String command) {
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
        id=Commands.number(args[0]);
    }

    static class Rejected extends RuntimeException {
        Rejected(String message) { super(message); }
    }

    static void check(boolean ok,String why) {
        if(!ok) throw new Rejected(why);
    }

    static <T> T need(T value) {
        check(value!=null,KHONG_TIM_THAY_MUC_NAY_HOAC_BAN);
        return value;
    }

    String arg(int i) {
        check(has(i) && args[i].length()<=350,THIEU_HOAC_QUA_DAI);
        return args[i].strip();
    }

    boolean has(int i) { return i<args.length && !args[i].isBlank(); }
    String key(int i) { return fold(arg(i)); }
    int num(int i) { return positive(arg(i)); }
    static int positive(String s) {
        int n=Integer.parseInt(s.strip());
        check(n>0 && n<=1000000,CAN_SO_DUONG_HOP_LE);
        return n;
    }

    static long money(String s) {
        var m=Commands.COST.matcher(fold(s));
        check(m.matches(),SO_TIEN_CAN_DANG_50000_50K_HOAC);
        long factor="tr".equals(m.group(2))?1000000:"k".equals(m.group(2))?1000:1;
        long n=new java.math.BigDecimal(m.group(1).replace(',','.')).multiply(java.math.BigDecimal.valueOf(factor)).longValueExact();
        check(n>0 && n<=1000000000000L,SO_TIEN_NGOAI_GIOI_HAN);
        return n;
    }

    LocalDate date(String value) {
        String d=fold(value);
        if(d.equals("mai")) return today.plusDays(1);
        if(d.equals("hom nay")) return today;
        return d.startsWith("+")?today.plusDays(positive(d.substring(1))):LocalDate.parse(d);
    }

    LocalTime clock(String s) {
        var m=Commands.TIME.matcher(s.strip());
        check(m.matches(),CAN_GIO_DANG_08_30);
        return LocalTime.of(Integer.parseInt(m.group(1)),m.group(2)==null?0:Integer.parseInt(m.group(2)));
    }

    LocalDateTime at(int i) {
        String s=key(i);
        int cut=s.lastIndexOf(' ');
        check(cut>0,CAN_CA_NGAY_VA_GIO);
        return date(s.substring(0,cut)).atTime(clock(s.substring(cut+1)));
    }

    Instant instant(LocalDateTime t) { return t.atZone(zone).toInstant(); }
    LocalDateTime local(Instant t) { return LocalDateTime.ofInstant(t,zone); }

    String write(String message) {
        changed=true;
        return message;
    }

    String write(String message,Runnable action) {
        actions.add(action);
        return write(message);
    }

    /** Việc chỉ đụng tới lịch nhắc nên trả lại được. */
    void reversible(Runnable action) {
        actions.add(action);
        undoable++;
    }

    void change(Reminder reminder,Runnable action) {
        moved.putIfAbsent(reminder,PlannerUndo.Mark.of(reminder));
        reversible(action);
    }

    boolean reversible() { return actions.size()==undoable; }

    static String code() { return UUID.randomUUID().toString().substring(0,8); }

    void audit(String key,String detail) {
        var log=board.history.computeIfAbsent(fold(key),k->new ArrayList<>());
        log.add(local(now).withNano(0)+" #"+uid+" "+detail);
    }

    static String lines(Collection<?> values) {
        return values.isEmpty()?CHUA_CO_DU_LIEU:values.stream().map(Object::toString).collect(Collectors.joining("\n"));
    }
}
