package vn.botnhacviec.reminder.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.ChannelException;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.domain.ChannelAccount;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.messaging.service.MessageSendingService;
import vn.botnhacviec.reminder.constants.ReminderDeliveryMessages;
import vn.botnhacviec.reminder.dto.Delivery;
import vn.botnhacviec.reminder.dto.DeliveryAttempt;
import vn.botnhacviec.reminder.service.DeliverySendingService;
import vn.botnhacviec.reminder.service.GroupReminderSender;
import vn.botnhacviec.user.repository.ChannelAccountRepository;
import java.util.ArrayList;
import java.util.Optional;

@Service
public class DeliverySendingServiceImpl implements DeliverySendingService {

    private static final Logger log = LoggerFactory.getLogger(DeliverySendingServiceImpl.class);

    private final ChannelAccountRepository accounts;
    private final ChannelRegistry channels;
    private final TransactionTemplate tx;
    private final MessageSendingService sender;
    private final GroupReminderSender group;
    private final AccountGuardService guard;

    public DeliverySendingServiceImpl(ChannelAccountRepository accounts, ChannelRegistry channels, TransactionTemplate tx,
            MessageSendingService sender, GroupReminderSender group, AccountGuardService guard) {
        this.accounts = accounts;
        this.channels = channels;
        this.tx = tx;
        this.sender = sender;
        this.group = group;
        this.guard = guard;
    }

    @Override
    public Decision<Boolean> send(Delivery job) {
        job.attempts = new ArrayList<>();
        job.sent = false;
        job.temporary = false;
        for (ChannelAccount acc : job.s.accounts()) {
            Optional<ChannelAdapter> adapter = channels.get(acc.getChannel());
            if (adapter.isEmpty() || !adapter.get().canSendNow(acc, job.now)) {
                continue;
            }
            try {
                sender.send(adapter.get(), acc.getExternalChatId(), acc.getId(), guard.chatLocked(acc.getId())
                        ? OutgoingMessage.of(ReminderDeliveryMessages.CO_LOI_NHAC_DEN_GIO) : job.msg);
                job.attempts.add(new DeliveryAttempt(acc.getId(), true, null));
                job.sent = true;
                break;
            } catch (ChannelException e) {
                job.attempts.add(new DeliveryAttempt(acc.getId(), false, e.kind() + ": " + e.getMessage()));
                if (e.kind() == ChannelException.Kind.BLOCKED) {
                    tx.executeWithoutResult(st -> accounts.findById(acc.getId()).ifPresent(a -> a.setBlocked(true)));
                } else if (e.kind() == ChannelException.Kind.TEMPORARY) {
                    job.temporary = true;
                }
                log.warn("Gửi nhắc {} qua {} lỗi: {}", job.reminderId, acc.getChannel(), e.getMessage());
            } catch (RuntimeException e) {
                job.attempts.add(new DeliveryAttempt(acc.getId(), false, e.toString()));
                job.temporary = true;
                log.error("Lỗi không mong đợi khi gửi nhắc {}", job.reminderId, e);
            }
        }
        // Việc nhóm mà người được giao chưa nhắn riêng với bot → nhắc trong nhóm, có gọi tên
        if (!job.sent && job.r.getGroupTaskId() != null) {
            OutgoingMessage inGroup = new OutgoingMessage(ReminderDeliveryMessages.OI.formatted(group.nameOf(job.user.getId()), job.msg.text()),
                    job.msg.buttons());
            if (group.sendToGroup(job.r.getWorkspaceId(), inGroup)) {
                job.attempts.add(new DeliveryAttempt(null, true, ReminderDeliveryMessages.GUI_TRONG_NHOM));
                job.sent = true;
            }
        }
        if (job.attempts.isEmpty()) {
            job.attempts.add(new DeliveryAttempt(null, false, ReminderDeliveryMessages.KHONG_CO_KENH_NAO_NHAN));
        }
        return Decision.next();
    }
}
