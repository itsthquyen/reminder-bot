package vn.botnhacviec.conversation.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.constants.GroupConversationMessages;
import vn.botnhacviec.conversation.service.GroupFeatureReplyService;
import vn.botnhacviec.feature.service.GroupFeatureRouter;

@Service
public class GroupFeatureReplyServiceImpl implements GroupFeatureReplyService {

    private static final Logger log = LoggerFactory.getLogger(GroupFeatureReplyServiceImpl.class);

    private final GroupFeatureRouter features;

    public GroupFeatureReplyServiceImpl(GroupFeatureRouter features) {
        this.features = features;
    }

    @Override
    public boolean answer(IncomingMessage message, String spoken, ChannelAdapter adapter) {
        var result = features.route(message, spoken == null ? message.text() : spoken.strip(), spoken != null);
        if (result.isEmpty()) return false;
        if (result.get().reply() == null) return true;
        String chat = message.externalChatId();
        try {
            if (result.get().image() == null) adapter.send(chat, result.get().reply());
            else adapter.sendPhoto(chat, null, result.get().image(), result.get().reply());
        } catch (RuntimeException e) {
            log.warn("Gửi vào nhóm {} lỗi: {}", chat, e.getMessage());
        }
        return true;
    }

    @Override
    public void press(IncomingMessage callback, ChannelAdapter adapter) {
        var result = features.press(callback);
        if (result.isEmpty()) adapter.acknowledge(callback, GroupConversationMessages.NUT_HET_HAN, null);
        else if (result.get().reply() == null) adapter.acknowledgeTap(callback);
        else adapter.refresh(callback, result.get().reply());
    }
}
