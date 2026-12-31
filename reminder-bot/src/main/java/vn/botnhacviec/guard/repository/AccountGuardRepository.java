package vn.botnhacviec.guard.repository;

import vn.botnhacviec.guard.dto.ChannelLock;

import java.security.*;
import java.time.*;
import java.util.*;

/** Truy vấn cơ sở dữ liệu của AccountGuardService. */
public interface AccountGuardRepository {

    List<Map<String,Object>> findChannelAccountByChannelAndExternalUserId(String channel, String externalUserId);

    Long countAppUserByIdAndSuspended(long id);

    List<Map<String,Object>> findChannelAccountByUserId(long id);

    List<Long> findUserIds(String channel, String externalUserId);

    Long countWebPasswordByUserId(long id);

    Long countAppUserByIdAndPinHash(long id);

    Long countWebSessionByUserIdAndTokenHashAndPinHash(long id, String hash, long unlockedUntil);

    Long sumNoteByUserId(long uid);

    int insertMediaCleanup(String path);

    List<String> findFilePathOfMediaCleanup();

    int deleteMediaCleanupByFilePath(String file);

    List<Map<String,Object>> findNoteByMediaBytesAndMediaPath();

    int updateNoteMediaBytesById(int mediaBytes, Object id);

    Long lockAppUserById(long id);

    int updateChannelAccountUnlockedUntilByUserIdAndChannel(long MANUAL_LOCK, long uid);

    int deleteConversationFocusByUserId(long uid);

    int deletePendingChoiceByUserId(long uid);

    int deletePersonalContextByUserId(long uid);

    int deleteFinanceProposalByUserId(long uid);

    int deleteFinanceSessionByUserId(long uid);

    int updateFinanceReceiptNextAttemptByUserId(long uid);

    int updateWebSessionUnlockedUntilRememberDeviceByUserId(long uid);

    int updateChannelAccountUnlockedUntilByUserIdAndChannel2(long uid);

    Map<String,Object> findAppUserById(long uid);

    int updateAppUserPinFailuresPinRetryAtById(int pinFailures, long pinRetryAt, long uid);

    int updateAppUserPinFailuresPinRetryAtById2(long uid);

    int updateAppUserPinHashById(String pinHash, long uid);

    int deleteWebSessionByUserIdAndTokenHash(long uid, String session);

    int deleteWebLoginByUserId(long uid);

    int deleteLinkCodeByUserId(long uid);

    int updateWebSessionUnlockedUntilByUserIdAndTokenHash(long value, long value2, long uid, String hash);

    int updateChannelAccountUnlockedUntilByUserIdAndChannelAndDmOpen(long until, long uid, String channel);

    int updateAppUserSuspendedById(boolean value, long id);

    int deleteWhereByUserId(String table, long id);

    int deletePendingChoiceByUserId2(long id);

    int deleteShareLinkByCreatedBy(long id);

    /** Rỗng nếu tài khoản bị tạm ngưng hoặc không còn. */
    List<ChannelLock> findChannelLock(long accountId);
}
