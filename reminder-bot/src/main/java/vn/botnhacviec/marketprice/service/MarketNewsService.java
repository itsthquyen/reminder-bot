package vn.botnhacviec.marketprice.service;

import java.time.ZoneId;

/** Giá vàng, đô la và chứng khoán viết thành đoạn ngắn. */
public interface MarketNewsService {

    /** Phần thêm vào bản tin sáng. Chuỗi rỗng khi tắt hoặc mọi nguồn đều lỗi. */
    String morning(ZoneId zone);

    /** Chỉ phần chứng khoán, để trả lời “chứng khoán hôm nay”. */
    String stocks();
}
