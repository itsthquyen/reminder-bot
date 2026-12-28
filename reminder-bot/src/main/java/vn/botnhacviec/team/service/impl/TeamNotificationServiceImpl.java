package vn.botnhacviec.team.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.team.domain.WorkspaceChat;
import vn.botnhacviec.team.service.TeamNotificationService;
import vn.botnhacviec.team.service.TeamService;

import java.util.Optional;

@Service
public class TeamNotificationServiceImpl implements TeamNotificationService {

    private static final Logger log = LoggerFactory.getLogger(TeamNotificationServiceImpl.class);

    private final TeamService team;
    private final ChannelRegistry channels;

    public TeamNotificationServiceImpl(TeamService team, ChannelRegistry channels) {
        this.team = team;
        this.channels = channels;
    }

    @Override
    public String nameOf(Long userId) {
        return team.nameOf(userId);
    }

    @Override
    public boolean sendToGroup(Long workspaceId, OutgoingMessage m) {
        Optional<WorkspaceChat> chat = team.chatOf(workspaceId);
        if (chat.isEmpty()) {
            return false;
        }
        Optional<ChannelAdapter> adapter = channels.get(chat.get().getChannel());
        if (adapter.isEmpty()) {
            return false;
        }
        try {
            adapter.get().send(chat.get().getExternalChatId(), m);
            return true;
        } catch (RuntimeException e) {
            log.warn("Gửi tin vào nhóm {} lỗi: {}", workspaceId, e.getMessage());
            return false;
        }
    }
}
