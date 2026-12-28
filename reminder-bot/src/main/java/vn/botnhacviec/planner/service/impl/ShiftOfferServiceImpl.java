package vn.botnhacviec.planner.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.planner.repository.PlannerBoardRepository;
import vn.botnhacviec.planner.service.ShiftOfferService;
import vn.botnhacviec.planner.utils.ShiftQueue;
import vn.botnhacviec.team.service.TeamNotificationService;
import vn.botnhacviec.user.repository.WorkspaceRepository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static vn.botnhacviec.planner.constants.OffersText.*;
import static vn.botnhacviec.planner.utils.PlannerInput.*;

@Service
public class ShiftOfferServiceImpl implements ShiftOfferService {
    private final PlannerBoardRepository store;
    private final TimeProvider clock;
    private final TeamNotificationService notifier;
    private final TransactionTemplate tx;
    private final WorkspaceRepository workspaces;

    public ShiftOfferServiceImpl(PlannerBoardRepository store,TimeProvider clock,
                  TeamNotificationService notifier,
                  TransactionTemplate tx,
                  WorkspaceRepository workspaces) {
        this.store=store;
        this.clock=clock;
        this.notifier=notifier;
        this.tx=tx;
        this.workspaces=workspaces;
    }

    @Override
    public void advanceDue() {
        Instant now=clock.now();
        for(long ws:store.due(now)) {
            List<String> messages=tx.execute(status->advance(ws,now));
            if(messages!=null && !messages.isEmpty()) notifier.sendToGroup(ws,OutgoingMessage.of(lines(messages)));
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
            ShiftQueue.advance(shift,now);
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
