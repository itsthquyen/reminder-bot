package vn.botnhacviec.conversation.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ShownItems(boolean reminder, List<Long> ids, ItemEditStep step, Instant until, PendingDeletion deletion,Map<Long,Instant> versions) {
    public ShownItems(boolean reminder,List<Long> ids,ItemEditStep step,Instant until,PendingDeletion deletion) {
        this(reminder,ids,step,until,deletion,null);
    }
}
