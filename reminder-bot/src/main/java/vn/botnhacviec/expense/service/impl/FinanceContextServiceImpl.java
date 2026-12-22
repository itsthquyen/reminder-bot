package vn.botnhacviec.expense.service.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.expense.constants.FinanceContextPatterns;
import vn.botnhacviec.expense.service.FinanceContextService;

@Service
public final class FinanceContextServiceImpl implements FinanceContextService {

    private final JdbcTemplate db;
    private final ObjectMapper json;
    private final CryptoService crypto;
    private final TimeProvider time;

    public FinanceContextServiceImpl(JdbcTemplate db, ObjectMapper json, CryptoService crypto, TimeProvider time) {
        this.db=db;
        this.json=json;
        this.crypto=crypto;
        this.time=time;
    }

    @Override
    public long now() { return time.now().getEpochSecond(); }

    @Override
    public State load(long uid,long account) {
        var rows=db.queryForList("select payload_enc from finance_session where account_id=? and user_id=? and expires_at>?",
                String.class,account,uid,now());
        return rows.isEmpty()?new State():json.readValue(crypto.decryptText(rows.getFirst()),State.class);
    }

    @Override
    public void clear(long account) {
        db.update("delete from finance_session where account_id=?",account);
    }

    @Override
    public void save(long uid,long account,State state) {
        clear(account);
        if(state.budget!=null || state.pending!=null || state.report!=null || state.entry!=0 || state.debt!=0)
            db.update("insert into finance_session(account_id,user_id,payload_enc,expires_at) values(?,?,?,?)",
                    account,uid,crypto.encryptText(json.writeValueAsString(state)),now()+900);
    }

    @Override
    public OutgoingMessage replay(long uid,long account,String id) {
        if(id==null || id.isBlank()) return null;
        var rows=db.queryForList("select result_enc from finance_receipt where account_id=? and user_id=? and source_id=?",
                String.class,account,uid,id);
        return rows.isEmpty()?null:json.readValue(crypto.decryptText(rows.getFirst()),OutgoingMessage.class);
    }

    @Override
    public Ref target(long uid,long account,long nativeId) {
        var targets=db.query("select entry_id,entry_revision from finance_receipt where account_id=? and user_id=? and native_id=? and entry_id is not null and expires_at>?",
                (rs,i)->new Ref(rs.getLong(1),rs.getLong(2)),account,uid,nativeId,now());
        return targets.size()==1?targets.getFirst():null;
    }

    @Override
    public void record(long uid,long account,String id,OutgoingMessage response,Long nativeId,State state) {
        if(id!=null && !id.isBlank())
            db.update("insert into finance_receipt(account_id,user_id,source_id,result_enc,expires_at,next_attempt,native_id,entry_id,entry_revision) values(?,?,?,?,?,?,?,?,?)",
                    account,uid,id,crypto.encryptText(json.writeValueAsString(response)),now()+604800,
                    response.buttons().isEmpty() && FinanceContextPatterns.DA_GHI_TRA_CAP.matcher(response.text()).matches()?now()+90:null,nativeId,
                    state.entry!=0 && state.pending==null?state.entry:null,state.revision);
    }

    @Override
    public void delivered(long account,String source) {
        if(source!=null) db.update("update finance_receipt set next_attempt=null where account_id=? and source_id=?",account,source);
    }

    @Override
    public void expire() {
        db.update("delete from finance_session where expires_at<=?",now());
        db.update("delete from finance_receipt where expires_at<=?",now());
        db.update("delete from finance_proposal where expires_at<=?",now());
    }
}
