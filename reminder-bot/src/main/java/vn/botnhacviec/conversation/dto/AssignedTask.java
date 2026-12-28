package vn.botnhacviec.conversation.dto;

import java.time.Instant;

/** Việc nhóm vừa giao, để câu "dời sang mai" ngay sau đó nói đúng việc này. */
public record AssignedTask(long id, Instant deadline) {
}
