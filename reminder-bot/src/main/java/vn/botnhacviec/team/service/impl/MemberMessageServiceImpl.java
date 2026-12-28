package vn.botnhacviec.team.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import vn.botnhacviec.team.service.MemberMessageService;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.domain.ChannelAccount;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.messaging.service.MessageSendingService;
import vn.botnhacviec.user.repository.ChannelAccountRepository;
import java.time.Instant;
import java.util.Optional;

@Service
public class MemberMessageServiceImpl implements MemberMessageService {

    private static final Logger log = LoggerFactory.getLogger(MemberMessageServiceImpl.class);

    private final ChannelAccountRepository accounts;
    private final ChannelRegistry channels;
    private final MessageSendingService sender;
    private final AccountGuardService guard;

    public MemberMessageServiceImpl(ChannelAccountRepository accounts, ChannelRegistry channels,
            MessageSendingService sender, AccountGuardService guard) {
        this.accounts = accounts;
        this.channels = channels;
        this.sender = sender;
        this.guard = guard;
    }

    @Override
    public void dm(Long userId, OutgoingMessage m, Instant now) {
        for (ChannelAccount acc : accounts.findByUserIdOrderByPrimaryDescIdAsc(userId)) {
            if (guard.chatLocked(acc.getId())) continue;
            Optional<ChannelAdapter> a = channels.get(acc.getChannel());
            if (a.isPresent() && a.get().canSendNow(acc, now)) {
                try {
                    sender.send(a.get(), acc.getExternalChatId(), acc.getId(), m);
                    return;
                } catch (RuntimeException e) {
                    log.warn("Nhắn riêng báo trễ hạn lỗi: {}", e.getMessage());
                }
            }
        }
    }
}
