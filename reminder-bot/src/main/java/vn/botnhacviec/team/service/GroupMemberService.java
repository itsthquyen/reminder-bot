package vn.botnhacviec.team.service;

import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.team.dto.GroupMember;

import java.util.List;
import java.util.Optional;

/** Những người trong nhóm mà bot biết: đã từng nhắn lệnh, bấm nút hoặc được giao việc. Nền tảng không cho bot lấy danh sách đủ. */
public interface GroupMemberService {

    /** Mã nhóm trong dữ liệu; rỗng nếu nhóm chưa dùng tính năng nào. */
    Optional<Long> group(Channel channel, String chatId);

    List<GroupMember> members(long workspaceId);

    /** Tìm theo tên hiển thị hoặc @tên. */
    Optional<GroupMember> find(long workspaceId, String name);
}
