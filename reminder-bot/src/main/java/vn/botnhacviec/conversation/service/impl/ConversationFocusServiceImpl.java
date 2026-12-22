package vn.botnhacviec.conversation.service.impl;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.conversation.constants.FocusSlot;
import vn.botnhacviec.conversation.repository.ConversationFocusRepository;
import vn.botnhacviec.conversation.service.ConversationFocusService;

@Service
public class ConversationFocusServiceImpl implements ConversationFocusService {
    private final ConversationFocusRepository repository;
    private final TimeProvider time;
    private final CryptoService crypto;
    private final ObjectMapper json;

    public ConversationFocusServiceImpl(ConversationFocusRepository repository,TimeProvider time,CryptoService crypto,ObjectMapper json) {
        this.repository = repository;
        this.time=time;
        this.crypto=crypto;
        this.json=json;
    }

    @Override
    public boolean hasEntry(long uid,long id) {
        return repository.countSpendingEntryByUserIdAndId(uid, id)>0;
    }

    @Override
    public java.util.Map<Long,java.time.Instant> versions(long account,boolean reminder,java.util.List<Long> ids) {
        var result=new java.util.HashMap<Long,java.time.Instant>();
        if(ids.isEmpty()) return result;
        var args=new java.util.ArrayList<>(ids);
        args.add(account);
        String table=reminder?"reminder":"note";
        String marks=String.join(",",java.util.Collections.nCopies(ids.size(),"?"));
        repository.findTById(table, marks, result, args.toArray());
        return result;
    }

    @Override
    @Transactional
    public void put(long account,long workspace,Object value,long expires) {
        repository.lockChannelAccountById(account);
        clear(account,workspace);
        repository.insertConversationFocus(account, workspace, crypto.encryptText(json.writeValueAsString(value)), expires);
    }

    @Override
    public <T> T get(long account,long workspace,Class<T> type) {
        var rows=repository.findPayloadEncOfConversationFocusByAccountIdAndWorkspaceIdAndExpiresAt(account, workspace, time.now().getEpochSecond());
        return rows.isEmpty()?null:json.readValue(crypto.decryptText(rows.getFirst()),type);
    }

    @Override
    public void clear(long account,long workspace) {
        repository.deleteConversationFocusByAccountIdAndWorkspaceId(account, workspace);
    }

    @Override
    @Transactional
    public boolean consume(long account,long workspace,Object expected) {
        var rows=repository.lockPayloadEncOfConversationFocusByAccountIdAndWorkspaceIdAndExpiresAt(account, workspace, time.now().getEpochSecond());
        if(rows.isEmpty() || !expected.equals(json.readValue(crypto.decryptText(rows.getFirst()),expected.getClass()))) return false;
        clear(account,workspace);
        return true;
    }

    @Override
    @Scheduled(fixedDelay=300000)
    public void expire() {
        repository.deleteConversationFocusByExpiresAt(time.now().getEpochSecond());
    }

    @Override
    @Transactional
    public void put(long account, FocusSlot slot, Object value, long expires) { put(account, slot.key(), value, expires); }

    @Override
    public <T> T get(long account, FocusSlot slot, Class<T> type) { return get(account, slot.key(), type); }

    @Override
    public void clear(long account, FocusSlot slot) { clear(account, slot.key()); }

    @Override
    @Transactional
    public boolean consume(long account, FocusSlot slot, Object expected) { return consume(account, slot.key(), expected); }
}
