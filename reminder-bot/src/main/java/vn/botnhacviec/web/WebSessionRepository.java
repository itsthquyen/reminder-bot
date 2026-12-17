package vn.botnhacviec.web;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface WebSessionRepository extends JpaRepository<WebSession, String> {

    @Modifying
    @Query("delete from WebSession s where s.expiresAt < :now")
    int deleteExpired(@Param("now") Instant now);

    @Modifying
    @Query("delete from WebSession s where s.userId = :userId")
    int deleteForUser(@Param("userId") Long userId);
}
