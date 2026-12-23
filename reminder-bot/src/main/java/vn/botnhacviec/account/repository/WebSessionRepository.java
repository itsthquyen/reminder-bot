package vn.botnhacviec.account.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.botnhacviec.account.domain.WebSession;

import java.time.Instant;
import java.util.List;

public interface WebSessionRepository extends JpaRepository<WebSession, String> {

    List<WebSession> findByUserIdAndExpiresAtAfterOrderByLastSeenAtDesc(Long userId, Instant now);

    @Modifying
    @Query("delete from WebSession s where s.expiresAt < :now")
    int deleteExpired(@Param("now") Instant now);

    @Modifying
    @Query("delete from WebSession s where s.userId = :userId")
    int deleteForUser(@Param("userId") Long userId);
}
