package vn.botnhacviec.conversation.dto;

import java.time.*;
import java.util.*;

/** Các lời nhắc vừa gửi trong ít phút gần đây. */
public record FiredReminders(List<Long> ids, long at) {}
