package vn.botnhacviec.team.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.config.AppProperties;
import vn.botnhacviec.team.constants.TeamMessages;
import vn.botnhacviec.team.domain.WorkspaceChat;
import vn.botnhacviec.team.repository.WorkspaceChatRepository;
import vn.botnhacviec.team.service.GroupMembershipService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.domain.WorkspaceMember;
import vn.botnhacviec.user.repository.WorkspaceMemberRepository;
import vn.botnhacviec.user.repository.WorkspaceRepository;
import java.time.Instant;
import java.util.Optional;

@Service
public class GroupMembershipServiceImpl implements GroupMembershipService {

    private final WorkspaceRepository workspaces;
    private final WorkspaceMemberRepository members;
    private final WorkspaceChatRepository chats;
    private final TimeProvider time;
    private final AppProperties props;

    public GroupMembershipServiceImpl(WorkspaceRepository workspaces, WorkspaceMemberRepository members,
            WorkspaceChatRepository chats, TimeProvider time, AppProperties props) {
        this.workspaces = workspaces;
        this.members = members;
        this.chats = chats;
        this.time = time;
        this.props = props;
    }

    @Override
    @Transactional
    public Workspace ensureGroup(Channel channel, String chatId, String title, AppUser actor) {
        Instant now = time.now();
        Optional<WorkspaceChat> existing = chats.findByChannelAndExternalChatId(channel, chatId);
        Workspace ws;
        if (existing.isPresent()) {
            WorkspaceChat wc = existing.get();
            wc.setActive(true);
            if (title != null && !title.equals(wc.getTitle())) {
                wc.setTitle(title);
            }
            ws = workspaces.findById(wc.getWorkspaceId()).orElseThrow();
            ws.rename(title);
            ensureMember(ws.getId(), actor.getId(), WorkspaceMember.Role.MEMBER, now);
        } else {
            ws = workspaces.save(new Workspace(Workspace.Type.GROUP, title == null ? TeamMessages.NHOM : title,
                    actor.getId(), props.defaultTimezone(), now));
            chats.save(new WorkspaceChat(ws.getId(), channel, chatId, title, now));
            members.save(new WorkspaceMember(ws.getId(), actor.getId(), WorkspaceMember.Role.OWNER, now));
        }
        return ws;
    }

    @Override
    @Transactional
    public void ensureMember(Long workspaceId, Long userId, WorkspaceMember.Role role, Instant now) {
        if (members.findByWorkspaceIdAndUserId(workspaceId, userId).isEmpty()) {
            members.save(new WorkspaceMember(workspaceId, userId, role, now));
        }
    }

    @Override
    @Transactional
    public void deactivate(Channel channel, String chatId) {
        chats.findByChannelAndExternalChatId(channel, chatId).ifPresent(c -> c.setActive(false));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<WorkspaceChat> chatOf(Long workspaceId) {
        return chats.findFirstByWorkspaceIdAndActiveTrueOrderByIdAsc(workspaceId);
    }
}
