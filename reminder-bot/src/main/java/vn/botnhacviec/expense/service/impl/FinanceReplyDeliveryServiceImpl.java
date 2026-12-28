package vn.botnhacviec.expense.service.impl;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.ChannelException;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.expense.repository.FinanceReplyDeliveryRepository;
import vn.botnhacviec.expense.service.FinanceContextService;
import vn.botnhacviec.expense.service.FinanceReplyDeliveryService;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.ledger.constants.FinancePolicyConstants;
import vn.botnhacviec.user.repository.ChannelAccountRepository;

@Service
@ConditionalOnProperty(name="app.scheduler.enabled",matchIfMissing=true)
public class FinanceReplyDeliveryServiceImpl implements FinanceReplyDeliveryService {
    private final FinanceReplyDeliveryRepository repository;
    private final FinanceContextService memory;
    private final ChannelAccountRepository accounts;
    private final ChannelRegistry channels;
    private final TimeProvider time;
    private final AccountGuardService guard;

    public FinanceReplyDeliveryServiceImpl(FinanceReplyDeliveryRepository repository, FinanceContextService memory, ChannelAccountRepository accounts,
                    ChannelRegistry channels,TimeProvider time,AccountGuardService guard) {
        this.repository = repository;
        this.memory=memory;
        this.accounts=accounts;
        this.channels=channels;
        this.time=time;
        this.guard=guard;
    }

    @Scheduled(fixedDelay=30000)
    public void retry() {
        long now=memory.now();
        var due=repository.findFinanceReceiptByNextAttemptAndAttemptsAndExpiresAt(now);
        for(var r:due) {
            if(repository.updateFinanceReceiptNextAttemptAttemptsByAccountIdAndSourceIdAndNextAttempt(
                    now+FinancePolicyConstants.RETRY_LEASE_SECONDS, r.account(), r.source(), now)==0) continue;
            var account=accounts.findById(r.account()).orElse(null);
            if(account==null || account.getUserId()!=r.uid() || guard.chatLocked(r.account())) continue;
            var adapter=channels.get(account.getChannel()).orElse(null);
            if(adapter==null || !adapter.canSendNow(account,time.now())) continue;
            var receipt=memory.replay(r.uid(),r.account(),r.source());
            if(receipt==null) continue;
            try {
                adapter.send(account.getExternalChatId(),receipt);
                memory.delivered(r.account(),r.source());
            } catch(ChannelException ignored) {
                // Keep the lease until the next attempt. Never rerun the financial operation.
            }
        }
    }
}
