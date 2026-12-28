package vn.botnhacviec.planner.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.ObjectMapper;
import vn.botnhacviec.account.utils.SessionTokens;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.planner.domain.Board;
import vn.botnhacviec.planner.domain.Board.Draft;
import vn.botnhacviec.planner.domain.PlannerSnapshot;
import vn.botnhacviec.planner.repository.PlannerBoardRepository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
public class PlannerBoardRepositoryImpl implements PlannerBoardRepository {
    private final JdbcTemplate db;
    private final CryptoService crypto;
    private final ObjectMapper mapper;

    public PlannerBoardRepositoryImpl(JdbcTemplate db,CryptoService crypto,ObjectMapper mapper) {
        this.db=db;
        this.crypto=crypto;
        this.mapper=mapper;
    }

    @Override
    public PlannerSnapshot lock(long workspace) {
        db.queryForObject("select id from workspace where id=? for update",Long.class,workspace);
        return db.query("select revision,payload from planner_board where workspace_id=?",
                (r,i)->new PlannerSnapshot(r.getLong(1),read(r.getString(2),Board.class)),workspace)
                .stream().findFirst().orElseGet(()->new PlannerSnapshot(0,new Board()));
    }

    private <T> T read(String payload,Class<T> type) {
        return mapper.readValue(crypto.decryptText(payload),type);
    }

    @Override
    public List<Long> due(Instant now) {
        db.update("delete from planner_draft where expires<=?",now.getEpochSecond());
        db.update("delete from planner_talk where expires<=?",now.getEpochSecond());
        return db.queryForList("select workspace_id from planner_board where next_offer<=? order by next_offer limit 100",
                Long.class,now.getEpochSecond());
    }

    @Override
    public void save(long workspace,PlannerSnapshot data) {
        String payload=crypto.encryptText(mapper.writeValueAsString(data.board()));
        if(data.revision()==0) db.update("insert into planner_board(workspace_id,revision,payload) values (?,1,?)",workspace,payload);
        else db.update("update planner_board set revision=revision+1,payload=? where workspace_id=?",payload,workspace);
        Long next=data.board().shifts.values().stream().map(s->s.offerUntil).filter(Objects::nonNull)
                .min(Instant::compareTo).map(Instant::getEpochSecond).orElse(null);
        db.update("update planner_board set next_offer=? where workspace_id=?",next,workspace);
    }

    @Override
    public void clear(long account,long ws) {
        db.update("delete from planner_draft where account_id=? and workspace_id=?",account,ws);
    }

    @Override
    public void draft(long account,long ws,Instant expires,Draft draft) {
        clear(account,ws);
        db.update("insert into planner_draft(account_id,workspace_id,expires,payload) values(?,?,?,?)",
                account,ws,expires.getEpochSecond(),crypto.encryptText(mapper.writeValueAsString(draft)));
    }

    @Override
    public Optional<Draft> draft(long account,long ws,Instant now) {
        return db.query("select payload from planner_draft where account_id=? and workspace_id=? and expires>?",
                (r,i)->read(r.getString(1),Draft.class),account,ws,now.getEpochSecond()).stream().findFirst();
    }

    @Override
    public Board copy(Board board) {
        return mapper.readValue(mapper.writeValueAsString(board),Board.class);
    }

    @Override
    public void forget(long account,long ws,String kind) {
        db.update("delete from planner_talk where account_id=? and workspace_id=? and kind=?",account,ws,kind);
    }

    @Override
    public void keep(long account,long ws,String kind,Instant expires,Object data) {
        forget(account,ws,kind);
        db.update("insert into planner_talk(account_id,workspace_id,kind,expires,payload) values(?,?,?,?,?)",
                account,ws,kind,expires.getEpochSecond(),crypto.encryptText(mapper.writeValueAsString(data)));
    }

    @Override
    public <T> Optional<T> kept(long account,long ws,String kind,Instant now,Class<T> type) {
        return db.query("select payload from planner_talk where account_id=? and workspace_id=? and kind=? and expires>?",
                (r,i)->read(r.getString(1),type),account,ws,kind,now.getEpochSecond()).stream().findFirst();
    }

    @Override
    public String role(long ws,long uid) {
        return db.queryForList("select role from workspace_member where workspace_id=? and user_id=? and exists "
                +"(select 1 from workspace_chat where workspace_id=? and active=true)",String.class,ws,uid,ws)
                .stream().findFirst().orElse("");
    }

    @Override
    public void device(long uid,String name,String token) {
        String key=SessionTokens.sha256(name);
        db.update("delete from planner_device where user_id=? and device_hash=?",uid,key);
        if(token!=null) db.update("insert into planner_device(user_id,device_hash,token_hash) values(?,?,?)",
                uid,key,SessionTokens.sha256(token));
    }

    @Override
    public Optional<Long> owner(String hash) {
        return db.queryForList("select user_id from planner_device where token_hash=?",Long.class,hash).stream().findFirst();
    }

    @Override
    public void revokeAll(long uid) {
        db.update("delete from planner_device where user_id=?",uid);
    }

    @Override
    public void holiday(long uid,Instant start,Instant end,String except) {
        db.update("delete from planner_break where user_id=? and starts_at=?",uid,Timestamp.from(start));
        if(end!=null) db.update("insert into planner_break(user_id,starts_at,ends_at,exception_enc) values(?,?,?,?)",
                uid,Timestamp.from(start),Timestamp.from(end),crypto.encryptText(except));
    }

    @Override
    public boolean skip(long uid,Instant now,String title) {
        var exceptions=db.queryForList("select exception_enc from planner_break where user_id=? and starts_at<=? and ends_at>?",
                String.class,uid,Timestamp.from(now),Timestamp.from(now));
        return exceptions.stream().map(crypto::decryptText).noneMatch(x->!x.isBlank() && title.contains(x)) && !exceptions.isEmpty();
    }
}
