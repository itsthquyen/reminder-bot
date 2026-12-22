package vn.botnhacviec.conversation.repository;

import vn.botnhacviec.conversation.dto.SharedPhrase;

import java.time.*;
import java.util.*;
import java.util.List;

/** Truy vấn cơ sở dữ liệu của SharedPhraseService. */
public interface SharedPhraseRepository {

    Long lockAppUserById(long uid);

    List<String> findPhraseEncOfSharedPhraseByUserId(long uid);

    int insertSharedPhrase(long uid, String phraseEnc, long createdAt);

    int deleteSharedPhraseByUserId(long uid);

    int deleteSharedPhraseById(long id);

    int deleteSharedPhraseByCreatedAt(long createdAt);

    /** Câu người dùng gửi để dạy bot, mới nhất trước. */
    List<SharedPhrase> findLatestPhrases(int limit);
}
