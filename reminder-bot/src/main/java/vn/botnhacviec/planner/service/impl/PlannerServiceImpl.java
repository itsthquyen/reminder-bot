package vn.botnhacviec.planner.service.impl;

import java.time.*;
import java.util.*;
import java.util.stream.*;
import org.springframework.stereotype.Component;
import vn.botnhacviec.planner.domain.Board;
import vn.botnhacviec.planner.domain.Board.*;
import vn.botnhacviec.planner.repository.impl.*;
import vn.botnhacviec.planner.constants.Commands;
import vn.botnhacviec.planner.dto.PlannerOutcome;
import vn.botnhacviec.planner.dto.PlannerOutcome.State;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.repository.ReminderRepository;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.domain.Workspace;
import static vn.botnhacviec.language.utils.ChatLanguage.fold;
import static vn.botnhacviec.planner.service.impl.Turn.*;
import static vn.botnhacviec.planner.constants.PlannerServiceImplText.*;

@org.springframework.stereotype.Service
public class PlannerServiceImpl implements vn.botnhacviec.planner.service.PlannerService {
    private final PlannerStore store;
    private final Agenda agenda;
    private final Projects projects;
    private final Finances finances;
    private final Home home;
    private final Rosters rosters;
    private final Teams teams;
    private final vn.botnhacviec.common.TimeProvider clock;
    private final vn.botnhacviec.user.repository.WorkspaceRepository workspaces;
    private final org.springframework.transaction.support.TransactionTemplate tx;
    private final Rewind rewind;
    private static final Duration TTL=Duration.ofMinutes(10);
    @org.springframework.beans.factory.annotation.Value("${app.planner.enabled:true}")
    private boolean enabled;

    public PlannerServiceImpl(PlannerStore store,Agenda agenda,Projects projects,Finances finances,Home home,
                              Rosters rosters,Teams teams,Rewind rewind,vn.botnhacviec.common.TimeProvider clock,
                              vn.botnhacviec.user.repository.WorkspaceRepository workspaces,
                              org.springframework.transaction.support.TransactionTemplate tx) {
        this.store=store;
        this.agenda=agenda;
        this.projects=projects;
        this.finances=finances;
        this.home=home;
        this.rosters=rosters;
        this.teams=teams;
        this.rewind=rewind;
        this.clock=clock;
        this.workspaces=workspaces;
        this.tx=tx;
    }

    @Override
    public String answer(UserContext user,Workspace group,String chat,String input) {
        var outcome=run(user,group,chat,input);
        return outcome==null?null:outcome.typed();
    }

    @Override
    public PlannerOutcome run(UserContext user,Workspace group,String chat,String input) {
        if(!enabled) return group==null?null:shown(DA_TAT_KE_HOACH);
        return guarded(CHUA_LUU,()->{
            String cmd=group==null?command(input):input.strip();
            if(cmd==null) return null;
            if(cmd.isEmpty() || cmd.equals("?")) return shown(help(user,group));
            check(cmd.length()<=900,LENH_QUA_DAI);
            return tx.execute(status->route(user,group,chat,cmd));
        });
    }

    @Override
    public PlannerOutcome undo(UserContext user,Workspace group,String chat,long scope,String code) {
        return guarded("",()->tx.execute(status->{
            Workspace ws=group!=null?group:scope==0?user.personal():member(user,scope);
            var snapshot=store.lock(ws.getId());
            var t=new Turn(user,ws,snapshot.board(),clock.now(),"");
            check(!t.group || !store.role(t.ws,t.uid).isEmpty(),KHONG_CO_QUYEN_NHOM);
            return new PlannerOutcome(State.CANCELLED,rewind.apply(t,chat,code,snapshot.revision()),scope,0,null);
        }));
    }

    private PlannerOutcome guarded(String suffix,java.util.function.Supplier<PlannerOutcome> work) {
        try {
            return work.get();
        } catch(Rejected e) {
            return PlannerOutcome.rejected(e.getMessage()+suffix);
        } catch(IllegalArgumentException | ArithmeticException | DateTimeException | IndexOutOfBoundsException e) {
            return PlannerOutcome.rejected(SAI_DINH_DANG_CHUA_LUU_GO_PLAN);
        } catch(org.springframework.dao.DataIntegrityViolationException e) {
            return PlannerOutcome.rejected(KHONG_LUU_DUOC_KIEM_TRA_KHOA_SO);
        }
    }

    private static PlannerOutcome shown(String text) {
        return new PlannerOutcome(State.SHOWN,text,0,0,null);
    }

    private Workspace member(UserContext user,long id) {
        check(!store.role(id,user.user().getId()).isBlank(),KHONG_CO_QUYEN_NHOM);
        return need(workspaces.findById(id).orElse(null));
    }

    private String command(String input) {
        if(input.equalsIgnoreCase("/plan")) return "";
        if(input.regionMatches(true,0,"/plan ",0,6)) {
            String explicit=input.substring(6).strip();
            return Objects.requireNonNullElse(Commands.natural(explicit),explicit);
        }
        if(input.contains("|")) {
            int id=Commands.number(input.split(Commands.SPLIT,2)[0]);
            if(id>=68 && id<=117) return input;
        }
        return Commands.natural(input);
    }

