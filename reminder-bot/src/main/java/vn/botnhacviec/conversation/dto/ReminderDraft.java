package vn.botnhacviec.conversation.dto;

import java.time.*;
import java.util.*;

public record ReminderDraft(long user, String content, LocalDateTime at, String zone, boolean automatic, String token) {}
