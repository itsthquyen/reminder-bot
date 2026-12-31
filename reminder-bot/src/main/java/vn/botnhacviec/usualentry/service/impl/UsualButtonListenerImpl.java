package vn.botnhacviec.usualentry.service.impl;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.service.EntrySavedListener;
import vn.botnhacviec.messaging.utils.ReplyBuilder;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.usualentry.constants.UsualEntryMessages;
import vn.botnhacviec.usualentry.service.UsualEntryService;

import java.util.Optional;

/** Một khoản vừa thành khoản quen: báo một lần và đặt nút lên bàn phím. Kênh không có nút thì thôi. */
@Service
@Order(3)
public class UsualButtonListenerImpl implements EntrySavedListener {

    private final UsualEntryService usual;
    private final ChannelRegistry channels;
    private final TimeProvider time;

    public UsualButtonListenerImpl(UsualEntryService usual, ChannelRegistry channels, TimeProvider time) {
        this.usual = usual;
        this.channels = channels;
        this.time = time;
    }

    @Override
    public Optional<OutgoingMessage> afterSaved(UserContext context) {
        if (channels.get(context.account().getChannel()).filter(ChannelAdapter::supportsButtons).isEmpty()) return Optional.empty();
        var fresh = usual.claimNewButtons(context.user().getId(), time.nowIn(context.user().zone()));
        return fresh.isEmpty() ? Optional.empty()
                : Optional.of(ReplyBuilder.menu(UsualEntryMessages.NEW_BUTTON.formatted(String.join(UsualEntryMessages.BETWEEN, fresh))));
    }
}
