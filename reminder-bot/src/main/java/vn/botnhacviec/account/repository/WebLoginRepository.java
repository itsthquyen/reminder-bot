package vn.botnhacviec.account.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.botnhacviec.account.domain.WebLogin;

import java.time.Instant;

public interface WebLoginRepository extends JpaRepository<WebLogin, String> {

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from WebLogin w where w.tokenHash=:hash")
    java.util.Optional<WebLogin> lockToken(@Param("hash") String hash);

    @Modifying
    @Query("delete from WebLogin w where w.userId=:uid")
    int revoke(@Param("uid") Long uid);

    @Modifying
    @Query("delete from WebLogin w where w.expiresAt < :now")
    int deleteExpired(@Param("now") Instant now);
}
