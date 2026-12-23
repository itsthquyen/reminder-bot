package vn.botnhacviec.rent.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.rent.domain.RentShare;

import java.util.List;
import java.util.Optional;

public interface RentShareRepository extends JpaRepository<RentShare, Long> {

    List<RentShare> findByMonthId(Long monthId);

    Optional<RentShare> findByMonthIdAndPersonId(Long monthId, Long personId);
}
