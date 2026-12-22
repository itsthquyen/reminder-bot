package vn.botnhacviec.channel.zalo.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.botnhacviec.channel.zalo.domain.PlatformToken;

import java.util.Optional;

public interface PlatformTokenRepository extends JpaRepository<PlatformToken, String> {

    /** Khóa dòng token khi làm mới, để hai server không cùng dùng một refresh token (chỉ dùng được 1 lần). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from PlatformToken t where t.name = :name")
    Optional<PlatformToken> lockByName(@Param("name") String name);
}
