package vn.botnhacviec.wallet.repository;

import org.springframework.web.bind.annotation.*;

import java.time.*;
import java.util.*;

/** Truy vấn cơ sở dữ liệu của WalletController. */
public interface WalletApiRepository {

    int deleteFinanceProposalByUserIdAndScopeKeyAndApplied(Long uid, String scopeKey);

    int insertFinanceProposal(String token, Long uid, String scopeKey, String payloadEnc, long expiresAt);

    List<Map<String,Object>> findFinanceProposalByUserIdAndScopeKeyAndToken(Long uid, String scopeKey, String token, long expiresAt);

    int updateFinanceProposalAppliedPayloadEncByTokenAndUserId(String payloadEnc, String token, Long uid);

    int deleteFinanceProposalByTokenAndUserIdAndScopeKey(String token, Long uid, String scopeKey);
}
