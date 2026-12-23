package vn.botnhacviec.conversation.dto;

import java.time.Instant;
import java.util.Map;

public record PendingDeletion(String token, Map<Long, Instant> versions) {}
