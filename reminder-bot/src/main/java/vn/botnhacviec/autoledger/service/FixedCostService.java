package vn.botnhacviec.autoledger.service;

import vn.botnhacviec.autoledger.dto.FixedCost;
import vn.botnhacviec.autoledger.dto.FixedWish;

import java.util.List;
import java.util.Optional;

/** Khoản trả đều hằng tháng: tiền nhà, internet, học phí. Bot chỉ ghi sổ, không trả tiền. */
public interface FixedCostService {

    List<FixedCost> list(long userId);

    Optional<FixedCost> find(long userId, long itemId);

    /** Tìm theo tên, không phân biệt dấu và hoa thường. */
    Optional<FixedCost> named(long userId, String title);

    /** Tạo mới, hoặc sửa khoản đang có cùng tên. auto false thì chỉ nhắc. */
    FixedCost save(long userId, FixedWish wish, boolean auto);

    void turnAuto(long userId, long itemId, boolean on);

    /** Từ kỳ sau trở đi là số tiền này. */
    void changeAmount(long userId, long itemId, long amount);

    /** Riêng kỳ tới là số tiền này. */
    void changeOnce(long userId, long itemId, long amount);

    /** Kỳ tới không ghi. */
    void skip(long userId, long itemId);

    void remove(long userId, long itemId);

    /** Tối hôm trước báo các khoản mai sẽ ghi. Trả về số người nhận. */
    int tellAhead();

    /** Ghi các khoản đã tới ngày. Trả về số khoản đã xử lý. */
    int recordDue();
}
