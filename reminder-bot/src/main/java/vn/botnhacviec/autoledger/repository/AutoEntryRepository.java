package vn.botnhacviec.autoledger.repository;

import vn.botnhacviec.autoledger.constants.AutoSource;
import vn.botnhacviec.autoledger.dto.AutoRow;
import vn.botnhacviec.autoledger.dto.LedgerMatch;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Bảng auto_entry và phần của sổ thu chi cần đọc để nhận ra khoản trùng. */
public interface AutoEntryRepository {

    /** Khoản người dùng tự gõ, cùng tiền cùng chiều, chưa gắn với khoản tự ghi nào. */
    List<LedgerMatch> findTyped(long userId, long amount, boolean income, LocalDate from, LocalDate to);

    /** Khoản cố định chưa có tin ngân hàng tương ứng. */
    List<LedgerMatch> findFixed(long userId, long amount, LocalDate from, LocalDate to);

    /** Khoản chi ghi từ tin ngân hàng, chưa gắn với hóa đơn nào. */
    List<LedgerMatch> findBanked(long userId, long amount, LocalDate from, LocalDate to);

    void insert(long userId, long entryId, AutoSource source, String bank, boolean byBot, boolean onBank, Long twinId, LocalDate toldOn);

    /** Tin ngân hàng này ứng với khoản đã có trong bảng. */
    void saveOnBank(long entryId, String bank);

    void saveTwin(long entryId, Long twinId);

    void delete(long userId, long entryId);

    List<AutoRow> findUntold(long userId);

    List<AutoRow> findTold(long userId, LocalDate day);

    /** Khoản bot ghi từ tin ngân hàng từ một ngày tới nay. */
    List<AutoRow> findBankedSince(long userId, LocalDate from);

    Optional<AutoRow> find(long userId, long entryId);

    void saveTold(long userId, LocalDate day);

    /** Những người có khoản chưa được nhắc tới trong bảng nào. */
    List<Long> findUsersWithUntold();

    /** Ngày của bảng gần nhất, rỗng nếu chưa có bảng nào. */
    Optional<LocalDate> findLastTable(long userId);
}
