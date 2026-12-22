package vn.botnhacviec.conversation.repository;

import java.time.*;
import java.util.*;

/** Truy vấn cơ sở dữ liệu của ConversationFocusService. */
public interface ConversationFocusRepository {

    Long countSpendingEntryByUserIdAndId(long uid, long id);

    void findTById(String table, String marks, HashMap<Long,Instant> result, Object[] id);

    Long lockChannelAccountById(long account);

    int insertConversationFocus(long account, long workspace, String payloadEnc, long expires);

    List<String> findPayloadEncOfConversationFocusByAccountIdAndWorkspaceIdAndExpiresAt(long account, long workspace, long expiresAt);

    int deleteConversationFocusByAccountIdAndWorkspaceId(long account, long workspace);

    List<String> lockPayloadEncOfConversationFocusByAccountIdAndWorkspaceIdAndExpiresAt(long account, long workspace, long expiresAt);

    int deleteConversationFocusByExpiresAt(long expiresAt);
}
