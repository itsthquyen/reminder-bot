package vn.botnhacviec.conversation.dto;

import java.time.*;
import java.util.*;

/** Mục vừa tạo hoặc vừa sửa trong chat này. last: R lịch, S thu chi, D nợ. */
public record RecentItem(Long reminder, Long entry, Long note, String last, long at) {}
