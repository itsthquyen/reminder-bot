package vn.botnhacviec.aihelp.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.aihelp.domain.AiRequest;

import java.time.LocalDate;
import java.util.List;

public interface AiRequestRepository extends JpaRepository<AiRequest, Long> {

    long countByUserIdAndAskedOn(Long userId, LocalDate day);

    long countByAskedOnGreaterThanEqual(LocalDate day);

    List<AiRequest> findByUserIdOrderByIdDesc(Long userId);

    void deleteByUserId(Long userId);
}
