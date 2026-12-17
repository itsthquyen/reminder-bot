package vn.botnhacviec.team;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.channel.OutgoingMessage;

import java.util.Optional;

/** Gửi tin vào nhóm chat của một workspace nhóm. */
@Component
public class TeamNotifier {

    private static final Logger log = LoggerFactory.getLogger(TeamNotifier.class);

    private final TeamService team;
    private final ChannelRegistry channels;

    public TeamNotifier(TeamService team, ChannelRegistry channels) {
        this.team = team;
        this.channels = channels;
    }

    /** @return true nếu gửi được */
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
