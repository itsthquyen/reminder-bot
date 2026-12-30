package vn.botnhacviec.expense.service.impl;

import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.expense.constants.EntryQuickActionConstants;
import vn.botnhacviec.expense.constants.FinanceContextPatterns;
import vn.botnhacviec.expense.repository.FinanceContextRepository;
import vn.botnhacviec.expense.service.FinanceContextService;
import vn.botnhacviec.ledger.dto.EntryReference;
import vn.botnhacviec.ledger.dto.FinanceContext;

import java.util.List;

@Service
public final class FinanceContextServiceImpl implements FinanceContextService {

    private final FinanceContextRepository repository;
    private final ObjectMapper json;
    private final CryptoService crypto;
    private final TimeProvider time;

    public FinanceContextServiceImpl(FinanceContextRepository repository, ObjectMapper json, CryptoService crypto, TimeProvider time) {
        this.repository = repository;
        this.json=json;
        this.crypto=crypto;
        this.time=time;
    }

    @Override
    public long now() { return time.now().getEpochSecond(); }

    @Override
    public FinanceContext load(long uid,long account) {
        var rows=repository.findPayloadEncOfFinanceSessionByAccountIdAndUserIdAndExpiresAt(account, uid, now());
        return rows.isEmpty()?new FinanceContext():json.readValue(crypto.decryptText(rows.getFirst()),FinanceContext.class);
    }

    @Override
    public void clear(long account) {
        repository.deleteFinanceSessionByAccountId(account);
    }

    @Override
    public void save(long uid,long account,FinanceContext state) {
        clear(account);
        if(state.budget!=null || state.pending!=null || state.report!=null || state.entry!=0 || state.debt!=0)
            repository.insertFinanceSession(account, uid, crypto.encryptText(json.writeValueAsString(state)), now()+TalkTimeouts.CONTEXT_SECONDS);
    }

    @Override
    public OutgoingMessage replay(long uid,long account,String id) {
        if(id==null || id.isBlank()) return null;
        var rows=repository.findResultEncOfFinanceReceiptByAccountIdAndUserIdAndSourceId(account, uid, id);
        return rows.isEmpty()?null:json.readValue(crypto.decryptText(rows.getFirst()),OutgoingMessage.class);
    }

    @Override
    public EntryReference target(long uid,long account,long nativeId) {
        var targets=repository.findFinanceReceiptByAccountIdAndUserIdAndNativeId(account, uid, nativeId, now());
        return targets.size()==1?targets.getFirst():null;
    }

    @Override
    public void record(long uid,long account,String id,OutgoingMessage response,Long nativeId,FinanceContext state) {
        if(id!=null && !id.isBlank())
            repository.insertFinanceReceipt(account, uid, id, crypto.encryptText(json.writeValueAsString(response)),
                    now()+TalkTimeouts.REPLAY_SECONDS, quickButtonsOnly(response)
                    && FinanceContextPatterns.DA_GHI_TRA_CAP.matcher(response.text()).matches()?now()+90:null, nativeId, state.entry!=0
                    && state.pending==null?state.entry:null, state.revision);
    }

    /** Tin chỉ có nút sửa nhanh: gửi lại được, không hỏi điều gì đang chờ. */
    private static boolean quickButtonsOnly(OutgoingMessage response) {
        return response.buttons().stream().flatMap(List::stream).allMatch(b->b.data().startsWith(EntryQuickActionConstants.PREFIX));
    }

    @Override
    public void delivered(long account,String source) {
        if(source!=null) repository.updateFinanceReceiptNextAttemptByAccountIdAndSourceId(account, source);
    }

    @Override
    public void expire() {
        repository.deleteFinanceSessionByExpiresAt(now());
        repository.deleteFinanceReceiptByExpiresAt(now());
        repository.deleteFinanceProposalByExpiresAt(now());
    }
}
