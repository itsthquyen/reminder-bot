package vn.botnhacviec.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.botnhacviec.user.domain.LinkCode;

import java.time.Instant;

public interface LinkCodeRepository extends JpaRepository<LinkCode, String> {

    @Modifying
    @Query("delete from LinkCode c where c.userId = :userId or c.expiresAt < :now")
    int deleteForUserOrExpired(@Param("userId") Long userId, @Param("now") Instant now);
}
