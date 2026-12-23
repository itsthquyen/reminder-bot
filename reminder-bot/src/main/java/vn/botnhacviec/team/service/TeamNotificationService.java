package vn.botnhacviec.team.service;

import vn.botnhacviec.channel.OutgoingMessage;

/** Gửi tin vào nhóm chat của một workspace nhóm. */
public interface TeamNotificationService {

    /** @return true nếu gửi được */
    boolean sendToGroup(Long workspaceId, OutgoingMessage m);
}
