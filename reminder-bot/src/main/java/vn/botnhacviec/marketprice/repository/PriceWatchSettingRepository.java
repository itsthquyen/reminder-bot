package vn.botnhacviec.marketprice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.marketprice.domain.PriceWatchSetting;

public interface PriceWatchSettingRepository extends JpaRepository<PriceWatchSetting, Long> {
}
