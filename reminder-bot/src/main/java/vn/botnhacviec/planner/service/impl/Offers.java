package vn.botnhacviec.planner.service.impl;

import java.time.*;
import java.util.*;
import java.util.stream.*;
import org.springframework.stereotype.Component;
import vn.botnhacviec.planner.domain.Board;
import vn.botnhacviec.planner.domain.Board.*;
import vn.botnhacviec.planner.repository.impl.*;
import vn.botnhacviec.planner.constants.Commands;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.repository.ReminderRepository;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.domain.Workspace;
import static vn.botnhacviec.language.utils.ChatLanguage.fold;
import static vn.botnhacviec.planner.service.impl.Turn.*;
import static vn.botnhacviec.planner.constants.OffersText.*;

@Component
public class Offers implements vn.botnhacviec.feature.service.FeatureJob {
    private final PlannerStore store;
    private final vn.botnhacviec.common.TimeProvider clock;
    private final vn.botnhacviec.team.service.TeamNotificationService notifier;
    private final org.springframework.transaction.support.TransactionTemplate tx;
    private final vn.botnhacviec.user.repository.WorkspaceRepository workspaces;

    public Offers(PlannerStore store,vn.botnhacviec.common.TimeProvider clock,
                  vn.botnhacviec.team.service.TeamNotificationService notifier,
                  org.springframework.transaction.support.TransactionTemplate tx,
                  vn.botnhacviec.user.repository.WorkspaceRepository workspaces) {
        this.store=store;
        this.clock=clock;
        this.notifier=notifier;
        this.tx=tx;
        this.workspaces=workspaces;
    }

    public void runDue() {
        Instant now=clock.now();
        for(long ws:store.due(now)) {
            List<String> messages=tx.execute(status->advance(ws,now));
            if(messages!=null && !messages.isEmpty()) notifier.sendToGroup(ws,vn.botnhacviec.channel.OutgoingMessage.of(lines(messages)));
        }
    }

    private List<String> advance(long ws,Instant now) {
        var snapshot=store.lock(ws);
        var zone=workspaces.findById(ws).orElseThrow().zone();
        var messages=new ArrayList<String>();
        boolean changed=false;
        for(var e:snapshot.board().shifts.entrySet()) {
            var shift=e.getValue();
            if(shift.offerUntil==null || shift.offerUntil.isAfter(now)) continue;
            changed=true;
            Rosters.advance(shift,now);
            if(!shift.start.isAfter(now.atZone(zone).toLocalDateTime())) {
                shift.offerUntil=null;
                shift.queue.clear();
                continue;
            }
            while(!shift.queue.isEmpty() && store.role(ws,shift.queue.getFirst()).isEmpty()) shift.queue.removeFirst();
            if(shift.queue.isEmpty()) shift.offerUntil=null;
            else messages.add(e.getKey()+MOI+shift.queue.getFirst()+NHAN_CA_TRONG_30_PHUT);
        }
        if(changed) store.save(ws,snapshot);
        return messages;
    }
}
