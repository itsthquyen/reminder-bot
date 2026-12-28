package vn.botnhacviec.reminder.service;

import vn.botnhacviec.channel.OutgoingMessage;

/** Nhắc việc nhóm ngay trong nhóm khi người được giao chưa nhắn riêng với bot. Gói nhóm cài đặt interface này. */
public interface GroupReminderSender {

    /** Tên để gọi người được nhắc. */
    String nameOf(Long userId);

    /** @return false nếu nhóm không còn hoặc không gửi được */
    boolean sendToGroup(Long workspaceId, OutgoingMessage message);
}
