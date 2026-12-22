package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.constants.FocusSlot;

public interface ConversationFocusService {

    boolean hasEntry(long uid,long id);

    java.util.Map<Long,java.time.Instant> versions(long account,boolean reminder,java.util.List<Long> ids);

    void put(long account, FocusSlot slot, Object value, long expires);

    void put(long account,long workspace,Object value,long expires);

    <T> T get(long account, FocusSlot slot, Class<T> type);

    <T> T get(long account,long workspace,Class<T> type);

    void clear(long account, FocusSlot slot);

    void clear(long account,long workspace);

    boolean consume(long account, FocusSlot slot, Object expected);

    boolean consume(long account,long workspace,Object expected);

    void expire();
}
