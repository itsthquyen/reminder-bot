package vn.botnhacviec.team.service;

import vn.botnhacviec.channel.OutgoingMessage;
import java.time.Instant;

/** Nhắn riêng một thành viên của nhóm. */
public interface MemberMessageService {

    /** Bỏ qua khi người đó bị khóa hoặc chưa nhắn riêng với bot. */
    void dm(Long userId, OutgoingMessage m, Instant now);
}
