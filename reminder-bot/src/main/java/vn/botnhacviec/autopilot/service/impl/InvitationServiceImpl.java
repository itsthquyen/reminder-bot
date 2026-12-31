package vn.botnhacviec.autopilot.service.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import vn.botnhacviec.autopilot.repository.InvitationRepository;
import vn.botnhacviec.autopilot.utils.AutopilotView;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.service.AutoNotice;
import vn.botnhacviec.feature.service.EntrySavedListener;
import vn.botnhacviec.feature.service.ReminderSavedListener;
import vn.botnhacviec.user.dto.UserContext;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Mời bật phần tự động ngay sau khi người dùng làm được việc đầu tiên, vì không ai tự biết là có phần này.
 * Chỉ mời khi họ vừa nhắn bot, và mỗi người đúng một lần. Tắt bằng AUTOPILOT_INVITE=false.
 */
@Service
@Order(2)
public class InvitationServiceImpl implements EntrySavedListener, ReminderSavedListener {

    private final InvitationRepository invitations;
    private final List<AutoNotice> notices;
    private final TimeProvider time;
    private final boolean enabled;

    public InvitationServiceImpl(InvitationRepository invitations, List<AutoNotice> notices, TimeProvider time,
            @Value("${app.autopilot.invite:true}") boolean enabled) {
        this.invitations = invitations;
        this.notices = notices.stream().filter(n -> n.topic().withAll() && n.available()).sorted(Comparator.comparing(AutoNotice::topic)).toList();
        this.time = time;
        this.enabled = enabled;
    }

    @Override
    public Optional<OutgoingMessage> afterSaved(UserContext context) {
        return invite(context);
    }

    @Override
    public Optional<OutgoingMessage> afterReminder(UserContext context) {
        return invite(context);
    }

    private Optional<OutgoingMessage> invite(UserContext context) {
        if (!enabled) return Optional.empty();
        long userId = context.user().getId();
        var off = notices.stream().filter(n -> !n.on(userId)).toList();
        if (off.isEmpty() || !invitations.claim(userId, time.nowIn(context.user().zone()).toLocalDate())) return Optional.empty();
        return Optional.of(AutopilotView.invite(off, userId));
    }
}
