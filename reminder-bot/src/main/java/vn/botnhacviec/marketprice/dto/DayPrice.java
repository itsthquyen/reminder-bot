package vn.botnhacviec.marketprice.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Giá đã ghi lại của một ngày. */
public record DayPrice(LocalDate day, BigDecimal buy, BigDecimal sell) {
}
