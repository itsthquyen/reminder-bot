package vn.botnhacviec.marketprice.service;

import vn.botnhacviec.marketprice.constants.PriceKind;
import vn.botnhacviec.marketprice.dto.Quote;

import java.util.List;

/** Một nơi lấy giá. Thêm nguồn mới chỉ cần thêm một Impl. */
public interface MarketPriceSource {

    PriceKind kind();

    /** false khi chưa được cấu hình. */
    boolean ready();

    /** Mọi giá của nguồn này. Ném RuntimeException khi nguồn lỗi hoặc dữ liệu hỏng. */
    List<Quote> read();
}
