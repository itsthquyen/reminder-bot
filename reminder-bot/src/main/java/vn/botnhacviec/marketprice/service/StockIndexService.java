package vn.botnhacviec.marketprice.service;

import vn.botnhacviec.marketprice.dto.StockIndex;

import java.util.List;

/** Chỉ số chứng khoán Việt Nam. Chỉ đưa số liệu, không khuyên mua bán. */
public interface StockIndexService {

    /** Phiên gần nhất của từng chỉ số; rỗng nếu nguồn lỗi hoặc đang tắt. */
    List<StockIndex> latest();
}
