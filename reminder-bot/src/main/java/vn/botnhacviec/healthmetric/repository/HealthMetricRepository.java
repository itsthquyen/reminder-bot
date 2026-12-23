package vn.botnhacviec.healthmetric.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.healthmetric.domain.HealthMetric;

import java.util.List;

public interface HealthMetricRepository extends JpaRepository<HealthMetric, Long> {

    List<HealthMetric> findByUserIdOrderByMeasuredAtAscIdAsc(Long userId);
}
