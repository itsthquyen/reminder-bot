package vn.botnhacviec.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.user.domain.AppUser;

import java.util.List;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    List<AppUser> findByDigestTimeIsNotNull();

    List<AppUser> findByDigestTimeIsNotNullOrBriefingMorningIsNotNull();

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    java.util.Optional<AppUser> findLockedById(Long id);
}
