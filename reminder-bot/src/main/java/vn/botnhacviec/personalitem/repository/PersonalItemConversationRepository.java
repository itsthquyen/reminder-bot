package vn.botnhacviec.personalitem.repository;

import vn.botnhacviec.personalitem.dto.PersonalItemFocus;

import java.time.*;
import java.util.*;

/** Truy vấn cơ sở dữ liệu của PersonalItemConversationService. */
public interface PersonalItemConversationRepository {

    int deletePersonalContextByExpires(long expires);

    int deletePersonalReceiptByExpires(long expires);

    List<Long> findItemIdOfPersonalContextByAccountIdAndUserIdAndStep(long account, long uid, long expires);

    int deletePersonalContextByAccountId(long account);

    int insertPersonalContext(long account, long uid, long itemId, String step, long revision, long expires);

    List<String> findAnswerEncOfPersonalReceiptByAccountIdAndSourceIdAndExpires(long account, String source, long expires);

    List<PersonalItemFocus> findPersonalContextByAccountIdAndUserId(long account, long uid);

    int insertPersonalReceipt(long account, String source, String answerEnc, long expires);

    Long countPersonalEventByItemIdAndEventDay(long itemId, LocalDate start, LocalDate today);
}
