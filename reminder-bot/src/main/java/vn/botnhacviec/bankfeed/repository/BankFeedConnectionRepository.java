package vn.botnhacviec.bankfeed.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.bankfeed.domain.BankFeedConnection;

import java.util.List;
import java.util.Optional;

public interface BankFeedConnectionRepository extends JpaRepository<BankFeedConnection, Long> {

    Optional<BankFeedConnection> findByTokenHashAndActiveTrue(String tokenHash);

    List<BankFeedConnection> findByUserIdAndActiveTrueOrderByIdDesc(Long userId);
}
