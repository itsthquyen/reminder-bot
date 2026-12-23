package vn.botnhacviec.marketprice.repository;

import vn.botnhacviec.marketprice.dto.DayPrice;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Bảng price_history: mỗi loại một giá mỗi ngày, lấy giá đọc được sau cùng. */
public interface PriceHistoryRepository {

    void save(String code, LocalDate day, BigDecimal buy, BigDecimal sell);

    /** Cũ trước, mới sau. */
    List<DayPrice> find(String code, LocalDate from, LocalDate until);
}
