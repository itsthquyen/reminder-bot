package vn.botnhacviec.marketprice.service;

import vn.botnhacviec.marketprice.constants.PriceItem;
import vn.botnhacviec.marketprice.constants.PriceKind;
import vn.botnhacviec.marketprice.dto.DayPrice;
import vn.botnhacviec.marketprice.dto.Quote;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Giá hiện tại và giá đã ghi lại. Không khuyên mua bán. */
public interface MarketPriceService {

    /** Có nguồn nào cho loại giá này không. */
    boolean supported(PriceKind kind);

    /** Rỗng nếu nguồn lỗi; không bao giờ trả giá cũ như giá mới. */
    Optional<Quote> quote(PriceItem item);

    Optional<DayPrice> on(PriceItem item, LocalDate day);

    List<DayPrice> since(PriceItem item, LocalDate from);
}
