package vn.botnhacviec.account.repository;

import org.springframework.web.bind.annotation.*;
import vn.botnhacviec.account.dto.AdminAccountDto;

import java.time.*;
import java.util.*;

/** Truy vấn cơ sở dữ liệu của AccountController. */
public interface AccountApiRepository {

    List<String> findChannelAccountByUserIdAndDmOpen(long uid);

    int deletePersonalContextByUserId(long id);

    int deleteFinanceProposalByUserId(long id);

    int deleteFinanceSessionByUserId(long id);

    int deleteConversationFocusByUserId(long id);

    int deletePendingChoiceByUserId(long id);

    List<Long> findChannelAccountByUserId(long id);

    Long run(String where);

    Long run2(String where);

    Long countChannelAccountByLastInboundAt(java.sql.Timestamp lastInboundAt);

    Long run3(String where, String filter, String like, String q);

    List<AdminAccountDto> findChannelAccountByUserId2(String where, String filter, String like, String q, int value);
}