    private String help(UserContext user,Workspace group) {
        var list=new ArrayList<String>();
        list.add(MA_BAN+user.user().getId()+(group==null?"":NHOM+group.getId()));
        list.add(DUNG_PLAN_TEN_THAM_SO_HOAC_PLAN);
        for(int n=68;n<=117;n++) if(group==null || n>=106 && n<=116 || n>=98 && n<=101)
            list.add(n+" "+Commands.EXAMPLES.get(n-68));
        return lines(list);
    }

    private PlannerOutcome route(UserContext user,Workspace group,String chat,String cmd) {
        Workspace ws=group==null?user.personal():group;
        long via=0;
        if(group==null && cmd.startsWith("@")) {
            int end=cmd.indexOf(' ');
            check(end>1,THIEU_MA_NHOM_HOAC_LENH);
            via=Long.parseLong(cmd.substring(1,end));
            ws=member(user,via);
            cmd=cmd.substring(end+1).strip();
        }
        long scope=ws.getId(),account=user.account().getId();
        var snapshot=store.lock(scope);
        var now=clock.now();
        Draft draft=store.draft(account,scope,now).filter(d->d.user()==user.user().getId() && d.chat().equals(chat)).orElse(null);
        if(cmd.startsWith("~")) {
            if(draft==null || group!=null) return null;
            cmd=cmd.equals("~thoi")?"huy":Commands.follow(draft.command(),cmd.substring(1));
            if(cmd==null) return null;
        }
        String normalized=fold(cmd);
        if(Set.of("huy","thoi").contains(normalized)) {
            if(draft!=null) store.clear(account,scope);
            return new PlannerOutcome(State.CANCELLED,DA_HUY_KHONG_THAY_DOI_DU_LIEU,via,0,null);
        }
        boolean save=normalized.startsWith("luu ");
        if(save) {
            check(draft!=null && normalized.equals("luu "+draft.code()),MA_SAI_HET_HAN_HOAC_DA_DUNG);
            cmd=draft.command();
        } else if(normalized.startsWith("sua|")) {
            check(draft!=null,KHONG_CON_BAN_NHAP);
            cmd=edit(draft.command(),cmd);
        } else if(normalized.equals("xem lai")) {
            check(draft!=null,KHONG_CON_BAN_NHAP);
            cmd=draft.command();
        }
        var t=new Turn(user,ws,snapshot.board(),now,cmd);
        t.privateChannel=group==null;
        verify(t);
        Board before=save?store.copy(snapshot.board()):null;
        String message=run(t);
        check(message.length()<3300,KET_QUA_DAI_HAY_THU_HEP_PHAM);
        if(!t.changed) return new PlannerOutcome(State.SHOWN,message,via,t.id,null);
        String proof=message+t.proof;
        if(save) {
            check(draft.revision()==snapshot.revision() && draft.preview().equals(proof)
                    && draft.day().equals(t.today),DU_LIEU_DA_DOI_VUI_LONG_XEM);
            store.clear(account,scope);
            t.actions.forEach(Runnable::run);
            String label=t.has(1)?t.key(1):t.args[0];
            t.audit(label,message);
            store.save(scope,snapshot);
            return new PlannerOutcome(State.SAVED,DA_LUU+message+t.result,via,t.id,rewind.remember(t,chat,before,snapshot.revision()+1,label));
        }
        String code=code();
        store.draft(account,scope,now.plus(TTL),new Draft(code,cmd,proof,snapshot.revision(),t.uid,chat,t.today));
        return new PlannerOutcome(State.PREVIEW,XEM_TRUOC+message,via,t.id,code);
    }

    private String edit(String previous,String input) {
        String[] fields=previous.split(Commands.SPLIT,-1);
        String[] edit=input.split(Commands.SPLIT,-1);
        check(edit.length==3 && positive(edit[1])<=fields.length,CHON_SO_O_TU_1);
        int index=positive(edit[1]);
        if(index==fields.length) fields=Arrays.copyOf(fields,index+1);
        fields[index]=edit[2];
        return String.join("|",fields);
    }

    private void verify(Turn t) {
        check(t.id>=68 && t.id<=117 || t.id==67 && t.key(0).equals("67"),GO_PLAN_DE_XEM_VI_DU);
        if(t.group) {
            String role=store.role(t.ws,t.uid);
            check(!role.isEmpty() && (t.id>=106 && t.id<=116 || t.id>=98 && t.id<=101),KHONG_HO_TRO_TRONG_NHOM);
            t.admin=Set.of("OWNER","ADMIN").contains(role);
        } else check(t.id<106 || t.id>=116,CAN_MA_NHOM_VI_DU_PLAN_12);
    }

    private String run(Turn t) {
        if(t.id<=77) return agenda.handle(t);
        if(t.id<=87) return projects.handle(t);
        if(t.id<=97) return finances.handle(t);
        if(t.id<=105) return home.handle(t);
        if(t.id<=110) return rosters.handle(t);
        return teams.handle(t);
    }
}
