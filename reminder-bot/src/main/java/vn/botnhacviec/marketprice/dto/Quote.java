package vn.botnhacviec.marketprice.dto;

import vn.botnhacviec.marketprice.constants.PriceItem;

import java.math.BigDecimal;
import java.time.Instant;

/** Một giá đọc được từ nguồn, tính bằng đồng. */
public record Quote(PriceItem item, BigDecimal buy, BigDecimal sell, Instant at, String source) {
}
