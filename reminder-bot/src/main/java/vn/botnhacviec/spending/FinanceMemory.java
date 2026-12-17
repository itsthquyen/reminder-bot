package vn.botnhacviec.spending;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;
import vn.botnhacviec.assistant.CryptoService;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;

import java.util.List;

@Component
final class FinanceMemory {
    record Pending(String action, long target, long revision, long amount, String text, long expires) {}
    record Report(Long trip, String scope, String category, String period) {}
    record Ref(long id, long revision) {}
    static final class State {
        public long debt, entry, revision;
        public String budget;
        public Long wallet;
        public String recentInput;
        public long recentUntil;
        public Pending pending;
        public Report report;
        public List<Ref> shown = List.of();
        void debt(long id) {
            budget=null;
            debt = id;
            entry = 0;
            report = null;
            shown = List.of();
        }
        void entry(long id, long version) {
            debt(0);
            entry = id;
            revision = version;
        }
        void ask(String action,long target,long version,long amount,String text,long now) {
            pending = new Pending(action,target,version,amount,text,now+300);
        }
    }

    private final JdbcTemplate db;
    private final ObjectMapper json;
    private final CryptoService crypto;
    private final TimeProvider time;

    FinanceMemory(JdbcTemplate db, ObjectMapper json, CryptoService crypto, TimeProvider time) {
        this.db=db;
        this.json=json;
        this.crypto=crypto;
        this.time=time;
    }

    long now() { return time.now().getEpochSecond(); }

    State load(long uid,long account) {
        var rows=db.queryForList("select payload_enc from finance_session where account_id=? and user_id=? and expires_at>?",
                String.class,account,uid,now());
        return rows.isEmpty()?new State():json.readValue(crypto.decryptText(rows.getFirst()),State.class);
    }

    void clear(long account) {
        db.update("delete from finance_session where account_id=?",account);
    }

    void save(long uid,long account,State state) {
        clear(account);
        if(state.budget!=null || state.pending!=null || state.report!=null || state.entry!=0 || state.debt!=0)
            db.update("insert into finance_session(account_id,user_id,payload_enc,expires_at) values(?,?,?,?)",
                    account,uid,crypto.encryptText(json.writeValueAsString(state)),now()+900);
    }

    OutgoingMessage replay(long uid,long account,String id) {
        if(id==null || id.isBlank()) return null;
        var rows=db.queryForList("select result_enc from finance_receipt where account_id=? and user_id=? and source_id=?",
                String.class,account,uid,id);
        return rows.isEmpty()?null:json.readValue(crypto.decryptText(rows.getFirst()),OutgoingMessage.class);
    }

    Ref target(long uid,long account,long nativeId) {
        var targets=db.query("select entry_id,entry_revision from finance_receipt where account_id=? and user_id=? and native_id=? and entry_id is not null and expires_at>?",
                (rs,i)->new Ref(rs.getLong(1),rs.getLong(2)),account,uid,nativeId,now());
        return targets.size()==1?targets.getFirst():null;
    }

    void record(long uid,long account,String id,OutgoingMessage response,Long nativeId,State state) {
        if(id!=null && !id.isBlank())
            db.update("insert into finance_receipt(account_id,user_id,source_id,result_enc,expires_at,next_attempt,native_id,entry_id,entry_revision) values(?,?,?,?,?,?,?,?,?)",
                    account,uid,id,crypto.encryptText(json.writeValueAsString(response)),now()+604800,
                    response.buttons().isEmpty() && response.text().matches("(?s)^(?:💸 |💰 )?Đã (?:ghi|trả|cập nhật|sửa).*")?now()+90:null,nativeId,
                    state.entry!=0 && state.pending==null?state.entry:null,state.revision);
    }

    void delivered(long account,String source) {
        if(source!=null) db.update("update finance_receipt set next_attempt=null where account_id=? and source_id=?",account,source);
    }

    void expire() {
        db.update("delete from finance_session where expires_at<=?",now());
        db.update("delete from finance_receipt where expires_at<=?",now());
        db.update("delete from finance_proposal where expires_at<=?",now());
    }
}
