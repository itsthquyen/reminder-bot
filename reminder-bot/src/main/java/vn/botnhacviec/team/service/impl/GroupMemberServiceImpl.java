package vn.botnhacviec.team.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.team.domain.WorkspaceChat;
import vn.botnhacviec.team.dto.GroupMember;
import vn.botnhacviec.team.repository.WorkspaceChatRepository;
import vn.botnhacviec.team.service.GroupMemberService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.domain.WorkspaceMember;
import vn.botnhacviec.user.repository.AppUserRepository;
import vn.botnhacviec.user.repository.ChannelAccountRepository;
import vn.botnhacviec.user.repository.WorkspaceMemberRepository;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class GroupMemberServiceImpl implements GroupMemberService {

    private static final String AT = "@";

    private final WorkspaceChatRepository chats;
    private final WorkspaceMemberRepository members;
    private final AppUserRepository users;
    private final ChannelAccountRepository accounts;

    public GroupMemberServiceImpl(WorkspaceChatRepository chats, WorkspaceMemberRepository members, AppUserRepository users,
            ChannelAccountRepository accounts) {
        this.chats = chats;
        this.members = members;
        this.users = users;
        this.accounts = accounts;
    }

    @Override
    public Optional<Long> group(Channel channel, String chatId) {
        return chats.findByChannelAndExternalChatId(channel, chatId).map(WorkspaceChat::getWorkspaceId);
    }

    @Override
    public List<GroupMember> members(long workspaceId) {
        return members.findByWorkspaceId(workspaceId).stream().map(WorkspaceMember::getUserId).map(users::findById).flatMap(Optional::stream)
                .filter(u -> u.getDisplayName() != null && !u.getDisplayName().isBlank()).sorted(Comparator.comparing(AppUser::getId))
                        .map(u -> new GroupMember(u.getId(), u.getDisplayName())).toList();
    }

    @Override
    public Optional<GroupMember> find(long workspaceId, String name) {
        var all = members(workspaceId);
        if (name.startsWith(AT)) return all.stream().filter(m -> accounts.findByUserIdOrderByPrimaryDescIdAsc(m.userId()).stream()
                .anyMatch(a -> name.substring(1).equalsIgnoreCase(a.getUsername()))).findFirst();
        String wanted = ChatLanguage.fold(name);
        // “Lan” tìm được “Nguyễn Thị Lan”, nhưng hai người cùng khớp thì không đoán
        var exact = all.stream().filter(m -> ChatLanguage.fold(m.name()).equals(wanted)).toList();
        var last = all.stream().filter(m -> ChatLanguage.fold(m.name()).endsWith(" " + wanted)).toList();
        return exact.size() == 1 ? Optional.of(exact.getFirst()) : exact.isEmpty() && last.size() == 1 ? Optional.of(last.getFirst()) : Optional.empty();
    }
}
