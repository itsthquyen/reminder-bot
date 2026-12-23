package vn.botnhacviec.conversation.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import vn.botnhacviec.account.service.AccountGuardService;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.conversation.constants.NotificationMessages;
import vn.botnhacviec.conversation.service.MessageSendingService;
import vn.botnhacviec.conversation.service.UserNotificationService;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.user.repository.ChannelAccountRepository;

import java.util.Optional;

@Service
public class UserNotificationServiceImpl implements UserNotificationService {

    private static final Logger log = LoggerFactory.getLogger(UserNotificationServiceImpl.class);

    private final ChannelAccountRepository accounts;
    private final ChannelRegistry channels;
    private final MessageSendingService sender;
    private final AccountGuardService guard;
    private final TimeProvider time;
    private final FeatureContextService contexts;

    public UserNotificationServiceImpl(ChannelAccountRepository accounts, ChannelRegistry channels, MessageSendingService sender,
                                       AccountGuardService guard, TimeProvider time, FeatureContextService contexts) {
        this.accounts = accounts;
        this.channels = channels;
        this.sender = sender;
        this.guard = guard;
        this.time = time;
        this.contexts = contexts;
    }

    @Override
    public boolean send(long userId, OutgoingMessage message) {
        return deliver(userId, message).isPresent();
    }

    @Override
    public boolean send(long userId, OutgoingMessage message, FeatureKind kind, String step, String value) {
        var account = deliver(userId, message);
        account.ifPresent(id -> contexts.open(id, kind, step, value));
        return account.isPresent();
    }

    /** Tài khoản đã nhận được tin, rỗng nếu không gửi được qua kênh nào. */
    private Optional<Long> deliver(long userId, OutgoingMessage message) {
        if (guard.suspended(userId)) return Optional.empty();
        for (var account : accounts.findByUserIdOrderByPrimaryDescIdAsc(userId)) {
            var adapter = channels.get(account.getChannel());
            if (adapter.isEmpty() || !adapter.get().canSendNow(account, time.now())) continue;
            try {
                sender.send(adapter.get(), account.getExternalChatId(), account.getId(),
                        guard.chatLocked(account.getId()) ? OutgoingMessage.of(NotificationMessages.LOCKED) : message);
                return Optional.of(account.getId());
            } catch (RuntimeException e) {
                log.warn("Gửi tin chủ động qua {} lỗi: {}", account.getChannel(), e.getMessage());
            }
        }
        return Optional.empty();
    }
}
