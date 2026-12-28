package vn.botnhacviec.planner.repository;

import vn.botnhacviec.planner.domain.Cash;
import vn.botnhacviec.planner.domain.LedgerEntry;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Sổ thu chi nhìn từ phần kế hoạch. */
public interface PlannerLedgerRepository {

    /** Khóa sổ của một người trong giao dịch hiện tại. */
    void lock(long uid);

    /** Tháng chứa {@code day} đã khóa sổ chưa. */
    boolean closed(long uid, LocalDate day);

    /** Khóa hoặc mở lại sổ của một tháng. */
    void close(long uid, LocalDate day, boolean close);

    /** Số dư ví mặc định tính đến hết {@code day}. */
    Cash cash(long uid, LocalDate day);

    /** Ghi một khoản điều chỉnh số dư. */
    void adjust(long uid, Long wallet, LocalDate day, long delta, String reason);

    /** Các khoản chi của một ngày, hoặc đúng khoản {@code id} nếu khác null. */
    List<LedgerEntry> entries(long uid, LocalDate day, Long id);

    /** Các khoản chi mới nhất kể từ {@code from}, mới trước cũ sau. */
    List<LedgerEntry> recent(long uid, LocalDate from);

    /** Tên các chuyến đi, mới trước cũ sau. */
    List<String> trips(long uid);

    /** Ghi hoàn tiền cho một khoản. */
    void refund(long uid, long id, long amount, LocalDate day);

    /** Ghi một hóa đơn gồm nhiều phần, trả về mã khoản. */
    long split(long uid, Long wallet, LocalDate day, String label, long amount, Map<String, Long> parts);

    /** Chuyển liên kết ngân hàng sang khoản giữ lại rồi xóa khoản trùng. */
    void merge(long uid, long keep, long duplicate);

    /** Ảnh chứng từ này có thuộc người dùng không. */
    boolean photo(long uid, long id);

    /** Các khoản chi của một chuyến, mỗi dòng một khoản. */
    List<String> trip(long uid, String name);
}
