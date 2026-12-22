package vn.botnhacviec.conversation.service;

public interface ConversationFocusService {

    boolean hasEntry(long uid,long id);

    java.util.Map<Long,java.time.Instant> versions(long account,boolean reminder,java.util.List<Long> ids);

    void put(long account,long workspace,Object value,long expires);

    <T> T get(long account,long workspace,Class<T> type);

    void clear(long account,long workspace);

    boolean consume(long account,long workspace,Object expected);

    void expire();
}
