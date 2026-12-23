package vn.botnhacviec.marketprice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.marketprice.domain.PriceWatch;

import java.util.List;

public interface PriceWatchRepository extends JpaRepository<PriceWatch, Long> {

    List<PriceWatch> findByUserIdOrderById(Long userId);

    void deleteByUserId(Long userId);
}
