package vn.botnhacviec.wallet.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.web.bind.annotation.*;
import vn.botnhacviec.wallet.repository.WalletApiRepository;

import java.time.*;
import java.util.*;

@Repository
public class WalletApiRepositoryImpl implements WalletApiRepository {

    private static final String DELETE_FINANCE_PROPOSAL_BY_USER_ID_AND_SCOPE_KEY_AND_APPLIED =
            "delete from finance_proposal where user_id=? and scope_key=? and applied=false";
    private static final String INSERT_FINANCE_PROPOSAL =
            "insert into finance_proposal(token,user_id,scope_key,payload_enc,expires_at) values(?,?,?,?,?)";
    private static final String FIND_FINANCE_PROPOSAL_BY_USER_ID_AND_SCOPE_KEY_AND_TOKEN =
            "select payload_enc,applied from finance_proposal where user_id=? and scope_key=? and token=? and expires_at>?";
    private static final String UPDATE_FINANCE_PROPOSAL_APPLIED_PAYLOAD_ENC_BY_TOKEN_AND_USER_ID =
            "update finance_proposal set applied=true,payload_enc=? where token=? and user_id=?";
    private static final String DELETE_FINANCE_PROPOSAL_BY_TOKEN_AND_USER_ID_AND_SCOPE_KEY =
            "delete from finance_proposal where token=? and user_id=? and scope_key=? and applied=false";

    private final JdbcTemplate db;

    public WalletApiRepositoryImpl(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public int deleteFinanceProposalByUserIdAndScopeKeyAndApplied(Long uid, String scopeKey) {
        return db.update(DELETE_FINANCE_PROPOSAL_BY_USER_ID_AND_SCOPE_KEY_AND_APPLIED, uid, scopeKey);
    }

    @Override
    public int insertFinanceProposal(String token, Long uid, String scopeKey, String payloadEnc, long expiresAt) {
        return db.update(INSERT_FINANCE_PROPOSAL, token, uid, scopeKey, payloadEnc, expiresAt);
    }

    @Override
    public List<Map<String,Object>> findFinanceProposalByUserIdAndScopeKeyAndToken(Long uid, String scopeKey, String token, long expiresAt) {
        return db.queryForList(FIND_FINANCE_PROPOSAL_BY_USER_ID_AND_SCOPE_KEY_AND_TOKEN, uid, scopeKey, token, expiresAt);
    }

    @Override
    public int updateFinanceProposalAppliedPayloadEncByTokenAndUserId(String payloadEnc, String token, Long uid) {
        return db.update(UPDATE_FINANCE_PROPOSAL_APPLIED_PAYLOAD_ENC_BY_TOKEN_AND_USER_ID, payloadEnc, token, uid);
    }

    @Override
    public int deleteFinanceProposalByTokenAndUserIdAndScopeKey(String token, Long uid, String scopeKey) {
        return db.update(DELETE_FINANCE_PROPOSAL_BY_TOKEN_AND_USER_ID_AND_SCOPE_KEY, token, uid, scopeKey);
    }
}
