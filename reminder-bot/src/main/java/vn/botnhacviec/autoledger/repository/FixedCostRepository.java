package vn.botnhacviec.autoledger.repository;

import vn.botnhacviec.autoledger.dto.FixedCost;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Hóa đơn hằng tháng đọc cùng bảng fixed_cost. */
public interface FixedCostRepository {

    /** Mọi hóa đơn của người này, theo ngày trong tháng. */
    List<FixedCost> find(long userId);

    Optional<FixedCost> find(long userId, long itemId);

    /** Hóa đơn tự ghi của mọi người. */
    List<FixedCost> findAuto();

    /** Bật tự ghi từ một kỳ, bỏ mọi điều đã nhớ trước đó. */
    void save(long userId, long itemId, LocalDate from);

    void delete(long userId, long itemId);

    void saveOnce(long itemId, LocalDate period, long amount);

    /** Giành quyền báo trước cho kỳ này. False nếu đã báo. */
    boolean claimTold(long itemId, LocalDate period);

    /** Đánh dấu kỳ này đã xong. False nếu đã xong từ trước. */
    boolean claimDone(long itemId, LocalDate period);
}
