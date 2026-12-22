package vn.botnhacviec.expense.service.impl;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import vn.botnhacviec.account.service.AccountGuardService;
import vn.botnhacviec.channel.ChannelException;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.expense.service.FinanceContextService;
import vn.botnhacviec.expense.service.FinanceReplyDeliveryService;
import vn.botnhacviec.user.repository.ChannelAccountRepository;

@Service
@ConditionalOnProperty(name="app.scheduler.enabled",matchIfMissing=true)
public class FinanceReplyDeliveryServiceImpl implements FinanceReplyDeliveryService {
    private final JdbcTemplate db;
    private final FinanceContextService memory;
    private final ChannelAccountRepository accounts;
    private final ChannelRegistry channels;
    private final TimeProvider time;
    private final AccountGuardService guard;

    public FinanceReplyDeliveryServiceImpl(JdbcTemplate db, FinanceContextService memory, ChannelAccountRepository accounts,
                    ChannelRegistry channels,TimeProvider time,AccountGuardService guard) {
        this.db=db;
        this.memory=memory;
        this.accounts=accounts;
        this.channels=channels;
        this.time=time;
        this.guard=guard;
    }

    private record Retry(long uid,long account,String source) {}

    @Scheduled(fixedDelay=30000)
    public void retry() {
        long now=memory.now();
        var due=db.query("select user_id,account_id,source_id from finance_receipt where next_attempt<=? and attempts<3 and expires_at>? order by next_attempt limit 20",
                (rs,i)->new Retry(rs.getLong(1),rs.getLong(2),rs.getString(3)),now,now);
        for(var r:due) {
            if(db.update("update finance_receipt set next_attempt=?,attempts=attempts+1 where account_id=? and source_id=? and next_attempt<=?",
                    now+120,r.account,r.source,now)==0) continue;
            var account=accounts.findById(r.account).orElse(null);
            if(account==null || account.getUserId()!=r.uid || guard.chatLocked(r.account)) continue;
            var adapter=channels.get(account.getChannel()).orElse(null);
            if(adapter==null || !adapter.canSendNow(account,time.now())) continue;
            var receipt=memory.replay(r.uid,r.account,r.source);
            if(receipt==null) continue;
            try {
                adapter.send(account.getExternalChatId(),receipt);
                memory.delivered(r.account,r.source);
            } catch(ChannelException ignored) {
                // Keep the lease until the next attempt. Never rerun the financial operation.
            }
        }
    }
}
