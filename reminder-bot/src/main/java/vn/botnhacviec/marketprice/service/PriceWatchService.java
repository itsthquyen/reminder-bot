package vn.botnhacviec.marketprice.service;

import vn.botnhacviec.marketprice.constants.PriceItem;
import vn.botnhacviec.marketprice.domain.PriceWatch;
import vn.botnhacviec.marketprice.domain.PriceWatchSetting;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** Gửi giá mỗi sáng và báo khi giá vượt mức. */
public interface PriceWatchService {

    List<PriceWatch> all(long userId);

    /** Sửa mục đang theo dõi, chưa có thì thêm. Rỗng khi đã đủ số mục. */
    Optional<PriceWatch> change(long userId, PriceItem item, Consumer<PriceWatch> change);

    void remove(PriceWatch watch);

    void clear(long userId);

    PriceWatchSetting setting(long userId);

    PriceWatchSetting changeSetting(long userId, Consumer<PriceWatchSetting> change);

    /** Trả về số tin đã gửi. */
    int sendDue();
}
